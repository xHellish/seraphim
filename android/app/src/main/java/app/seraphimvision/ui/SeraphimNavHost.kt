package app.seraphimvision.ui

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.seraphimvision.R
import app.seraphimvision.SeraphimApp
import app.seraphimvision.data.PdfDocument
import app.seraphimvision.data.TextLanguage
import app.seraphimvision.data.TextType
import app.seraphimvision.ui.components.ScreenBackground
import app.seraphimvision.ui.screens.HistoryScreen
import app.seraphimvision.ui.screens.HomeScreen
import app.seraphimvision.ui.screens.PdfViewerScreen
import app.seraphimvision.ui.screens.PlayerScreen
import app.seraphimvision.ui.screens.ResultsScreen
import app.seraphimvision.ui.screens.SavedScreen
import app.seraphimvision.ui.theme.Axm

private object Routes {
    const val HOME = "home"
    const val SAVED = "saved"
    const val HISTORY = "history"
    const val RESULTS = "results?q={q}&type={type}&lang={lang}"
    const val VIEWER = "viewer?doc={doc}"
    const val PLAYER = "player?doc={doc}"

    fun results(q: String, type: TextType, lang: TextLanguage) = "results?q=${Uri.encode(q)}&type=${type.name}&lang=${lang.name}"
    fun viewer(doc: PdfDocument) = "viewer?doc=${Uri.encode(doc.toJson().toString())}"
    fun player(doc: PdfDocument) = "player?doc=${Uri.encode(doc.toJson().toString())}"
}

private data class Tab(val route: String, val label: Int, val icon: ImageVector)

private val TABS = listOf(
    Tab(Routes.HOME, R.string.nav_home, Icons.Filled.Home),
    Tab(Routes.SAVED, R.string.nav_saved, Icons.Filled.Bookmarks),
    Tab(Routes.HISTORY, R.string.nav_history, Icons.Filled.History),
)

private val docArgument = listOf(navArgument("doc") { type = NavType.StringType })

@Composable
fun SeraphimNavHost(app: SeraphimApp) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val library = app.library
    val saved by library.saved.collectAsStateWithLifecycle()
    val searches by library.searches.collectAsStateWithLifecycle()
    val opened by library.opened.collectAsStateWithLifecycle()
    val savedUrls = saved.map { it.url }.toHashSet()
    val openDoc = { doc: PdfDocument -> nav.navigate(Routes.viewer(doc)) }
    val search = { q: String, type: TextType, lang: TextLanguage -> nav.navigate(Routes.results(q, type, lang)) }

    ScreenBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = Axm.Text,
            bottomBar = { if (route in TABS.map { it.route } || route == Routes.RESULTS) BottomBar(nav, route) },
        ) { padding ->
            NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.fillMaxSize().padding(padding)) {
                composable(Routes.HOME) {
                    HomeScreen(recentSearches = searches, onSearch = search)
                }
                composable(Routes.SAVED) {
                    SavedScreen(saved, onToggleSave = library::toggleSaved, onOpen = openDoc)
                }
                composable(Routes.HISTORY) {
                    HistoryScreen(
                        searches = searches,
                        opened = opened,
                        savedUrls = savedUrls,
                        onSearch = { search(it.query, it.type, it.language) },
                        onOpen = openDoc,
                        onToggleSave = library::toggleSaved,
                        onClear = library::clearHistory,
                    )
                }
                composable(
                    Routes.RESULTS,
                    arguments = listOf(
                        navArgument("q") { type = NavType.StringType },
                        navArgument("type") { type = NavType.StringType; defaultValue = TextType.ALL.name },
                        navArgument("lang") { type = NavType.StringType; defaultValue = TextLanguage.ANY.name },
                    ),
                ) {
                    ResultsScreen(
                        viewModel = viewModel(factory = SearchViewModel.Factory),
                        savedUrls = savedUrls,
                        onToggleSave = library::toggleSaved,
                        onOpen = openDoc,
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(Routes.VIEWER, arguments = docArgument) {
                    val vm: PdfViewModel = viewModel(factory = PdfViewModel.Factory)
                    PdfViewerScreen(
                        viewModel = vm,
                        isSaved = vm.document.url in savedUrls,
                        onToggleSave = { library.toggleSaved(vm.document) },
                        onAudiobook = { nav.navigate(Routes.player(vm.document)) },
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(Routes.PLAYER, arguments = docArgument) {
                    PlayerScreen(viewModel(factory = AudiobookViewModel.Factory), onBack = { nav.popBackStack() })
                }
            }
        }
    }
}

@Composable
private fun BottomBar(nav: NavHostController, route: String?) {
    NavigationBar(containerColor = Axm.Face, contentColor = Axm.Text) {
        TABS.forEach { tab ->
            val selected = route == tab.route || (route == Routes.RESULTS && tab.route == Routes.HOME)
            NavigationBarItem(
                selected = selected,
                onClick = {
                    nav.navigate(tab.route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Axm.BgTop,
                    selectedTextColor = Axm.CyanBorder,
                    indicatorColor = Axm.CyanBorder,
                    unselectedIconColor = Axm.TextMuted,
                    unselectedTextColor = Axm.TextMuted,
                ),
            )
        }
    }
}
