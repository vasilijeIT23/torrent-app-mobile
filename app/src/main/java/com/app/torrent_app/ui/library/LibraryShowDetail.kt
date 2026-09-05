package com.app.torrent_app.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.torrent_app.data.DiscoverRepository
import com.app.torrent_app.data.Episode
import com.app.torrent_app.data.LibraryRepository
import com.app.torrent_app.data.SeasonSummary
import com.app.torrent_app.data.SettingsStore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryShowDetail(
    folder: String?,
    tmdbId: Int,
    onBack: () -> Unit,
    onDownloadEpisode: (title: String, year: String?, season: Int, episode: Int) -> Unit,
) {
    val context = LocalContext.current
    val discover = remember { DiscoverRepository(SettingsStore(context.applicationContext)) }
    val lib = remember { LibraryRepository(SettingsStore(context.applicationContext)) }
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(folder ?: "") }
    var year by remember { mutableStateOf<String?>(null) }
    var seasons by remember { mutableStateOf(listOf<SeasonSummary>()) }
    var present by remember { mutableStateOf(setOf<Pair<Int, Int>>()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(tmdbId, folder) {
        loading = true; error = null
        try {
            if (tmdbId > 0) {
                val d = discover.tv(tmdbId)
                title = d.title ?: folder ?: " "
                year = d.year
                seasons = (d.seasons ?: emptyList()).filter { (it.season_number ?: 0) > 0 }
            }
            present = if (folder != null) lib.presentEpisodes(folder).mapNotNull { p ->
                val s = p.season; val e = p.episode
                if (s != null && e != null) s to e else null
            }.toSet() else emptySet()
        } catch (e: Exception) { error = e.message ?: "Failed to load" }
        finally { loading = false }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") } },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Error: $error", color = MaterialTheme.colorScheme.error)
                }
                else -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                    items(seasons) { s ->
                        SeasonBlock(
                            tmdbId = tmdbId,
                            season = s,
                            present = present,
                            loadEpisodes = { n -> discover.season(tmdbId, n).episodes ?: emptyList() },
                            onDownloadEpisode = { se, ep -> onDownloadEpisode(title, year, se, ep) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeasonBlock(
    tmdbId: Int,
    season: SeasonSummary,
    present: Set<Pair<Int, Int>>,
    loadEpisodes: suspend (Int) -> List<Episode>,
    onDownloadEpisode: (Int, Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    var episodes by remember { mutableStateOf<List<Episode>?>(null) }
    val n = season.season_number ?: 0

    Column {
        Row(
            Modifier.fillMaxWidth().clickable {
                expanded = !expanded
                if (expanded && episodes == null) {
                    scope.launch { episodes = try { loadEpisodes(n) } catch (_: Exception) { emptyList() } }
                }
            }.padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(if (expanded) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowRight, null)
            Spacer(Modifier.width(8.dp))
            Text(season.name ?: "Season $n", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.width(8.dp))
            Text("${season.episode_count ?: 0} ep", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (expanded) {
            when (val eps = episodes) {
                null -> Row(Modifier.padding(start = 32.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(16.dp)); Spacer(Modifier.width(8.dp)); Text("Loading…", style = MaterialTheme.typography.labelSmall)
                }
                else -> Column(Modifier.padding(start = 32.dp)) {
                    eps.forEach { ep ->
                        val num = ep.episode_number ?: 0
                        val have = (n to num) in present
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("E$num  ${ep.name ?: ""}", style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (have) {
                                Icon(Icons.Filled.Check, contentDescription = "have", tint = MaterialTheme.colorScheme.primary)
                            } else {
                                TextButton(onClick = { onDownloadEpisode(n, num) }) { Text("Get") }
                            }
                        }
                    }
                }
            }
        }
    }
}