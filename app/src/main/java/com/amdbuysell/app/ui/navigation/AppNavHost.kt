package com.amdbuysell.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.amdbuysell.app.ui.auth.AuthScreen
import com.amdbuysell.app.ui.chat.ChatListScreen
import com.amdbuysell.app.ui.chat.ChatScreen
import com.amdbuysell.app.ui.detail.DetailScreen
import com.amdbuysell.app.ui.home.HomeScreen
import com.amdbuysell.app.ui.post.PostAdScreen
import com.amdbuysell.app.ui.profile.*

object Routes {
    const val HOME = "home"; const val CHATS = "chats"; const val SELL = "sell"; const val ACCOUNT = "account"
    const val AUTH = "auth"; const val DETAIL = "detail/{adId}"; const val CHAT = "chat/{chatId}"
    const val EDIT = "edit/{editId}"; const val MY_ADS = "myads"; const val FAVORITES = "favorites"
    fun detail(id: String) = "detail/$id"; fun chat(id: String) = "chat/$id"; fun edit(id: String) = "edit/$id"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)
private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Filled.Home), Tab(Routes.CHATS, "Chats", Icons.Filled.Chat),
    Tab(Routes.SELL, "Sell", Icons.Filled.AddCircle), Tab(Routes.ACCOUNT, "Account", Icons.Filled.Person),
)

@Composable
fun AppNavHost() {
    val nav = rememberNavController()
    val account: AccountViewModel = hiltViewModel()
    val loggedIn by account.loggedIn.collectAsState()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = route in tabs.map { it.route }

    fun requireLogin(then: () -> Unit) = if (loggedIn) then() else nav.navigate(Routes.AUTH)

    Scaffold(bottomBar = {
        if (showBar) NavigationBar {
            tabs.forEach { t ->
                NavigationBarItem(
                    selected = route == t.route, icon = { Icon(t.icon, t.label) }, label = { Text(t.label) },
                    onClick = {
                        if (t.route == Routes.SELL || t.route == Routes.CHATS) requireLogin { nav.navigate(t.route) { launchSingleTop = true } }
                        else nav.navigate(t.route) { popUpTo(Routes.HOME); launchSingleTop = true }
                    },
                )
            }
        }
    }) { pad ->
        NavHost(nav, Routes.HOME, Modifier.padding(pad)) {
            composable(Routes.HOME) { HomeScreen(onAd = { nav.navigate(Routes.detail(it)) }, onLogin = { nav.navigate(Routes.AUTH) }) }
            composable(Routes.CHATS) { ChatListScreen(onChat = { nav.navigate(Routes.chat(it)) }) }
            composable(Routes.SELL) { PostAdScreen(onBack = { nav.popBackStack() }, onDone = { nav.popBackStack(Routes.HOME, false) }) }
            composable(Routes.ACCOUNT) { AccountScreen({ nav.navigate(Routes.AUTH) }, { nav.navigate(Routes.MY_ADS) }, { nav.navigate(Routes.FAVORITES) }) }
            composable(Routes.AUTH) { AuthScreen(onAuthenticated = { nav.popBackStack() }) }
            composable(Routes.DETAIL, listOf(navArgument("adId") { type = NavType.StringType })) {
                DetailScreen(onBack = { nav.popBackStack() }, onChat = { nav.navigate(Routes.chat(it)) }, onLogin = { nav.navigate(Routes.AUTH) }, onEdit = { nav.navigate(Routes.edit(it)) })
            }
            composable(Routes.CHAT, listOf(navArgument("chatId") { type = NavType.StringType })) { ChatScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.EDIT, listOf(navArgument("editId") { type = NavType.StringType })) {
                PostAdScreen(onBack = { nav.popBackStack() }, onDone = { nav.popBackStack() })
            }
            composable(Routes.MY_ADS) { MyAdsScreen({ nav.popBackStack() }, { nav.navigate(Routes.detail(it)) }, { nav.navigate(Routes.edit(it)) }) }
            composable(Routes.FAVORITES) { FavoritesScreen({ nav.popBackStack() }, { nav.navigate(Routes.detail(it)) }) }
        }
    }
}
