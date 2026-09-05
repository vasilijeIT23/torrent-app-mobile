package com.app.torrent_app.ui.torrents

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.torrent_app.data.DownloadRepository
import com.app.torrent_app.data.InspectRequest
import com.app.torrent_app.data.SettingsStore
import com.app.torrent_app.data.TorrentResult
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TorrentListScreen(
    type: String,
    title: String,
    year: String?,
    season: Int? = null,
    episode: Int? = null,
    onBack: () -> Unit,
    onStarted: () -> Unit,
) {
    val context = LocalContext.current
    val repo = remember { DownloadRepository(SettingsStore(context.applicationContext)) }

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf(listOf<TorrentResult>()) }
    var picked by remember { mutableStateOf<TorrentResult?>(null) }

    LaunchedEffect(type, title, year) {
        loading = true
        error = null
        try {
            results = repo.search(type, title, year, season, episode)
        } catch (e: Exception) {
            error = e.message ?: "Search failed"
        } finally {
            loading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Error: $error", color = MaterialTheme.colorScheme.error)
                }
                results.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No torrents found.")
                }
                else -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                    items(results) { r -> TorrentRow(r, onClick = { picked = r }) }
                }
            }
        }
    }

    picked?.let { r ->
        FileSelectDialog(
            request = InspectRequest(
                magnetUrl = r.magnetUrl,
                downloadUrl = r.downloadUrl,
                type = type,
                title = title,
                year = year,
                season = season,
                episode = episode,
            ),
            repo = repo,
            onDismiss = { picked = null },
            onStarted = {
                picked = null
                Toast.makeText(context, "Download started", Toast.LENGTH_SHORT).show()
                onStarted()
            },
        )
    }
}

@Composable
private fun TorrentRow(r: TorrentResult, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 10.dp),
    ) {
        Text(r.title ?: "", maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(humanSize(r.size), style = MaterialTheme.typography.labelSmall)
            Text("\u25B2${r.seeders ?: 0}  \u25BC${r.leechers ?: 0}", style = MaterialTheme.typography.labelSmall)
            if (r.hasSubs == true) {
                Text("SUBS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Text(r.indexer ?: "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FileSelectDialog(
    request: InspectRequest,
    repo: DownloadRepository,
    onDismiss: () -> Unit,
    onStarted: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var attempt by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var ready by remember { mutableStateOf(false) }
    var hash by remember { mutableStateOf<String?>(null) }
    var files by remember { mutableStateOf(listOf<com.app.torrent_app.data.TorrentFile>()) }
    var selected by remember { mutableStateOf(setOf<Int>()) }
    var committing by remember { mutableStateOf(false) }

    LaunchedEffect(attempt) {
        loading = true
        error = null
        try {
            val resp = repo.inspect(request)
            hash = resp.hash
            ready = resp.ready
            files = resp.files ?: emptyList()
        } catch (e: Exception) {
            error = e.message ?: "Inspect failed"
        } finally {
            loading = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select files") },
        text = {
            when {
                loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Fetching file list\u2026")
                }
                error != null -> Text("Error: $error")
                !ready -> Column {
                    Text("Metadata not ready yet (finding peers). Try again in a moment.")
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { attempt++ }) { Text("Retry") }
                }
                files.isEmpty() -> Text("No files in this torrent.")
                else -> Column(Modifier.verticalScroll(rememberScrollState())) {
                    files.forEach { f ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                selected = if (f.id in selected) selected - f.id else selected + f.id
                            }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = f.id in selected, onCheckedChange = null)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        shape = RoundedCornerShape(4.dp),
                                    ) {
                                        Text(
                                            fileExt(f.name),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(humanSize(f.size), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(f.name ?: "", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = ready && selected.isNotEmpty() && !committing,
                onClick = {
                    val h = hash ?: return@TextButton
                    scope.launch {
                        committing = true
                        error = null
                        try {
                            repo.commit(h, selected.toList())
                            onStarted()
                        } catch (e: Exception) {
                            error = e.message ?: "Commit failed"
                        } finally {
                            committing = false
                        }
                    }
                },
            ) { Text(if (committing) "Starting\u2026" else "Download (${selected.size})") }
        },
        dismissButton = {
            Row {
                TextButton(
                    enabled = !committing,
                    onClick = {
                        scope.launch {
                            committing = true
                            error = null
                            try {
                                repo.start(request)
                                onStarted()
                            } catch (e: Exception) {
                                error = e.message ?: "Start failed"
                            } finally {
                                committing = false
                            }
                        }
                    },
                ) { Text("Download all") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

private fun fileExt(name: String?): String {
    val n = name ?: return "FILE"
    val dot = n.lastIndexOf('.')
    return if (dot in 1 until n.length - 1) n.substring(dot + 1).uppercase() else "FILE"
}

private fun humanSize(bytes: Long?): String {
    if (bytes == null || bytes <= 0) return "?"
    val u = listOf("B", "KB", "MB", "GB", "TB")
    var v = bytes.toDouble()
    var i = 0
    while (v >= 1024 && i < u.size - 1) { v /= 1024; i++ }
    return "%.1f %s".format(v, u[i])
}