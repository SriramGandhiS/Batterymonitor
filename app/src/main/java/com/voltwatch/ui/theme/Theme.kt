package com.voltwatch.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val VoltLightColorScheme = lightColorScheme(
    primary = VoltPrimary,
    onPrimary = VoltOnSurface,
    secondary = VoltAccent,
    onSecondary = Color.White,
    background = VoltBackground,
    onBackground = VoltOnSurface,
    surface = VoltSurface,
    onSurface = VoltOnSurface,
    surfaceVariant = VoltSurfaceHigh,
    onSurfaceVariant = VoltOnSurfaceVariant,
    error = VoltRed,
    onError = Color.White
)

@Composable
fun VoltWatchTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VoltLightColorScheme,
        typography = VoltTypography,
        content = content
    )
}
