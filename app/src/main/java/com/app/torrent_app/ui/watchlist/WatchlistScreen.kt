package com.app.torrent_app.ui.watchlist

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import com.app.torrent_app.data.SettingsStore
import com.app.torrent_app.data.WatchlistItem
import com.app.torrent_app.data.WatchlistRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object WatchlistCache { var items: List<WatchlistItem>? = null }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun WatchlistScreen(onOpen: (WatchlistItem) -> Unit) {
    val context = LocalContext.current
    val repo = remember { WatchlistRepository(SettingsStore(context.applicationContext)) }
    val scope = rememberCoroutineScope()

    var items by remember { mutableStateOf(WatchlistCache.items ?: emptyList()) }
    var loading by remember { mutableStateOf(WatchlistCache.items == null) }
    var importing by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(0) } // 0 movies, 1 shows
    var toRemove by remember { mutableStateOf<WatchlistItem?>(null) }

    suspend fun reload() { items = repo.list(); WatchlistCache.items = items }
    LaunchedEffect(Unit) { if (WatchlistCache.items == null) { try { reload() } catch (_: Exception) {}; loading = false } }

    Column(Modifier.fillMaxSize().padding(12.dp)) {

        Row(verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Movies") })
            Spacer(Modifier.width(8.dp))
            FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Shows") })
            Spacer(Modifier.width(37.dp))
            Row (verticalAlignment = Alignment.CenterVertically) {
                if (importing) { CircularProgressIndicator(Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text("Importing…", style = MaterialTheme.typography.labelSmall) }
                else TextButton(onClick = { showImport = true }) { Text("Import from Letterboxd") }
            }
        }
        Spacer(Modifier.height(8.dp))
        val shown = items.filter { (it.media_type ?: "movie") == (if (tab == 0) "movie" else "tv") }
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            shown.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(if (items.isEmpty()) "Empty — import from Letterboxd or add from Discover." else "None here.") }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { items(shown) { w -> WatchCard(w, onClick = { onOpen(w) }, onLongPress = { toRemove = w }) } }
        }
    }

    if (showImport) {
        AlertDialog(
            onDismissRequest = { showImport = false },
            title = { Text("Import from Letterboxd") },
            text = {
                Column {
                    Text("Your public Letterboxd username:")
                    OutlinedTextField(value = username, onValueChange = { username = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(enabled = username.isNotBlank(), onClick = {
                    val u = username.trim()
                    showImport = false
                    scope.launch {
                        importing = true
                        try {
                            repo.import(u)
                            while (repo.importStatus().active == true) { delay(2000) }
                            reload()
                            Toast.makeText(context, "Import done", Toast.LENGTH_SHORT).show()
                        } catch (e: Exception) {
                            Toast.makeText(context, "Import failed: ${e.message}", Toast.LENGTH_LONG).show()
                        } finally { importing = false }
                    }
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showImport = false }) { Text("Cancel") } },
        )
    }

    toRemove?.let { w ->
        AlertDialog(
            onDismissRequest = { toRemove = null },
            title = { Text("Remove from watchlist?") },
            text = { Text(w.title ?: "") },
            confirmButton = {
                TextButton(onClick = {
                    val id = w.tmdb_id
                    toRemove = null
                    if (id != null) scope.launch {
                        try { repo.remove(id); reload() } catch (_: Exception) {}
                    }
                }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { toRemove = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun WatchCard(w: WatchlistItem, onClick: () -> Unit, onLongPress: () -> Unit) {
    Column(Modifier.combinedClickable(onClick = onClick, onLongClick = onLongPress)) {
        Box {
            AsyncImage(
                model = w.poster, contentDescription = w.title, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)),
            )
            if (w.on_disc == true) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(bottomEnd = 8.dp, topStart = 8.dp),
                    modifier = Modifier.align(Alignment.TopStart),
                ) { Text("On disc", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall) }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(w.title ?: "", maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
        w.year?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}