package com.yadavjii.vidplus.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val VidPlayColors = darkColorScheme(
    primary = Color(0xFFB7C5FF),
    secondary = Color(0xFFB8C8E8),
    background = Color(0xFF10131A),
    surface = Color(0xFF171B24)
)

@Composable
fun VidPlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VidPlayColors,
        content = content
    )
}
