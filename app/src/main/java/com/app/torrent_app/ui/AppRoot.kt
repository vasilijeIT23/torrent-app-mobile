package com.app.torrent_app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.app.torrent_app.ui.detail.DetailScreen
import com.app.torrent_app.ui.detail.EpisodeDetailScreen
import com.app.torrent_app.ui.library.LibraryScreen
import com.app.torrent_app.ui.library.LibraryMovieDetail
import com.app.torrent_app.ui.library.LibraryShowDetail
import com.app.torrent_app.ui.library.SeasonListScreen
import com.app.torrent_app.ui.library.SeasonEpisodesScreen
import com.app.torrent_app.ui.library.FixMatchScreen
import com.app.torrent_app.ui.subtitles.SubtitleSearchScreen
import com.app.torrent_app.ui.torrents.TorrentListScreen
import com.app.torrent_app.ui.discover.DiscoverScreen
import com.app.torrent_app.ui.downloads.DownloadsScreen
import com.app.torrent_app.ui.watchlist.WatchlistScreen
import com.app.torrent_app.ui.watchlist.WatchlistCache
import com.app.torrent_app.data.SettingsStore
import com.app.torrent_app.data.WatchlistRepository
import com.app.torrent_app.ui.settings.SettingsScreen

private sealed class Tab(val route: String, val label: String, val icon: ImageVector) {
    object Discover : Tab("discover", "Discover", Icons.Filled.Search)
    object Watchlist : Tab("watchlist", "Watchlist", Icons.Filled.Favorite)
    object Library : Tab("library", "Library", Icons.Filled.List)
    object Downloads : Tab("downloads", "Downloads", Icons.Filled.KeyboardArrowDown)
}

private val tabs = listOf(Tab.Discover, Tab.Watchlist, Tab.Library, Tab.Downloads)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot() {
    val nav = rememberNavController()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val currentRoute = nav.currentBackStackEntryAsState().value?.destination?.route
    val topLevel = currentRoute in tabs.map { it.route }
    val wlScope = rememberCoroutineScope()
    val wlRepo = remember { WatchlistRepository(SettingsStore(ctx.applicationContext)) }
    Scaffold(
        topBar = {
            if (topLevel) {
                TopAppBar(
                    title = { Text("SKINIME") },
                    actions = {
                        IconButton(onClick = { nav.navigate("settings") }) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings")
                        }
                    },
                )
            }
        },
        bottomBar = {
            NavigationBar {
                val backStack by nav.currentBackStackEntryAsState()
                val current = backStack?.destination
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = current?.hierarchy?.any { it.route == tab.route } == true,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Tab.Discover.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(Tab.Discover.route) {
                DiscoverScreen(onOpenDetail = { item ->
                    nav.navigate("detail/${item.media_type ?: "movie"}/${item.id}")
                })
            }
            composable(Tab.Watchlist.route) {
                WatchlistScreen(onOpen = { w -> w.tmdb_id?.let { nav.navigate("detail/${w.media_type ?: "movie"}/$it") } })
            }
            composable(Tab.Library.route) {
                LibraryScreen(
                    onOpenMovie = { item ->
                        nav.navigate("libmovie/${android.net.Uri.encode(item.folder ?: "")}/${item.tmdb_id ?: -1}")
                    },
                    onOpenShow = { item ->
                        nav.navigate("libshow/${android.net.Uri.encode(item.folder ?: "")}/${item.tmdb_id ?: -1}")
                    },
                )
            }
            composable(Tab.Downloads.route) { DownloadsScreen() }
            composable("settings") { SettingsScreen(onBack = { nav.popBackStack() }) }
            composable(
                route = "detail/{mediaType}/{id}",
                arguments = listOf(
                    navArgument("mediaType") { type = NavType.StringType },
                    navArgument("id") { type = NavType.IntType },
                ),
            ) { entry ->
                DetailScreen(
                    mediaType = entry.arguments?.getString("mediaType") ?: "movie",
                    id = entry.arguments?.getInt("id") ?: 0,
                    onBack = { nav.popBackStack() },
                    onDownloadMovie = { m ->
                        nav.navigate("torrents/movie/${android.net.Uri.encode(m.title ?: "")}/${m.year ?: "none"}/-1/-1")
                    },
                    onOpenSeason = { tid, se, ti, yr ->
                        nav.navigate("season/$tid/$se/${android.net.Uri.encode(ti ?: "")}/${yr ?: "none"}/none")
                    },
                    onAddWatchlist = { mid, mtype ->
                        wlScope.launch {
                            try {
                                wlRepo.add(mid, mtype)
                                WatchlistCache.items = null
                                android.widget.Toast.makeText(ctx, "Added to watchlist", android.widget.Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                android.widget.Toast.makeText(ctx, "Failed: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                )
            }
            composable(
                route = "showepisodes/{tmdbId}/{title}/{year}",
                arguments = listOf(
                    navArgument("tmdbId") { type = NavType.IntType },
                    navArgument("title") { type = NavType.StringType },
                    navArgument("year") { type = NavType.StringType },
                ),
            ) { entry ->
                SeasonListScreen(
                    folder = null,
                    tmdbId = entry.arguments?.getInt("tmdbId") ?: -1,
                    onBack = { nav.popBackStack() },
                    onOpenSeason = { se, ti, yr ->
                        nav.navigate("season/${entry.arguments?.getInt("tmdbId") ?: -1}/$se/${android.net.Uri.encode(ti)}/${yr ?: "none"}/none")
                    },
                )
            }
            composable(
                route = "season/{tmdbId}/{season}/{title}/{year}/{folder}",
                arguments = listOf(
                    navArgument("tmdbId") { type = NavType.IntType },
                    navArgument("season") { type = NavType.IntType },
                    navArgument("title") { type = NavType.StringType },
                    navArgument("year") { type = NavType.StringType },
                    navArgument("folder") { type = NavType.StringType },
                ),
            ) { entry ->
                val tid = entry.arguments?.getInt("tmdbId") ?: -1
                val se = entry.arguments?.getInt("season") ?: 1
                val ti = entry.arguments?.getString("title") ?: ""
                val fo = entry.arguments?.getString("folder")?.takeIf { it != "none" && it.isNotBlank() }
                SeasonEpisodesScreen(
                    tmdbId = tid,
                    season = se,
                    title = ti,
                    folder = fo,
                    onBack = { nav.popBackStack() },
                    onOpenEpisode = { ep ->
                        nav.navigate(
                            "episode/$tid/$se/$ep/${android.net.Uri.encode(ti)}/${entry.arguments?.getString("year") ?: "none"}/" +
                                (fo?.let { android.net.Uri.encode(it) } ?: "none")
                        )
                    },
                )
            }
            composable(
                route = "episode/{tmdbId}/{season}/{episode}/{title}/{year}/{folder}",
                arguments = listOf(
                    navArgument("tmdbId") { type = NavType.IntType },
                    navArgument("season") { type = NavType.IntType },
                    navArgument("episode") { type = NavType.IntType },
                    navArgument("title") { type = NavType.StringType },
                    navArgument("year") { type = NavType.StringType },
                    navArgument("folder") { type = NavType.StringType },
                ),
            ) { entry ->
                val tid = entry.arguments?.getInt("tmdbId") ?: -1
                val se = entry.arguments?.getInt("season") ?: 1
                val ep = entry.arguments?.getInt("episode") ?: 1
                val ti = entry.arguments?.getString("title") ?: ""
                val yr = entry.arguments?.getString("year")?.takeIf { it != "none" }
                val fo = entry.arguments?.getString("folder")?.takeIf { it != "none" && it.isNotBlank() }
                EpisodeDetailScreen(
                    tmdbId = tid,
                    season = se,
                    episode = ep,
                    showTitle = ti,
                    folder = fo,
                    onBack = { nav.popBackStack() },
                    onDownload = { nav.navigate("torrents/tv/${android.net.Uri.encode(ti)}/${yr ?: "none"}/$se/$ep") },
                    onSubtitles = { fo?.let { nav.navigate("epsubtitles/${android.net.Uri.encode(it)}/$tid/$se/$ep") } },
                )
            }
            composable(
                route = "torrents/{type}/{title}/{year}/{season}/{episode}",
                arguments = listOf(
                    navArgument("type") { type = NavType.StringType },
                    navArgument("title") { type = NavType.StringType },
                    navArgument("year") { type = NavType.StringType },
                    navArgument("season") { type = NavType.IntType },
                    navArgument("episode") { type = NavType.IntType },
                ),
            ) { entry ->
                val se = entry.arguments?.getInt("season") ?: -1
                val ep = entry.arguments?.getInt("episode") ?: -1
                TorrentListScreen(
                    type = entry.arguments?.getString("type") ?: "movie",
                    title = entry.arguments?.getString("title") ?: "",
                    year = entry.arguments?.getString("year")?.takeIf { it != "none" },
                    season = se.takeIf { it > 0 },
                    episode = ep.takeIf { it > 0 },
                    onBack = { nav.popBackStack() },
                    onStarted = { nav.popBackStack() },
                )
            }
            composable(
                route = "libmovie/{folder}/{tmdbId}",
                arguments = listOf(
                    navArgument("folder") { type = NavType.StringType },
                    navArgument("tmdbId") { type = NavType.IntType },
                ),
            ) { entry ->
                val f = entry.arguments?.getString("folder") ?: ""
                LibraryMovieDetail(
                    folder = f,
                    tmdbId = entry.arguments?.getInt("tmdbId") ?: -1,
                    onBack = { nav.popBackStack() },
                    onDeleted = { nav.popBackStack() },
                    onAddSubtitle = { nav.navigate("subtitles/${android.net.Uri.encode(f)}/${entry.arguments?.getInt("tmdbId") ?: -1}") },
                    onFixMatch = { nav.navigate("fixmatch/${android.net.Uri.encode(f)}") },
                )
            }
            composable(
                route = "libshow/{folder}/{tmdbId}",
                arguments = listOf(
                    navArgument("folder") { type = NavType.StringType },
                    navArgument("tmdbId") { type = NavType.IntType },
                ),
            ) { entry ->
                val lf2 = entry.arguments?.getString("folder") ?: ""
                val tid = entry.arguments?.getInt("tmdbId") ?: -1
                LibraryShowDetail(
                    folder = lf2,
                    tmdbId = tid,
                    onBack = { nav.popBackStack() },
                    onOpenSeasons = { nav.navigate("libseasons/${android.net.Uri.encode(lf2)}/$tid") },
                )
            }
            composable(
                route = "libseasons/{folder}/{tmdbId}",
                arguments = listOf(
                    navArgument("folder") { type = NavType.StringType },
                    navArgument("tmdbId") { type = NavType.IntType },
                ),
            ) { entry ->
                val lf2 = entry.arguments?.getString("folder") ?: ""
                SeasonListScreen(
                    folder = lf2,
                    tmdbId = entry.arguments?.getInt("tmdbId") ?: -1,
                    onBack = { nav.popBackStack() },
                    onOpenSeason = { se, ti, yr ->
                        nav.navigate("season/${entry.arguments?.getInt("tmdbId") ?: -1}/$se/${android.net.Uri.encode(ti)}/${yr ?: "none"}/${android.net.Uri.encode(lf2)}")
                    },
                )
            }
            composable(
                route = "subtitles/{folder}/{tmdbId}",
                arguments = listOf(
                    navArgument("folder") { type = NavType.StringType },
                    navArgument("tmdbId") { type = NavType.IntType },
                ),
            ) { entry ->
                SubtitleSearchScreen(
                    folder = entry.arguments?.getString("folder") ?: "",
                    tmdbId = entry.arguments?.getInt("tmdbId") ?: -1,
                    onBack = { nav.popBackStack() },
                )
            }
            composable(
                route = "epsubtitles/{folder}/{tmdbId}/{season}/{episode}",
                arguments = listOf(
                    navArgument("folder") { type = NavType.StringType },
                    navArgument("tmdbId") { type = NavType.IntType },
                    navArgument("season") { type = NavType.IntType },
                    navArgument("episode") { type = NavType.IntType },
                ),
            ) { entry ->
                SubtitleSearchScreen(
                    folder = entry.arguments?.getString("folder") ?: "",
                    tmdbId = entry.arguments?.getInt("tmdbId") ?: -1,
                    onBack = { nav.popBackStack() },
                    season = entry.arguments?.getInt("season"),
                    episode = entry.arguments?.getInt("episode"),
                )
            }
            composable(
                route = "fixmatch/{folder}",
                arguments = listOf(navArgument("folder") { type = NavType.StringType }),
            ) { entry ->
                FixMatchScreen(
                    folder = entry.arguments?.getString("folder") ?: "",
                    onBack = { nav.popBackStack() },
                    onFixed = { nav.popBackStack() },
                )
            }
        }
    }
}

@Composable
private fun Placeholder(title: String, subtitle: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium)
    }
}
