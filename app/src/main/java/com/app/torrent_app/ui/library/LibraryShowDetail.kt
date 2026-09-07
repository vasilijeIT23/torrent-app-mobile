package com.app.torrent_app.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.torrent_app.data.DiscoverRepository
import com.app.torrent_app.data.SeasonSummary
import com.app.torrent_app.data.SettingsStore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryShowDetail(
    folder: String?,
    tmdbId: Int,
    onBack: () -> Unit,
    onOpenSeason: (season: Int, title: String, year: String?) -> Unit,
) {
    val context = LocalContext.current
    val discover = remember { DiscoverRepository(SettingsStore(context.applicationContext)) }

    var title by remember { mutableStateOf(folder ?: "") }
    var year by remember { mutableStateOf<String?>(null) }
    var seasons by remember { mutableStateOf(listOf<SeasonSummary>()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(tmdbId) {
        loading = true; error = null
        try {
            if (tmdbId > 0) {
                val d = discover.tv(tmdbId)
                title = d.title ?: folder ?: ""
                year = d.year
                seasons = (d.seasons ?: emptyList()).filter { (it.season_number ?: 0) > 0 }
            }
        } catch (e: Exception) { error = e.message ?: "Failed to load" }
        finally { loading = false }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") } },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Error: $error", color = MaterialTheme.colorScheme.error)
                }
                else -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(seasons) { sea ->
                        val n = sea.season_number ?: 0
                        Row(
                            Modifier.fillMaxWidth().clickable { onOpenSeason(n, title, year) }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            AsyncImage(
                                model = sea.poster, contentDescription = sea.name, contentScale = ContentScale.Crop,
                                modifier = Modifier.width(72.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(6.dp)),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(sea.name ?: "Season $n", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    listOfNotNull(sea.air_date?.take(4), "${sea.episode_count ?: 0} episodes").joinToString("  ·  "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                sea.overview?.takeIf { it.isNotBlank() }?.let {
                                    Spacer(Modifier.height(2.dp))
                                    Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null)
                        }
                    }
                }
            }
        }
    }
}