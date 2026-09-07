package com.app.torrent_app.ui.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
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
    year: String?,
    folder: String?,
    onBack: () -> Unit,
    onDownloadEpisode: (title: String, year: String?, season: Int, episode: Int) -> Unit,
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
                else -> LazyColumn(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(episodes) { ep ->
                        EpisodeRow(
                            ep = ep,
                            have = (ep.episode_number ?: -1) in present,
                            onGet = { onDownloadEpisode(title, year, season, ep.episode_number ?: 0) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeRow(ep: Episode, have: Boolean, onGet: () -> Unit) {
    Row(verticalAlignment = Alignment.Top) {
        AsyncImage(
            model = ep.still, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.width(120.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(6.dp)),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("E${ep.episode_number ?: 0}  ${ep.name ?: ""}", style = MaterialTheme.typography.bodyMedium,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(ep.air_date, ep.runtime?.let { "$it min" }).joinToString("  ·  "),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ep.overview?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(4.dp))
            if (have) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(4.dp))
                    Text("On disc", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            } else {
                TextButton(onClick = onGet, contentPadding = PaddingValues(0.dp)) { Text("Get") }
            }
        }
    }
}