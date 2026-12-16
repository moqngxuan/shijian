package com.example.shijian.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF2E6B5F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB7DED2),
    onPrimaryContainer = Color(0xFF002019),
    secondary = Color(0xFF8A5A3B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0D9C4),
    onSecondaryContainer = Color(0xFF3E2516),
    surface = Color(0xFFFBF7EE),
    onSurface = Color(0xFF2A2622),
    surfaceVariant = Color(0xFFF0EAD9),
    onSurfaceVariant = Color(0xFF5B5346),
    background = Color(0xFFFBF7EE),
    onBackground = Color(0xFF2A2622)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7FD1BE),
    onPrimary = Color(0xFF00382D),
    primaryContainer = Color(0xFF1C5145),
    onPrimaryContainer = Color(0xFFB7DED2),
    secondary = Color(0xFFE0B592),
    onSecondary = Color(0xFF422710),
    secondaryContainer = Color(0xFF5E3E24),
    onSecondaryContainer = Color(0xFFF0D9C4),
    surface = Color(0xFF1E1B16),
    onSurface = Color(0xFFE6E0D3),
    surfaceVariant = Color(0xFF2B2720),
    onSurfaceVariant = Color(0xFFC8BDA9),
    background = Color(0xFF1E1B16),
    onBackground = Color(0xFFE6E0D3)
)

@Composable
fun ShijianTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
