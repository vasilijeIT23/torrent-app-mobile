package com.app.torrent_app.ui.subtitles

import android.widget.Toast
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
import com.app.torrent_app.data.SettingsStore
import com.app.torrent_app.data.SubtitleRepository
import com.app.torrent_app.data.SubtitleResult
import kotlinx.coroutines.launch

private val LANGS = listOf("en", "sr", "hr", "bs", "es", "fr", "de", "it", "ru", "pt", "nl", "pl")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitleSearchScreen(
    folder: String,
    tmdbId: Int,
    onBack: () -> Unit,
    season: Int? = null,   // season + episode set -> subtitles for that episode of the show in `folder`
    episode: Int? = null,
) {
    val context = LocalContext.current
    val repo = remember { SubtitleRepository(SettingsStore(context.applicationContext)) }
    val scope = rememberCoroutineScope()

    var videoPath by remember { mutableStateOf<String?>(null) }
    var pathChecked by remember { mutableStateOf(false) }   // search waits for it so exact (hash) matches are included
    var lang by remember { mutableStateOf("en") }
    var langMenu by remember { mutableStateOf(false) }
    var have by remember { mutableStateOf(setOf<String>()) }
    var embedded by remember { mutableStateOf(listOf<String>()) }
    var results by remember { mutableStateOf(listOf<SubtitleResult>()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var downloadingId by remember { mutableStateOf<Long?>(null) }

    // resolve the video path + existing languages once
    LaunchedEffect(folder, season, episode) {
        try {
            videoPath = if (season != null && episode != null) repo.episodeVideo(folder, season, episode)
            else repo.movieVideo(folder)
            videoPath?.let {
                val ex = repo.existing(it)
                have = (ex.languages ?: emptyList()).toSet()
                embedded = ex.embedded ?: emptyList()
            }
        } catch (e: Exception) {
            error = e.message
        } finally {
            pathChecked = true
        }
    }

    fun runSearch() {
        scope.launch {
            loading = true
            error = null
            try {
                results = repo.search(if (tmdbId > 0) tmdbId else null, lang, season, episode, videoPath)
            } catch (e: Exception) {
                error = e.message ?: "Search failed"
                results = emptyList()
            } finally {
                loading = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (season != null && episode != null) "Subtitles · S%02dE%02d".format(season, episode) else "Subtitles") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") } },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    OutlinedButton(onClick = { langMenu = true }) { Text("Language: ${lang.uppercase()}") }
                    DropdownMenu(expanded = langMenu, onDismissRequest = { langMenu = false }) {
                        LANGS.forEach { code ->
                            DropdownMenuItem(
                                text = { Text(code.uppercase() + if (code in have) "  ✓ have" else "") },
                                onClick = { lang = code; langMenu = false },
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Button(onClick = { runSearch() }, enabled = pathChecked) { Text("Search") }
            }
            if (videoPath == null && error == null) {
                Spacer(Modifier.height(8.dp)); Text("Locating video file…", style = MaterialTheme.typography.labelMedium)
            }
            if (embedded.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Built-in in the file: " + embedded.joinToString(", ") { it.uppercase() },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(12.dp))
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Error: $error", color = MaterialTheme.colorScheme.error)
                }
                results.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Pick a language and search.")
                }
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(results) { r ->
                        val alreadyHave = (r.language ?: "").lowercase() in have
                        SubtitleRow(
                            r = r,
                            alreadyHave = alreadyHave,
                            downloading = downloadingId == r.file_id,
                            onDownload = {
                                val fid = r.file_id ?: return@SubtitleRow
                                val vp = videoPath ?: return@SubtitleRow
                                scope.launch {
                                    downloadingId = fid
                                    try {
                                        repo.download(fid, r.language ?: lang, vp)
                                        have = have + (r.language ?: lang).lowercase()
                                        Toast.makeText(context, "Subtitle added", Toast.LENGTH_SHORT).show()
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Failed: ${e.message}", Toast.LENGTH_LONG).show()
                                    } finally {
                                        downloadingId = null
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubtitleRow(r: SubtitleResult, alreadyHave: Boolean, downloading: Boolean, onDownload: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = !downloading) { onDownload() }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                r.release ?: (r.title ?: "Subtitle"),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                color = if (alreadyHave) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                buildString {
                    append((r.language ?: "?").uppercase())
                    r.downloads?.let { append("  ·  $it downloads") }
                    if (r.from_hash == true) append("  ·  exact match")
                    if (alreadyHave) append("  ·  already have")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        when {
            downloading -> CircularProgressIndicator(Modifier.size(20.dp))
            alreadyHave -> Icon(Icons.Filled.Check, contentDescription = "already have", tint = MaterialTheme.colorScheme.primary)
        }
    }
}