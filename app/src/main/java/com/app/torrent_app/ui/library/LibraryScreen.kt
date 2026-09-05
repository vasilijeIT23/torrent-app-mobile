package com.app.torrent_app.ui.library

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.app.torrent_app.data.LibraryItem
import com.app.torrent_app.data.LibraryRepository
import com.app.torrent_app.data.SettingsStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object LibraryCache {
    var movies: List<LibraryItem>? = null
    var shows: List<LibraryItem>? = null
    var tab: Int = 0
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(onOpenMovie: (LibraryItem) -> Unit, onOpenShow: (LibraryItem) -> Unit) {
    val context = LocalContext.current
    val repo = remember { LibraryRepository(SettingsStore(context.applicationContext)) }
    val scope = rememberCoroutineScope()

    var tab by remember { mutableStateOf(LibraryCache.tab) } // 0=movies 1=shows (persisted in cache)
    var libQuery by remember { mutableStateOf("") }
    var movies by remember { mutableStateOf(LibraryCache.movies ?: emptyList()) }
    var shows by remember { mutableStateOf(LibraryCache.shows ?: emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun load() {
        loading = true; error = null
        try {
            if (LibraryCache.movies == null) { movies = repo.movies(); LibraryCache.movies = movies }
            if (LibraryCache.shows == null) { shows = repo.shows(); LibraryCache.shows = shows }
        } catch (e: Exception) { error = e.message ?: "Failed to load library" }
        finally { loading = false }
    }
    LaunchedEffect(Unit) { if (LibraryCache.movies == null || LibraryCache.shows == null) load() }

    fun refresh(force: Boolean) {
        scope.launch {
            scanning = true; error = null
            try {
                repo.refresh(force)
                while (repo.status().scanning == true) delay(1500)
                movies = repo.movies(); LibraryCache.movies = movies
                shows = repo.shows(); LibraryCache.shows = shows
            } catch (e: Exception) { error = e.message ?: "Refresh failed" }
            finally { scanning = false }
        }
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = tab == 0, onClick = { tab = 0; LibraryCache.tab = 0 }, label = { Text("Movies") })
            Spacer(Modifier.width(8.dp))
            FilterChip(selected = tab == 1, onClick = { tab = 1; LibraryCache.tab = 1 }, label = { Text("Shows") })
            Spacer(Modifier.weight(1f))
            if (scanning) {
                CircularProgressIndicator(Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                Text("Scanning…", style = MaterialTheme.typography.labelMedium)
            } else {
                Box(
                    Modifier.combinedClickable(
                        onClick = { refresh(false) },
                        onLongClick = {
                            Toast.makeText(context, "Rebuilding — re-matching all", Toast.LENGTH_SHORT).show()
                            refresh(true)
                        },
                    ).padding(8.dp),
                ) { Icon(Icons.Filled.Refresh, contentDescription = "Refresh (long-press to rebuild)") }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = libQuery,
            onValueChange = { libQuery = it },
            label = { Text("Search library") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        val all = if (tab == 0) movies else shows
        val items = if (libQuery.isBlank()) all else all.filter {
            (it.title ?: it.folder ?: "").contains(libQuery, ignoreCase = true)
        }
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Error: $error", color = MaterialTheme.colorScheme.error)
            }
            items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (tab == 0) "No movies yet." else "No shows yet.")
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items) { it2 ->
                    LibraryCard(it2, onClick = { if (tab == 0) onOpenMovie(it2) else onOpenShow(it2) })
                }
            }
        }
    }
}

@Composable
private fun LibraryCard(m: LibraryItem, onClick: () -> Unit) {
    Column(Modifier.clickable { onClick() }) {
        AsyncImage(
            model = m.poster, contentDescription = m.title, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)),
        )
        Spacer(Modifier.height(4.dp))
        Text(m.title ?: m.folder ?: "", maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
        m.year?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}