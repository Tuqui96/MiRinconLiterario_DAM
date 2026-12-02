/**
 * Mi Rincón Literario
 * Fichero: ComponentsUiTest.kt
 * Funcionalidad: Tests de interfaz (Compose Testing) de componentes reutilizables que no dependen de Firebase.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.mirinconliterario.ui.components.SpoilerText
import com.example.mirinconliterario.ui.theme.MiRinconLiterarioTheme
import org.junit.Rule
import org.junit.Test

class ComponentsUiTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun spoilerText_isHiddenUntilUserTapsShow() {
        composeRule.setContent { MiRinconLiterarioTheme { SpoilerText("El asesino es el mayordomo", hasSpoilers = true) } }
        composeRule.onNodeWithText("Esta opinión contiene spoilers.").assertIsDisplayed()
        composeRule.onNodeWithText("Mostrar").performClick()
        composeRule.onNodeWithText("El asesino es el mayordomo").assertIsDisplayed()
    }

    @Test
    fun spoilerText_withoutSpoilers_isShownDirectly() {
        composeRule.setContent { MiRinconLiterarioTheme { SpoilerText("Me encantó", hasSpoilers = false) } }
        composeRule.onNodeWithText("Me encantó").assertIsDisplayed()
    }
}
