package com.app.torrent_app.ui.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.torrent_app.data.DiscoverRepository
import com.app.torrent_app.data.SettingsStore
import com.app.torrent_app.data.TvDetail
import com.app.torrent_app.ui.common.Backdrop
import com.app.torrent_app.ui.common.CastRow
import com.app.torrent_app.ui.common.tvMetaLine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryShowDetail(
    folder: String,
    tmdbId: Int,
    onBack: () -> Unit,
    onOpenSeasons: () -> Unit,
) {
    val context = LocalContext.current
    val discoverRepo = remember { DiscoverRepository(SettingsStore(context.applicationContext)) }

    val (parsedTitle, parsedYear) = remember(folder) { parseFolder(folder) }
    var detail by remember { mutableStateOf<TvDetail?>(null) }
    var detailError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(tmdbId) {
        if (tmdbId > 0) {
            try {
                detail = discoverRepo.tv(tmdbId)
            } catch (e: Exception) {
                detailError = e.message ?: e.toString()
            }
        }
    }

    val title = detail?.title ?: parsedTitle
    val meta = detail?.let { tvMetaLine(it) } ?: parsedYear

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
        ) {
            Backdrop(detail?.backdrop ?: detail?.poster)
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                meta?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                detail?.genres?.takeIf { it.isNotEmpty() }?.let {
                    Text(it.joinToString("  ·  "), style = MaterialTheme.typography.labelMedium)
                }
                detail?.creators?.takeIf { it.isNotEmpty() }?.let {
                    Text("Created by: ${it.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
                }
                Button(onClick = onOpenSeasons) { Text("Seasons") }
                detailError?.let {
                    Text("Couldn't load details: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                detail?.overview?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                detail?.cast?.takeIf { it.isNotEmpty() }?.let { CastRow(it) }
            }
        }
    }
}
