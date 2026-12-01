package com.app.torrent_app.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowRight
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.app.torrent_app.data.CastMember
import com.app.torrent_app.data.DiscoverRepository
import com.app.torrent_app.data.MovieDetail
import com.app.torrent_app.data.SeasonSummary
import com.app.torrent_app.data.SettingsStore
import com.app.torrent_app.data.TvDetail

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
                    SeasonRow(se) { onOpenSeason(t.id, se.season_number ?: 0, t.title, t.year) }
                }
            }
        }
    }
}

@Composable
private fun Backdrop(url: String?) {
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
    )
}

@Composable
private fun CastRow(cast: List<CastMember>) {
    Text("Cast", style = MaterialTheme.typography.titleMedium)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(cast) { c ->
            Column(Modifier.width(90.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (c.photo != null) {
                    AsyncImage(
                        model = c.photo,
                        contentDescription = c.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(72.dp).clip(CircleShape),
                    )
                } else {
                    Box(
                        Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            (c.name ?: "?").trim().split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString(""),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    c.name ?: "", style = MaterialTheme.typography.labelSmall,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                c.character?.let {
                    Text(
                        it, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun SeasonRow(s: SeasonSummary, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        AsyncImage(
            model = s.poster,
            contentDescription = s.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.width(72.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(6.dp)),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(s.name ?: "Season ${s.season_number}", style = MaterialTheme.typography.bodyLarge)
            Text(
                listOfNotNull(s.air_date?.take(4), "${s.episode_count ?: 0} episodes").joinToString("  ·  "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            s.overview?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(2.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

private fun metaLine(year: String?, runtime: Int?, rating: Double?): String {
    val parts = mutableListOf<String>()
    year?.let { parts.add(it) }
    runtime?.let { if (it > 0) parts.add("$it min") }
    rating?.let { if (it > 0) parts.add("\u2605 %.1f".format(it)) }
    return parts.joinToString("  ·  ")
}

private fun tvMetaLine(t: TvDetail): String {
    val parts = mutableListOf<String>()
    t.year?.let { parts.add(it) }
    t.number_of_seasons?.let { parts.add(if (it == 1) "1 season" else "$it seasons") }
    t.rating?.let { if (it > 0) parts.add("\u2605 %.1f".format(it)) }
    return parts.joinToString("  ·  ")
}