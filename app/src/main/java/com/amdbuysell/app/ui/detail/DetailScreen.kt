package com.amdbuysell.app.ui.detail

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.amdbuysell.app.core.Category
import com.amdbuysell.app.core.toRupees
import com.amdbuysell.app.data.AdRepository
import com.amdbuysell.app.data.AuthRepository
import com.amdbuysell.app.data.ChatRepository
import com.amdbuysell.app.domain.model.Ad
import com.amdbuysell.app.domain.model.Report
import com.amdbuysell.app.domain.model.reportReasons
import com.amdbuysell.app.ui.components.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DetailViewModel @Inject constructor(
    handle: SavedStateHandle, private val ads: AdRepository, private val chats: ChatRepository, private val auth: AuthRepository,
) : ViewModel() {
    private val adId: String = checkNotNull(handle["adId"])
    val ad = MutableStateFlow<Ad?>(null)
    val error = MutableStateFlow<String?>(null)
    val isMine get() = ad.value?.ownerId == auth.uid
    val loggedIn get() = auth.uid != null

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val favorite: StateFlow<Boolean> = auth.authState
        .flatMapLatest { u -> if (u == null) flowOf(false) else ads.favoriteIds(u.uid).map { adId in it } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        viewModelScope.launch {
            ads.get(adId).onSuccess { ad.value = it; if (it.ownerId != auth.uid) ads.incrementViews(adId) }
                .onFailure { error.value = it.message }
        }
    }

    fun toggleFav() = viewModelScope.launch { auth.uid?.let { ads.toggleFavorite(it, adId, !favorite.value) } }

    fun startChat(onChat: (String) -> Unit) = viewModelScope.launch {
        val a = ad.value ?: return@launch
        val u = auth.currentUser ?: return@launch
        chats.openChat(a, u.uid, u.displayName ?: "Buyer").onSuccess(onChat).onFailure { error.value = it.message }
    }

    fun report(reason: String, details: String) = viewModelScope.launch {
        auth.uid?.let { ads.report(Report(adId, it, reason, details)) }
    }

    fun markSold() = viewModelScope.launch { ads.setStatus(adId, "sold").onSuccess { ad.update { it?.copy(status = "sold") } } }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(onBack: () -> Unit, onChat: (String) -> Unit, onLogin: () -> Unit, onEdit: (String) -> Unit, vm: DetailViewModel = hiltViewModel()) {
    val ad by vm.ad.collectAsState()
    val err by vm.error.collectAsState()
    val fav by vm.favorite.collectAsState()
    val ctx = LocalContext.current
    var reporting by remember { mutableStateOf(false) }

    Scaffold(topBar = {
        BackTopBar("", onBack) {
            ad?.let { a ->
                IconButton({ ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "${a.title} - ${a.price.toRupees()} on AmdBuySell (Ahmedabad)")
                }, "Share ad")) }) { Icon(Icons.Filled.Share, "Share") }
                if (vm.loggedIn) IconButton(vm::toggleFav) { Icon(if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, "Favourite") }
                if (!vm.isMine) IconButton({ if (vm.loggedIn) reporting = true else onLogin() }) { Icon(Icons.Filled.Flag, "Report ad") }
            }
        }
    }, bottomBar = {
        ad?.let { a ->
            Surface(tonalElevation = 3.dp) {
                Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (vm.isMine) {
                        OutlinedButton({ onEdit(a.id) }, Modifier.weight(1f)) { Text("Edit") }
                        Button(vm::markSold, Modifier.weight(1f), enabled = a.status != "sold") { Text("Mark as sold") }
                    } else {
                        Button({ if (vm.loggedIn) vm.startChat(onChat) else onLogin() }, Modifier.fillMaxWidth(), enabled = a.status == "active") {
                            Icon(Icons.Filled.Chat, null); Spacer(Modifier.width(8.dp)); Text("Chat with seller")
                        }
                    }
                }
            }
        }
    }) { pad ->
        val a = ad
        when {
            err != null -> EmptyState(err ?: "")
            a == null -> CenterLoading()
            else -> Column(Modifier.padding(pad).verticalScroll(rememberScrollState())) {
                val pager = rememberPagerState { a.imageUrls.size.coerceAtLeast(1) }
                HorizontalPager(pager, Modifier.fillMaxWidth().height(280.dp)) { i ->
                    AsyncImage(a.imageUrls.getOrNull(i), a.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(a.price.toRupees() + if (a.negotiable) "  (negotiable)" else "", style = MaterialTheme.typography.headlineSmall)
                    Text(a.title, style = MaterialTheme.typography.titleMedium)
                    Text("${a.locality}, ${a.city}  •  ${runCatching { Category.valueOf(a.category).label }.getOrDefault(a.category)}  •  ${a.condition}", color = MaterialTheme.colorScheme.outline)
                    HorizontalDivider()
                    Text("Description", style = MaterialTheme.typography.titleSmall)
                    Text(a.description)
                    HorizontalDivider()
                    Text("Posted by ${a.ownerName}  •  ${a.views} views", style = MaterialTheme.typography.labelMedium)
                    Text("Safety tip: meet in a public place, inspect the item, never pay in advance.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
    if (reporting) {
        var reason by remember { mutableStateOf(reportReasons.first()) }
        AlertDialog(
            onDismissRequest = { reporting = false }, title = { Text("Report this ad") },
            text = { Dropdown("Reason", reason, reportReasons, { it }, { reason = it }) },
            confirmButton = { TextButton({ vm.report(reason, ""); reporting = false }) { Text("Submit") } },
            dismissButton = { TextButton({ reporting = false }) { Text("Cancel") } },
        )
    }
}
