package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Kinetic Noir Dark Color Scheme
val NoirColorScheme = darkColorScheme(
    primary = NoirPrimary,
    primaryContainer = NoirPrimaryContainer,
    onPrimary = Color.Black,
    onPrimaryContainer = Color(0xFF006B71),
    secondary = NoirSecondaryContainer,
    secondaryContainer = NoirSecondaryContainer,
    onSecondary = Color.Black,
    onSecondaryContainer = Color(0xFF480063),
    background = NoirBackground,
    onBackground = NoirOnSurface,
    surface = NoirSurface,
    onSurface = NoirOnSurface,
    surfaceVariant = NoirSurfaceContainer,
    onSurfaceVariant = NoirOnSurfaceVariant,
    outline = NoirOutline,
    outlineVariant = Color(0xFF3A494B)
)

// MindPing Light Color Scheme
val PingColorScheme = lightColorScheme(
    primary = PingPrimary,
    primaryContainer = PingPrimaryContainer,
    onPrimary = Color.White,
    onPrimaryContainer = Color(0xFFDAD7FF),
    secondary = PingSecondary,
    secondaryContainer = PingSecondaryContainer,
    onSecondary = Color.White,
    onSecondaryContainer = Color(0xFF5C647A),
    background = PingBackground,
    onBackground = PingOnSurface,
    surface = PingSurface,
    onSurface = PingOnSurface,
    surfaceVariant = PingSurfaceContainerLow,
    onSurfaceVariant = PingOnSurfaceVariant,
    outline = PingOutline,
    outlineVariant = Color(0xFFC7C4D8),
    error = PingError,
    errorContainer = PingErrorContainer,
    onErrorContainer = PingOnErrorContainer
)

@Composable
fun MindPingTheme(
    isDarkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (isDarkTheme) NoirColorScheme else PingColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
