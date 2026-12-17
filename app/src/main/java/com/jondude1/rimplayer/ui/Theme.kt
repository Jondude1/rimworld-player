package com.jondude1.rimplayer.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Amber = Color(0xFFE8B04B)
val Night = Color(0xFF10151B)
val Panel = Color(0xFF1A222B)
val Muted = Color(0xFFA7B1BC)
val Good = Color(0xFF7BC67E)
val Bad = Color(0xFFE57373)

@Composable
fun RimTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Amber,
            onPrimary = Night,
            background = Night,
            surface = Panel,
            surfaceVariant = Panel,
            onSurface = Color(0xFFEDEFF2),
            onSurfaceVariant = Muted,
            secondary = Color(0xFF9FD3FF),
        ),
        content = content,
    )
}
