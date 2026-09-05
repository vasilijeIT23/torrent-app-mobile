package com.app.torrent_app.ui.downloads

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.torrent_app.data.DownloadRepository
import com.app.torrent_app.data.SettingsStore
import com.app.torrent_app.data.StatusItem
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DownloadsScreen() {
    val context = LocalContext.current
    val repo = remember { DownloadRepository(SettingsStore(context.applicationContext)) }
    var items by remember { mutableStateOf<List<StatusItem>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var firstLoad by remember { mutableStateOf(true) }
    var toRemove by remember { mutableStateOf<StatusItem?>(null) }
    val scope = rememberCoroutineScope()

    // poll every 3 seconds while this screen is shown
    LaunchedEffect(Unit) {
        while (true) {
            try { items = repo.status(); error = null } catch (e: Exception) { error = e.message }
            firstLoad = false
            delay(3000)
        }
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text("Downloads", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        when {
            firstLoad -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            error != null && items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Error: $error", color = MaterialTheme.colorScheme.error)
            }
            items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No active downloads.") }
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(items) { d -> DownloadRow(d, onRemove = { toRemove = d }) }
            }
        }
    }

    toRemove?.let { d ->
        AlertDialog(
            onDismissRequest = { toRemove = null },
            title = { Text("Remove download?") },
            text = { Text("Stops seeding and deletes the local copy. The copy already on the server is kept.") },
            confirmButton = {
                TextButton(onClick = {
                    val h = d.hash
                    toRemove = null
                    if (h != null) scope.launch {
                        try { repo.remove(h); items = repo.status() } catch (_: Exception) {}
                    }
                }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { toRemove = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DownloadRow(d: StatusItem, onRemove: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(d.name ?: "(unknown)", maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(6.dp))
            val pct = ((d.progress ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)
            LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(statusLine(d), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                TextButton(onClick = onRemove) { Text("Remove") }
            }
        }
    }
}

private fun statusLine(d: StatusItem): String {
    val parts = mutableListOf<String>()
    parts.add("${d.progress ?: 0.0}%")
    val transfer = d.transfer
    when {
        transfer == "done" -> parts.add("on server")
        transfer == "transferring" -> parts.add("transferring…")
        transfer == "error" -> parts.add("transfer failed")
        (d.dlspeed ?: 0) > 0 -> parts.add(humanSize(d.dlspeed) + "/s")
        else -> d.state?.let { parts.add(it) }
    }
    d.subtitle?.let { if (it == "fetched") parts.add("+subs") }
    return parts.joinToString("  ·  ")
}

private fun humanSize(bytes: Long?): String {
    if (bytes == null || bytes <= 0) return "0 B"
    val u = listOf("B", "KB", "MB", "GB", "TB"); var v = bytes.toDouble(); var i = 0
    while (v >= 1024 && i < u.size - 1) { v /= 1024; i++ }
    return "%.1f %s".format(v, u[i])
}