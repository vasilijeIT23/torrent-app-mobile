package com.app.torrent_app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.app.torrent_app.data.CastMember
import com.app.torrent_app.data.ExistingSubs
import com.app.torrent_app.data.TvDetail

// Pieces shared by the Discover and Library detail screens (movie, show, episode).

@Composable
fun Backdrop(url: String?) {
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
    )
}

@Composable
fun CastRow(cast: List<CastMember>, title: String = "Cast") {
    Text(title, style = MaterialTheme.typography.titleMedium)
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
                    textAlign = TextAlign.Center,
                )
                c.character?.let {
                    Text(
                        it, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** Season list row: just the number and name. */
@Composable
fun SeasonRow(number: Int, name: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(seasonLabel(number, name), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

private fun seasonLabel(number: Int, name: String?): String = when {
    number == 0 -> name?.takeIf { it.isNotBlank() } ?: "Specials"
    name.isNullOrBlank() || name == "Season $number" -> "Season $number"
    else -> "Season $number  ·  $name"
}

/** (language, source) rows for [SubtitlesList]. */
fun ExistingSubs.rows(): List<Pair<String, String>> =
    (embedded ?: emptyList()).map { it.uppercase() to "Built-in" } +
            (sidecar ?: emptyList()).map { it.uppercase() to "Downloaded" }

/** Collapsible "Subtitles (n)" table: language + where it comes from. */
@Composable
fun SubtitlesList(list: List<Pair<String, String>>) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Row(
            Modifier.clickable { expanded = !expanded }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Subtitles (${list.size})", style = MaterialTheme.typography.titleSmall)
            Icon(
                if (expanded) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowRight,
                contentDescription = null,
            )
        }
        if (expanded) {
            if (list.isEmpty()) {
                Text("None", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Text("Language", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Source", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                list.forEach { (lang, src) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text(lang, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text(src, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

fun metaLine(year: String?, runtime: Int?, rating: Double?): String {
    val parts = mutableListOf<String>()
    year?.let { parts.add(it) }
    runtime?.let { if (it > 0) parts.add("$it min") }
    rating?.let { if (it > 0) parts.add("★ %.1f".format(it)) }
    return parts.joinToString("  ·  ")
}

fun tvMetaLine(t: TvDetail): String {
    val parts = mutableListOf<String>()
    t.year?.let { parts.add(it) }
    t.number_of_seasons?.let { parts.add(if (it == 1) "1 season" else "$it seasons") }
    t.rating?.let { if (it > 0) parts.add("★ %.1f".format(it)) }
    return parts.joinToString("  ·  ")
}
