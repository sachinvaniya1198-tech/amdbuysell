package com.amdbuysell.app.ui.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.amdbuysell.app.core.AdStatus
import com.amdbuysell.app.core.toRupees
import com.amdbuysell.app.data.AdRepository
import com.amdbuysell.app.data.AuthRepository
import com.amdbuysell.app.data.UserRepository
import com.amdbuysell.app.domain.model.Ad
import com.amdbuysell.app.domain.model.UserProfile
import com.amdbuysell.app.ui.components.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AccountViewModel @Inject constructor(private val auth: AuthRepository, private val ads: AdRepository, users: UserRepository) : ViewModel() {
    val loggedIn = auth.authState.map { it != null }.stateIn(viewModelScope, SharingStarted.Eagerly, auth.uid != null)
    val profile: StateFlow<UserProfile?> = auth.authState.flatMapLatest { u -> if (u == null) flowOf(null) else users.profile(u.uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val myAds: StateFlow<List<Ad>> = auth.authState.flatMapLatest { u -> if (u == null) flowOf(emptyList()) else ads.myAds(u.uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favorites: StateFlow<List<Ad>> = auth.authState.flatMapLatest { u ->
        if (u == null) flowOf(emptyList()) else ads.favoriteIds(u.uid).map { ads.favoriteAds(it) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun signOut() = auth.signOut()
    fun delete(id: String) = viewModelScope.launch { ads.delete(id) }
    fun markSold(id: String) = viewModelScope.launch { ads.setStatus(id, AdStatus.SOLD) }
    fun reactivate(id: String) = viewModelScope.launch { ads.setStatus(id, AdStatus.ACTIVE) }
    fun unfavorite(id: String) = viewModelScope.launch { auth.uid?.let { ads.toggleFavorite(it, id, false) } }
}

@Composable
fun AccountScreen(onLogin: () -> Unit, onMyAds: () -> Unit, onFavorites: () -> Unit, vm: AccountViewModel = hiltViewModel()) {
    val loggedIn by vm.loggedIn.collectAsState()
    val p by vm.profile.collectAsState()
    if (!loggedIn) {
        Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
            Text("Log in to post ads, chat and save favourites")
            Spacer(Modifier.height(12.dp)); Button(onLogin) { Text("Log in / Sign up") }
        }
        return
    }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(p?.displayName.orEmpty(), style = MaterialTheme.typography.headlineSmall)
        Text(p?.email.orEmpty(), color = MaterialTheme.colorScheme.outline)
        if ((p?.ratingCount ?: 0) > 0) Text("★ ${"%.1f".format(p!!.rating)} (${p!!.ratingCount} reviews)")
        HorizontalDivider()
        ListItem({ Text("My ads") }, Modifier.clickable(onClick = onMyAds), leadingContent = { Icon(Icons.Filled.Sell, null) })
        ListItem({ Text("Favourites") }, Modifier.clickable(onClick = onFavorites), leadingContent = { Icon(Icons.Filled.Favorite, null) })
        ListItem({ Text("Log out") }, Modifier.clickable { vm.signOut() }, leadingContent = { Icon(Icons.Filled.Logout, null) })
    }
}

@Composable
fun MyAdsScreen(onBack: () -> Unit, onAd: (String) -> Unit, onEdit: (String) -> Unit, vm: AccountViewModel = hiltViewModel()) {
    val list by vm.myAds.collectAsState()
    var toDelete by remember { mutableStateOf<Ad?>(null) }
    Scaffold(topBar = { BackTopBar("My ads", onBack) }) { pad ->
        if (list.isEmpty()) EmptyState("You have not posted any ads yet.", Modifier.padding(pad))
        else LazyColumn(Modifier.padding(pad)) {
            items(list, key = { it.id }) { ad ->
                ListItem(
                    headlineContent = { Text(ad.title, maxLines = 1) },
                    supportingContent = { Text("${ad.price.toRupees()} • ${ad.status} • ${ad.views} views") },
                    leadingContent = { AsyncImage(ad.imageUrls.firstOrNull(), null, Modifier.size(56.dp)) },
                    trailingContent = {
                        Row {
                            IconButton({ onEdit(ad.id) }) { Icon(Icons.Filled.Edit, "Edit") }
                            if (ad.status == AdStatus.SOLD) IconButton({ vm.reactivate(ad.id) }) { Icon(Icons.Filled.Replay, "Re-activate") }
                            else IconButton({ vm.markSold(ad.id) }) { Icon(Icons.Filled.CheckCircle, "Mark sold") }
                            IconButton({ toDelete = ad }) { Icon(Icons.Filled.Delete, "Delete") }
                        }
                    },
                    modifier = Modifier.clickable { onAd(ad.id) },
                )
                HorizontalDivider()
            }
        }
    }
    toDelete?.let { ad ->
        AlertDialog(
            onDismissRequest = { toDelete = null }, title = { Text("Delete this ad?") }, text = { Text("This cannot be undone.") },
            confirmButton = { TextButton({ vm.delete(ad.id); toDelete = null }) { Text("Delete") } },
            dismissButton = { TextButton({ toDelete = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun FavoritesScreen(onBack: () -> Unit, onAd: (String) -> Unit, vm: AccountViewModel = hiltViewModel()) {
    val list by vm.favorites.collectAsState()
    Scaffold(topBar = { BackTopBar("Favourites", onBack) }) { pad ->
        if (list.isEmpty()) EmptyState("Tap the heart on an ad to save it here.", Modifier.padding(pad))
        else LazyVerticalGrid(GridCells.Fixed(2), Modifier.padding(pad), contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(list, key = { it.id }) { ad -> AdCard(ad, true, { vm.unfavorite(ad.id) }, { onAd(ad.id) }) }
        }
    }
}
