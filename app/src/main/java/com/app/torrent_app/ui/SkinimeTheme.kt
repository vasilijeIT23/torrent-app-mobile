package com.app.torrent_app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SkinimeColors = darkColorScheme(
    primary = Color(0xFFFF8000),
    onPrimary = Color(0xFF3A1E00),
    secondary = Color(0xFFFF8000),
    onSecondary = Color(0xFF3A1E00),
    secondaryContainer = Color(0xFF3A2A15),
    onSecondaryContainer = Color(0xFFFFC58A),
    primaryContainer = Color(0xFF3A2A15),
    onPrimaryContainer = Color(0xFFFFC58A),
    background = Color(0xFF17130F),
    onBackground = Color(0xFFF7F2EA),
    surface = Color(0xFF241D15),
    onSurface = Color(0xFFF7F2EA),
    surfaceVariant = Color(0xFF2E251B),
    onSurfaceVariant = Color(0xFFA08A70),
    outline = Color(0xFF4A3F30),
    outlineVariant = Color(0xFF332A20),
    error = Color(0xFFE2795A),
    onError = Color(0xFF2A0F00),
)

@Composable
fun SkinimeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = SkinimeColors, content = content)
}