package com.example.agropulse.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = Forest700,
    onPrimary = SurfaceLight,
    primaryContainer = Sage400,
    onPrimaryContainer = Forest900,
    secondary = Moss600,
    onSecondary = SurfaceLight,
    background = Sand100,
    onBackground = TextPrimary,
    surface = SurfaceLight,
    onSurface = TextPrimary,
    surfaceVariant = Mist100,
    onSurfaceVariant = TextMuted,
    outline = Sage400,
    tertiary = SkySoft,
    error = AlertWarm
)

private val DarkColorScheme = darkColorScheme(
    primary = Sage400,
    onPrimary = Forest900,
    secondary = Moss600,
    background = Forest900,
    onBackground = SurfaceLight,
    surface = Forest800,
    onSurface = SurfaceLight,
    surfaceVariant = Forest700,
    onSurfaceVariant = Mist100
)

@Composable
fun AgroPulseTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
