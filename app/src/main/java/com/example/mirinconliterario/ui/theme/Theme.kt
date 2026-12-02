/**
 * Mi Rincón Literario
 * Fichero: Theme.kt
 * Funcionalidad: Tema Material 3 de la aplicación (claro y oscuro, sin color dinámico para mantener la identidad).
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = RoseNight, onPrimary = Ink, primaryContainer = Burgundy, onPrimaryContainer = BurgundyLight,
    secondary = GoldNight, onSecondary = Ink, secondaryContainer = Color(0xFF4A3A22), onSecondaryContainer = GoldLight,
    tertiary = Color(0xFF9DBA92), background = NightBg, onBackground = PaperText,
    surface = NightBg, onSurface = PaperText, surfaceVariant = NightSurface, onSurfaceVariant = Color(0xFFCDBFB2)
)

private val LightColorScheme = lightColorScheme(
    primary = Burgundy, onPrimary = Color.White, primaryContainer = BurgundyLight, onPrimaryContainer = Ink,
    secondary = Gold, onSecondary = Color.White, secondaryContainer = GoldLight, onSecondaryContainer = Ink,
    tertiary = Moss, background = Paper, onBackground = Ink,
    surface = Paper, onSurface = Ink, surfaceVariant = PaperDark, onSurfaceVariant = InkSoft
)

@Composable
fun MiRinconLiterarioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
