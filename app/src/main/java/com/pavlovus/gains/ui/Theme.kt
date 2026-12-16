package com.pavlovus.gains.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Same palette as the lock-screen card: one accent for the action, one colour for what is done. */
object GainsColors {
    val Accent = Color(0xFF3D7BFF)
    val Done = Color(0xFF2EAD6B)
    val Quiet = Color(0xFF8A94A6)
    val Background = Color(0xFF0F1115)
    val Surface = Color(0xFF181B21)
    val SurfaceHigh = Color(0xFF22262E)
}

@Composable
fun GainsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = GainsColors.Accent,
            onPrimary = Color.White,
            secondary = GainsColors.Done,
            background = GainsColors.Background,
            surface = GainsColors.Surface,
            surfaceVariant = GainsColors.SurfaceHigh,
            surfaceContainer = GainsColors.Surface,
            surfaceContainerHigh = GainsColors.SurfaceHigh,
            surfaceContainerLow = GainsColors.Surface,
            onSurfaceVariant = GainsColors.Quiet,
        ),
        content = content,
    )
}
