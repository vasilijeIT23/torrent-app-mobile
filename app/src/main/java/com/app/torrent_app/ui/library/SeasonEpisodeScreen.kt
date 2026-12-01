package com.app.torrent_app.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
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
import com.app.torrent_app.data.SettingsStore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeasonEpisodesScreen(
    tmdbId: Int,
    season: Int,
    title: String,
    folder: String?,
    onBack: () -> Unit,
    onOpenEpisode: (episode: Int) -> Unit,
) {
    val context = LocalContext.current
    val discover = remember { DiscoverRepository(SettingsStore(context.applicationContext)) }
    val lib = remember { LibraryRepository(SettingsStore(context.applicationContext)) }

    var episodes by remember { mutableStateOf(listOf<Episode>()) }
    var present by remember { mutableStateOf(setOf<Int>()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(tmdbId, season, folder) {
        loading = true; error = null
        try {
            episodes = discover.season(tmdbId, season).episodes ?: emptyList()
            present = if (folder != null) {
                lib.presentEpisodes(folder).filter { it.season == season }.mapNotNull { it.episode }.toSet()
            } else emptySet()
        } catch (e: Exception) { error = e.message ?: "Failed to load" }
        finally { loading = false }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("$title — Season $season", maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                    items(episodes) { ep ->
                        EpisodeRow(
                            ep = ep,
                            have = (ep.episode_number ?: -1) in present,
                            onClick = { onOpenEpisode(ep.episode_number ?: 0) },
                        )
                    }
                }
            }
        }
    }
}

/** Episode list row: number, name and a check when the file is on disc. */
@Composable
private fun EpisodeRow(ep: Episode, have: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "E${ep.episode_number ?: 0}  ${ep.name ?: ""}", Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        if (have) Icon(Icons.Filled.Check, contentDescription = "On disc", tint = MaterialTheme.colorScheme.primary)
    }
}
