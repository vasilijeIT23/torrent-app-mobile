package com.app.torrent_app.ui.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.torrent_app.data.DiscoverRepository
import com.app.torrent_app.data.MovieDetail
import com.app.torrent_app.data.SettingsStore
import com.app.torrent_app.data.TvDetail
import com.app.torrent_app.ui.common.Backdrop
import com.app.torrent_app.ui.common.CastRow
import com.app.torrent_app.ui.common.SeasonRow
import com.app.torrent_app.ui.common.metaLine
import com.app.torrent_app.ui.common.tvMetaLine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(mediaType: String, id: Int, onBack: () -> Unit, onDownloadMovie: (MovieDetail) -> Unit = {}, onOpenSeason: (Int, Int, String?, String?) -> Unit = { _, _, _, _ -> }, onAddWatchlist: (Int, String) -> Unit = { _, _ -> }) {
    val context = LocalContext.current
    val repo = remember { DiscoverRepository(SettingsStore(context.applicationContext)) }

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var movie by remember { mutableStateOf<MovieDetail?>(null) }
    var tv by remember { mutableStateOf<TvDetail?>(null) }

    LaunchedEffect(mediaType, id) {
        loading = true
        error = null
        try {
            if (mediaType == "tv") tv = repo.tv(id) else movie = repo.movie(id)
        } catch (e: Exception) {
            error = e.message ?: "Failed to load"
        } finally {
            loading = false
        }
    }

    val title = movie?.title ?: tv?.title ?: ""

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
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
                movie != null -> MovieContent(movie!!, onDownloadMovie, onAddWatchlist)
                tv != null -> TvContent(tv!!, onOpenSeason, onAddWatchlist)
            }
        }
    }
}

@Composable
private fun MovieContent(m: MovieDetail, onDownload: (MovieDetail) -> Unit, onAddWatchlist: (Int, String) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Backdrop(m.backdrop ?: m.poster)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(m.title ?: "", style = MaterialTheme.typography.headlineSmall)
            Text(
                metaLine(m.year, m.runtime, m.rating),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!m.genres.isNullOrEmpty()) {
                Text(m.genres!!.joinToString("  ·  "), style = MaterialTheme.typography.labelMedium)
            }
            m.director?.let { Text("Director: $it", style = MaterialTheme.typography.bodyMedium) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onDownload(m) }) { Text("Download") }
                OutlinedButton(onClick = { onAddWatchlist(m.id, "movie") }) { Text("+ Watchlist") }
            }
            m.tagline?.takeIf { it.isNotBlank() }?.let {
                Text("\u201C$it\u201D", style = MaterialTheme.typography.bodyMedium)
            }
            m.overview?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (!m.cast.isNullOrEmpty()) CastRow(m.cast!!)
        }
    }
}

@Composable
private fun TvContent(t: TvDetail, onOpenSeason: (Int, Int, String?, String?) -> Unit, onAddWatchlist: (Int, String) -> Unit) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().verticalScroll(scrollState)) {
        Backdrop(t.backdrop ?: t.poster)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(t.title ?: "", style = MaterialTheme.typography.headlineSmall)
            Text(
                tvMetaLine(t),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!t.genres.isNullOrEmpty()) {
                Text(t.genres!!.joinToString("  ·  "), style = MaterialTheme.typography.labelMedium)
            }
            if (!t.creators.isNullOrEmpty()) {
                Text("Created by: ${t.creators!!.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { scope.launch { scrollState.animateScrollTo(scrollState.maxValue) } }) { Text("Episodes") }
                OutlinedButton(onClick = { onAddWatchlist(t.id, "tv") }) { Text("+ Watchlist") }
            }
            t.overview?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (!t.cast.isNullOrEmpty()) CastRow(t.cast!!)
            if (!t.seasons.isNullOrEmpty()) {
                Text("Seasons", style = MaterialTheme.typography.titleMedium)
                t.seasons!!.forEach { se ->
                    SeasonRow(se.season_number ?: 0, se.name) { onOpenSeason(t.id, se.season_number ?: 0, t.title, t.year) }
                }
            }
        }
    }
}
