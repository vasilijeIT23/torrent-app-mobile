package com.app.torrent_app.ui.library

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.app.torrent_app.data.DiscoverRepository
import com.app.torrent_app.data.LibraryRepository
import com.app.torrent_app.data.MovieDetail
import com.app.torrent_app.data.SettingsStore
import com.app.torrent_app.data.SubtitleRepository
import com.app.torrent_app.ui.common.CastRow
import com.app.torrent_app.ui.common.SubtitlesList
import com.app.torrent_app.ui.common.rows
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryMovieDetail(
    folder: String,
    tmdbId: Int,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    onAddSubtitle: () -> Unit = {},
    onFixMatch: () -> Unit = {},
) {
    val context = LocalContext.current
    val libRepo = remember { LibraryRepository(SettingsStore(context.applicationContext)) }
    val discoverRepo = remember { DiscoverRepository(SettingsStore(context.applicationContext)) }
    val subRepo = remember { SubtitleRepository(SettingsStore(context.applicationContext)) }
    val scope = rememberCoroutineScope()

    val (parsedTitle, parsedYear) = remember(folder) { parseFolder(folder) }
    var detail by remember { mutableStateOf<MovieDetail?>(null) }
    var subs by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    var detailError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(tmdbId) {
        if (tmdbId > 0) {
            try {
                detail = discoverRepo.movie(tmdbId)
            } catch (e: Exception) {
                detailError = e.message ?: e.toString()
            }
        }
    }

    LaunchedEffect(folder) {
        try {
            val vp = subRepo.movieVideo(folder)
            subs = if (vp != null) {
                subRepo.existing(vp).rows()
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            subs = emptyList()
        }
    }

    val title = detail?.title ?: parsedTitle
    val year = detail?.year ?: parsedYear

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
            AsyncImage(
                model = detail?.backdrop ?: detail?.poster,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            )
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                year?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                subs?.let { SubtitlesList(it) }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = onAddSubtitle) { Text("Add subtitle") }
                    OutlinedButton(onClick = onFixMatch) { Text("Fix match") }
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text("Delete") }
                }

                detail?.director?.let { Text("Director: $it", style = MaterialTheme.typography.bodyMedium) }
                detail?.overview?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                detail?.cast?.takeIf { it.isNotEmpty() }?.let { CastRow(it) }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { if (!deleting) confirmDelete = false },
            title = { Text("Delete from server?") },
            text = { Text("This permanently removes \"$title\" from the share.") },
            confirmButton = {
                TextButton(
                    enabled = !deleting,
                    onClick = {
                        scope.launch {
                            deleting = true
                            try {
                                libRepo.delete("movies/$folder")
                                LibraryCache.movies = null   // force a reload on return
                                Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
                                confirmDelete = false
                                onDeleted()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Delete failed: ${e.message}", Toast.LENGTH_LONG).show()
                            } finally {
                                deleting = false
                            }
                        }
                    },
                ) { Text(if (deleting) "Deleting…" else "Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(enabled = !deleting, onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

internal fun parseFolder(folder: String): Pair<String, String?> {
    val m = Regex("^(.*?)\\((\\d{4})\\)").find(folder)
    return if (m != null) m.groupValues[1].trim() to m.groupValues[2] else folder to null
}