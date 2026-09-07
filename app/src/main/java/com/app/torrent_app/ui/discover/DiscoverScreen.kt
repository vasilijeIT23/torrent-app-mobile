package com.app.torrent_app.ui.discover

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.app.torrent_app.data.BrowseSections
import com.app.torrent_app.data.DiscoverRepository
import com.app.torrent_app.data.SearchItem
import com.app.torrent_app.data.SettingsStore
import kotlinx.coroutines.delay

object DiscoverCache {
    var query: String = ""
    var results: List<SearchItem> = emptyList()
    var searched: Boolean = false
    var browse: BrowseSections? = null
}

@Composable
fun DiscoverScreen(onOpenDetail: (SearchItem) -> Unit = {}) {
    val context = LocalContext.current
    val repo = remember { DiscoverRepository(SettingsStore(context.applicationContext)) }

    var query by remember { mutableStateOf(DiscoverCache.query) }
    var results by remember { mutableStateOf(DiscoverCache.results) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var searched by remember { mutableStateOf(DiscoverCache.searched) }
    var browse by remember { mutableStateOf(DiscoverCache.browse) }

    LaunchedEffect(Unit) {
        if (DiscoverCache.browse == null) {
            try { val b = repo.browse(); browse = b; DiscoverCache.browse = b } catch (_: Exception) {}
        }
    }

    // eager search (~0.5s after typing stops)
    LaunchedEffect(query) {
        val q = query.trim()
        if (q.isEmpty()) { results = emptyList(); searched = false; error = null; return@LaunchedEffect }
        if (q == DiscoverCache.query && results.isNotEmpty()) return@LaunchedEffect
        delay(500)
        loading = true; error = null; searched = true
        try {
            val r = repo.search(q); results = r
            DiscoverCache.query = q; DiscoverCache.results = r; DiscoverCache.searched = true
        } catch (e: Exception) { error = e.message ?: "Search failed"; results = emptyList() }
        finally { loading = false }
    }

    val searching = query.isNotBlank()

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search movies & shows") },
            singleLine = true,
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, contentDescription = "Clear") }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))

        if (searching) {
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Error: $error", color = MaterialTheme.colorScheme.error)
                }
                results.isEmpty() && searched -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No results.") }
                results.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Type to search.") }
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) { gridItems(results) { item -> PosterCard(item, onClick = { onOpenDetail(item) }) } }
            }
        } else {
            val b = browse
            if (b == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Shelf("Popular Movies", b.popular_movies, onOpenDetail)
                    Shelf("Coming Soon", b.upcoming_movies, onOpenDetail)
                    Shelf("Popular TV", b.popular_tv, onOpenDetail)
                    Shelf("Currently Airing", b.returning_tv, onOpenDetail)
                    Shelf("Airing Today", b.airing_tv, onOpenDetail)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun Shelf(title: String, items: List<SearchItem>?, onOpenDetail: (SearchItem) -> Unit) {
    if (items.isNullOrEmpty()) return
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items) { it2 -> ShelfCard(it2, onClick = { onOpenDetail(it2) }) }
        }
    }
}

@Composable
private fun ShelfCard(item: SearchItem, onClick: () -> Unit) {
    Column(Modifier.width(110.dp).clickable { onClick() }) {
        AsyncImage(
            model = item.poster, contentDescription = item.title, contentScale = ContentScale.Crop,
            modifier = Modifier.width(110.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)),
        )
        Spacer(Modifier.height(4.dp))
        Text(item.title ?: "", maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun PosterCard(item: SearchItem, onClick: () -> Unit) {
    Column(Modifier.clickable { onClick() }) {
        AsyncImage(
            model = item.poster, contentDescription = item.title, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)),
        )
        Spacer(Modifier.height(4.dp))
        Text(item.title ?: "", maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
        Text(
            listOfNotNull(item.year, item.media_type?.replaceFirstChar { it.uppercase() }).joinToString(" · "),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}