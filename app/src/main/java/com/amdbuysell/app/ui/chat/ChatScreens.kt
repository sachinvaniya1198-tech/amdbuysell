package com.amdbuysell.app.ui.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.amdbuysell.app.core.toRupees
import com.amdbuysell.app.data.AuthRepository
import com.amdbuysell.app.data.ChatRepository
import com.amdbuysell.app.domain.model.Chat
import com.amdbuysell.app.domain.model.Message
import com.amdbuysell.app.ui.components.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatListViewModel @Inject constructor(private val repo: ChatRepository, val auth: AuthRepository) : ViewModel() {
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val chats: StateFlow<List<Chat>?> = auth.authState
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.myChats(u.uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}

@Composable
fun ChatListScreen(onChat: (String) -> Unit, vm: ChatListViewModel = hiltViewModel()) {
    val chats by vm.chats.collectAsState()
    val me = vm.auth.uid
    when {
        chats == null -> CenterLoading()
        chats!!.isEmpty() -> EmptyState("No chats yet. Message a seller from any ad.")
        else -> LazyColumn {
            items(chats!!, key = { it.id }) { c ->
                ListItem(
                    headlineContent = { Text(if (c.buyerId == me) c.sellerName else c.buyerName) },
                    supportingContent = { Text("${c.adTitle}\n${c.lastMessage}", maxLines = 2) },
                    leadingContent = { AsyncImage(c.adImage, null, Modifier.size(52.dp)) },
                    modifier = Modifier.clickable { onChat(c.id) },
                )
                HorizontalDivider()
            }
        }
    }
}

@HiltViewModel
class ChatViewModel @Inject constructor(handle: SavedStateHandle, private val repo: ChatRepository, val auth: AuthRepository) : ViewModel() {
    private val chatId: String = checkNotNull(handle["chatId"])
    val chat = repo.chat(chatId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val messages = repo.messages(chatId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun send(text: String, offer: Long? = null) {
        val uid = auth.uid ?: return
        viewModelScope.launch { repo.send(chatId, uid, text, offer) }
    }
}

@Composable
fun ChatScreen(onBack: () -> Unit, vm: ChatViewModel = hiltViewModel()) {
    val chat by vm.chat.collectAsState()
    val msgs by vm.messages.collectAsState()
    val me = vm.auth.uid
    var text by remember { mutableStateOf("") }
    var offerDialog by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    LaunchedEffect(msgs.size) { if (msgs.isNotEmpty()) list.animateScrollToItem(msgs.lastIndex) }

    Scaffold(topBar = { BackTopBar(chat?.adTitle ?: "Chat", onBack) }) { pad ->
        Column(Modifier.padding(pad).imePadding()) {
            LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp), state = list, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(msgs, key = { it.id }) { m -> Bubble(m, mine = m.senderId == me) }
            }
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (me == chat?.buyerId) IconButton({ offerDialog = true }) { Icon(Icons.Filled.LocalOffer, "Make an offer") }
                OutlinedTextField(text, { text = it }, Modifier.weight(1f), placeholder = { Text("Type a message") }, maxLines = 4)
                IconButton({ vm.send(text); text = "" }, enabled = text.isNotBlank()) { Icon(Icons.AutoMirrored.Filled.Send, "Send") }
            }
        }
    }
    if (offerDialog) {
        var amount by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { offerDialog = false }, title = { Text("Make an offer") },
            text = { OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("Your offer (₹)") }, singleLine = true) },
            confirmButton = { TextButton({ amount.toLongOrNull()?.let { vm.send("", it) }; offerDialog = false }, enabled = amount.isNotEmpty()) { Text("Send offer") } },
            dismissButton = { TextButton({ offerDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Bubble(m: Message, mine: Boolean) {
    Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Text(
                m.offerAmount?.let { "Offer: ${it.toRupees()}" } ?: m.text,
                Modifier.padding(horizontal = 12.dp, vertical = 8.dp).widthIn(max = 280.dp),
            )
        }
    }
}
