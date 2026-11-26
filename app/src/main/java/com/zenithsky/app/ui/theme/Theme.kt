package com.zenithsky.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta ZenithSky: azul noche + celeste cielo + acento ámbar
private val Navy = Color(0xFF0B2545)
private val Sky = Color(0xFF3E7CB1)
private val SkyLight = Color(0xFFD6E6F5)
private val Amber = Color(0xFFF2A541)

private val LightColors = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    primaryContainer = SkyLight,
    onPrimaryContainer = Navy,
    secondary = Sky,
    onSecondary = Color.White,
    tertiary = Amber,
    background = Color(0xFFF6F8FB),
    surface = Color.White,
    surfaceVariant = Color(0xFFE8EEF5)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9CC3E8),
    onPrimary = Navy,
    primaryContainer = Color(0xFF1D3B5E),
    onPrimaryContainer = SkyLight,
    secondary = Color(0xFF7FB0DB),
    tertiary = Amber
)

@Composable
fun ZenithSkyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
