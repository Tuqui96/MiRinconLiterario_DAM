/**
 * Mi Rincón Literario
 * Fichero: Theme.kt
 * Funcionalidad: Tema Material 3 de la aplicación (claro y oscuro, formas redondeadas y sin color dinámico
 *                para mantener la identidad visual).
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = LavenderNight, onPrimary = LavenderDeep,
    primaryContainer = LavenderNightContainer, onPrimaryContainer = LavenderLight,
    secondary = CoralNight, onSecondary = CoralDeep,
    secondaryContainer = CoralNightContainer, onSecondaryContainer = CoralLight,
    tertiary = TealNight, onTertiary = Color(0xFF00382C),
    background = NightBg, onBackground = TextNight,
    surface = NightBg, onSurface = TextNight,
    surfaceVariant = NightVariant, onSurfaceVariant = TextNightSoft,
    surfaceContainerLowest = NightBg, surfaceContainerLow = NightSurface, surfaceContainer = NightSurface,
    surfaceContainerHigh = NightVariant, surfaceContainerHighest = NightVariant,
    outline = Color(0xFF948EA3), outlineVariant = OutlineNight
)

private val LightColorScheme = lightColorScheme(
    primary = Lavender, onPrimary = Color.White,
    primaryContainer = LavenderLight, onPrimaryContainer = LavenderDeep,
    secondary = Coral, onSecondary = Color.White,
    secondaryContainer = CoralLight, onSecondaryContainer = CoralDeep,
    tertiary = Teal, onTertiary = Color.White,
    background = GreyBg, onBackground = Ink,
    surface = GreyBg, onSurface = Ink,
    surfaceVariant = GreyVariant, onSurfaceVariant = InkSoft,
    surfaceContainerLowest = GreySurface, surfaceContainerLow = GreySurface, surfaceContainer = GreySurface,
    surfaceContainerHigh = GreyVariant, surfaceContainerHighest = GreyVariant,
    outline = Color(0xFF857E96), outlineVariant = Outline
)

/** Esquinas más redondeadas para tarjetas, botones, diálogos y campos. */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MiRinconLiterarioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
