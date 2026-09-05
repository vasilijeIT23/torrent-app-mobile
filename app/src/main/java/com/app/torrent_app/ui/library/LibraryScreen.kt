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

/** In-memory cache so switching tabs doesn't re-fetch. Invalidated on delete. */
object LibraryCache {
    var movies: List<LibraryItem>? = null
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(onOpenMovie: (LibraryItem) -> Unit) {
    val context = LocalContext.current
    val repo = remember { LibraryRepository(SettingsStore(context.applicationContext)) }
    val scope = rememberCoroutineScope()

    var movies by remember { mutableStateOf(LibraryCache.movies ?: emptyList()) }
    var loading by remember { mutableStateOf(LibraryCache.movies == null) }
    var scanning by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // load once from the backend cache (only if we don't already have it in memory)
    LaunchedEffect(Unit) {
        if (LibraryCache.movies == null) {
            loading = true
            error = null
            try {
                val m = repo.movies()
                LibraryCache.movies = m
                movies = m
            } catch (e: Exception) {
                error = e.message ?: "Failed to load library"
            } finally {
                loading = false
            }
        }
    }

    fun refresh(force: Boolean) {
        scope.launch {
            scanning = true
            error = null
            try {
                repo.refresh(force)
                while (repo.status().scanning == true) {
                    delay(1500)
                }
                val m = repo.movies()
                LibraryCache.movies = m
                movies = m
            } catch (e: Exception) {
                error = e.message ?: "Refresh failed"
            } finally {
                scanning = false
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Movies", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            if (scanning) {
                CircularProgressIndicator(Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Scanning…", style = MaterialTheme.typography.labelMedium)
            } else {
                Box(
                    Modifier
                        .combinedClickable(
                            onClick = { refresh(false) },
                            onLongClick = {
                                Toast.makeText(context, "Rebuilding — re-matching all", Toast.LENGTH_SHORT).show()
                                refresh(true)
                            },
                        )
                        .padding(8.dp),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh (long-press to rebuild)")
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Error: $error", color = MaterialTheme.colorScheme.error)
            }
            movies.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No movies yet — tap refresh to scan the server.")
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(movies) { m -> LibraryCard(m, onClick = { onOpenMovie(m) }) }
            }
        }
    }
}

@Composable
private fun LibraryCard(m: LibraryItem, onClick: () -> Unit) {
    Column(Modifier.clickable { onClick() }) {
        AsyncImage(
            model = m.poster,
            contentDescription = m.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)),
        )
        Spacer(Modifier.height(4.dp))
        Text(m.title ?: m.folder ?: "", maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
        m.year?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}