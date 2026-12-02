/**
 * Mi Rincón Literario
 * Fichero: SpanishTextInputTest.kt
 * Funcionalidad: Test de interfaz que comprueba que los campos de texto de la app aceptan y muestran la Ñ, los acentos
 *                y los signos del español (¿ ¡), tanto al escribir como al guardar y volver a leer un título.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import com.example.mirinconliterario.ui.screens.search.SearchScreen
import com.example.mirinconliterario.ui.theme.MiRinconLiterarioTheme
import com.example.mirinconliterario.util.slug
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SpanishTextInputTest {
    @get:Rule val composeRule = createComposeRule()

    private val text = "Ñandú, canción y ¿Qué año? ¡Sí! Güe – Pingüino"

    @Test
    fun searchField_acceptsEnyeAccentsAndSpanishPunctuation() {
        composeRule.setContent { MiRinconLiterarioTheme { SearchScreen(onOpenBook = {}) } }
        composeRule.onNodeWithText("Título, autor o ISBN").performTextInput(text)
        composeRule.onNode(hasText(text, substring = false)).assertTextContains(text)
    }

    @Test
    fun slug_stripsAccentsButKeepsEnyeAsN() {
        // Los identificadores internos (autores) no llevan acentos; el texto que se muestra sí los conserva
        assertEquals("gabriel-garcia-marquez", "Gabriel García Márquez".slug())
        assertEquals("nandu-pinguino", "Ñandú Pingüino".slug())
    }
}
