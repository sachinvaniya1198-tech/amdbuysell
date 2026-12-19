package com.amdbuysell.app.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import com.amdbuysell.app.core.Ahmedabad
import com.amdbuysell.app.core.Category
import com.amdbuysell.app.core.SortOption
import com.amdbuysell.app.data.AdRepository
import com.amdbuysell.app.data.AuthRepository
import com.amdbuysell.app.domain.model.Ad
import com.amdbuysell.app.domain.model.AdFilter
import com.amdbuysell.app.ui.components.*
import com.google.firebase.firestore.DocumentSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FeedUi(
    val ads: List<Ad> = emptyList(), val loading: Boolean = true, val endReached: Boolean = false,
    val error: String? = null, val filter: AdFilter = AdFilter(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(private val ads: AdRepository, private val auth: AuthRepository) : ViewModel() {
    private val _ui = MutableStateFlow(FeedUi())
    val ui = _ui.asStateFlow()
    private var cursor: DocumentSnapshot? = null

    val favorites: StateFlow<Set<String>> = auth.authState
        .flatMapLatest { u -> if (u == null) flowOf(emptySet()) else ads.favoriteIds(u.uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    init { refresh() }

    fun setFilter(f: AdFilter) { _ui.update { it.copy(filter = f) }; refresh() }

    fun refresh() {
        cursor = null
        _ui.update { it.copy(ads = emptyList(), loading = true, endReached = false, error = null) }
        loadMore()
    }

    fun loadMore() {
        val s = _ui.value
        if (s.endReached) return
        viewModelScope.launch {
            ads.search(s.filter, cursor)
                .onSuccess { p ->
                    cursor = p.cursor
                    _ui.update { it.copy(ads = it.ads + p.ads, loading = false, endReached = p.endReached) }
                }
                .onFailure { e -> _ui.update { it.copy(loading = false, error = e.message) } }
        }
    }

    fun toggleFavorite(adId: String, currentlyFav: Boolean, onNeedLogin: () -> Unit) {
        val uid = auth.uid ?: return onNeedLogin()
        viewModelScope.launch { ads.toggleFavorite(uid, adId, !currentlyFav) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onAd: (String) -> Unit, onLogin: () -> Unit, vm: HomeViewModel = hiltViewModel()) {
    val ui by vm.ui.collectAsState()
    val favs by vm.favorites.collectAsState()
    var query by remember { mutableStateOf("") }
    var showFilters by remember { mutableStateOf(false) }
    val grid = rememberLazyGridState()

    val nearEnd by remember { derivedStateOf {
        val last = grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        last >= grid.layoutInfo.totalItemsCount - 4
    } }
    LaunchedEffect(nearEnd) { if (nearEnd && !ui.loading) vm.loadMore() }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                query, { query = it }, singleLine = true, modifier = Modifier.weight(1f),
                placeholder = { Text("Search in Ahmedabad") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = { IconButton({ vm.setFilter(ui.filter.copy(query = query)) }) { Icon(Icons.Filled.ArrowForward, "Search") } },
            )
            IconButton({ showFilters = true }) { Icon(Icons.Filled.Tune, "Filters") }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(ui.filter.category == null, { vm.setFilter(ui.filter.copy(category = null)) }, label = { Text("All") })
            }
            items(Category.entries) { c ->
                FilterChip(
                    ui.filter.category == c.name, { vm.setFilter(ui.filter.copy(category = c.name.takeIf { ui.filter.category != c.name })) },
                    label = { Text(c.label) }, leadingIcon = { Icon(c.icon, null, Modifier.size(18.dp)) },
                )
            }
        }
        Box(Modifier.weight(1f)) {
            when {
                ui.loading && ui.ads.isEmpty() -> CenterLoading()
                ui.error != null && ui.ads.isEmpty() -> EmptyState("Could not load ads.\n${ui.error}")
                ui.ads.isEmpty() -> EmptyState("No ads found. Try different filters.")
                else -> LazyVerticalGrid(
                    GridCells.Fixed(2), state = grid, contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(ui.ads, key = { it.id }) { ad ->
                        AdCard(ad, ad.id in favs, { vm.toggleFavorite(ad.id, ad.id in favs, onLogin) }, { onAd(ad.id) })
                    }
                    if (!ui.endReached) item(span = { GridItemSpan(2) }) { Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) { CircularProgressIndicator() } }
                }
            }
        }
    }
    if (showFilters) FilterSheet(ui.filter, { showFilters = false }) { vm.setFilter(it); showFilters = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSheet(current: AdFilter, onDismiss: () -> Unit, onApply: (AdFilter) -> Unit) {
    var locality by remember { mutableStateOf(current.locality) }
    var min by remember { mutableStateOf(current.minPrice?.toString().orEmpty()) }
    var max by remember { mutableStateOf(current.maxPrice?.toString().orEmpty()) }
    var sort by remember { mutableStateOf(current.sort) }
    ModalBottomSheet(onDismiss) {
        Column(Modifier.padding(16.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Filters", style = MaterialTheme.typography.titleLarge)
            Dropdown("Locality", locality ?: "All of Ahmedabad", listOf<String?>(null) + Ahmedabad.localities, { it ?: "All of Ahmedabad" }, { locality = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(min, { min = it.filter(Char::isDigit) }, label = { Text("Min ₹") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(max, { max = it.filter(Char::isDigit) }, label = { Text("Max ₹") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Dropdown("Sort by", SortOption.valueOf(sort).label, SortOption.entries, { it.label }, { sort = it.name })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ onApply(AdFilter(category = current.category)) }, Modifier.weight(1f)) { Text("Reset") }
                Button({ onApply(current.copy(locality = locality, minPrice = min.toLongOrNull(), maxPrice = max.toLongOrNull(), sort = sort)) }, Modifier.weight(1f)) { Text("Apply") }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
