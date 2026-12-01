package com.app.torrent_app.ui.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.app.torrent_app.data.EpisodeDetail
import com.app.torrent_app.data.SettingsStore
import com.app.torrent_app.data.SubtitleRepository
import com.app.torrent_app.ui.common.Backdrop
import com.app.torrent_app.ui.common.CastRow
import com.app.torrent_app.ui.common.SubtitlesList
import com.app.torrent_app.ui.common.metaLine
import com.app.torrent_app.ui.common.rows

/** One episode. [folder] is the show's library folder: when set and the episode is
 *  on disc we show its subtitles + the Subtitles button, otherwise a Download button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpisodeDetailScreen(
    tmdbId: Int,
    season: Int,
    episode: Int,
    showTitle: String,
    folder: String?,
    onBack: () -> Unit,
    onDownload: () -> Unit,
    onSubtitles: () -> Unit,
) {
    val context = LocalContext.current
    val discover = remember { DiscoverRepository(SettingsStore(context.applicationContext)) }
    val subRepo = remember { SubtitleRepository(SettingsStore(context.applicationContext)) }

    var detail by remember { mutableStateOf<EpisodeDetail?>(null) }
    var detailError by remember { mutableStateOf<String?>(null) }
    var fileChecked by remember { mutableStateOf(folder == null) }
    var fileError by remember { mutableStateOf<String?>(null) }
    var videoPath by remember { mutableStateOf<String?>(null) }
    var subs by remember { mutableStateOf<List<Pair<String, String>>?>(null) }

    LaunchedEffect(tmdbId, season, episode) {
        try {
            detail = discover.episode(tmdbId, season, episode)
        } catch (e: Exception) {
            detailError = e.message ?: e.toString()
        }
    }

    LaunchedEffect(folder, season, episode) {
        if (folder == null) return@LaunchedEffect
        try {
            videoPath = subRepo.episodeVideo(folder, season, episode)
            subs = videoPath?.let { subRepo.existing(it).rows() }
        } catch (e: Exception) {
            fileError = e.message ?: e.toString()
        } finally {
            fileChecked = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(showTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") } },
            )
        },
    ) { padding ->
        // always render (like LibraryMovieDetail): a failed TMDB call must not hide the Subtitles button
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            val d = detail
            Backdrop(d?.still)
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(d?.title ?: "Episode $episode", style = MaterialTheme.typography.headlineSmall)
                Text(
                    listOf("S%02dE%02d".format(season, episode), metaLine(d?.air_date, d?.runtime, d?.rating))
                        .filter { it.isNotBlank() }.joinToString("  ·  "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                subs?.let { SubtitlesList(it) }
                when {
                    videoPath != null -> Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(onClick = onSubtitles) { Text("Subtitles") }
                        Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("On disc", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    fileError != null -> Text(
                        "Couldn't check the file: $fileError",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                    )
                    fileChecked -> Button(onClick = onDownload) { Text("Download") }
                }
                detailError?.let {
                    Text("Couldn't load details: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                d?.director?.let { Text("Director: $it", style = MaterialTheme.typography.bodyMedium) }
                d?.overview?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                d?.cast?.takeIf { it.isNotEmpty() }?.let { CastRow(it) }
                d?.guest_stars?.takeIf { it.isNotEmpty() }?.let { CastRow(it, "Guest stars") }
            }
        }
    }
}
