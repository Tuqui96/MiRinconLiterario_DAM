/**
 * Mi Rincón Literario
 * Fichero: Extensions.kt
 * Funcionalidad: Utilidades comunes: UiState, formateadores, slugs y lista maestra de géneros.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.util

import androidx.annotation.StringRes
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Estado de una operación o pantalla. */
sealed class UiState<out T> {
    data object Idle : UiState<Nothing>()
    data object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(@StringRes val messageRes: Int, val detail: String? = null) : UiState<Nothing>()
}

/** Convierte un texto en un identificador estable: "Gabriel García Márquez" -> "gabriel-garcia-marquez". */
fun String.slug(): String =
    Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')

fun Long.toDateString(): String =
    if (this <= 0L) "—" else SimpleDateFormat("dd/MM/yyyy", Locale("es", "ES")).format(Date(this))

fun Long.toMonthKey(): String = SimpleDateFormat("yyyy-MM", Locale.ROOT).format(Date(this))

fun Long.toYear(): Int = SimpleDateFormat("yyyy", Locale.ROOT).format(Date(this)).toInt()

/** Minutos -> "hh:mm". */
fun Int.toHoursMinutes(): String = "%d:%02d".format(this / 60, this % 60)

/**
 * Convierte "hh:mm", "hh:mm:ss" (o solo minutos) en minutos. Los segundos se redondean al minuto más cercano.
 * Devuelve null si no es válido.
 */
fun parseHoursMinutes(text: String): Int? {
    val t = text.trim()
    if (t.contains(":")) {
        val p = t.split(":")
        if (p.size !in 2..3) return null
        val h = p[0].toIntOrNull() ?: return null
        val m = p[1].toIntOrNull() ?: return null
        val s = if (p.size == 3) p[2].toIntOrNull() ?: return null else 0
        if (h < 0 || m !in 0..59 || s !in 0..59) return null
        return h * 60 + m + if (s >= 30) 1 else 0
    }
    return t.toIntOrNull()?.takeIf { it >= 0 }
}

/** Géneros maestros (se siembran en la colección genres si está vacía). */
val DEFAULT_GENRES: List<String> = listOf(
    "Novela", "Fantasía", "Ciencia ficción", "Misterio", "Thriller", "Romance",
    "Terror", "Histórica", "Aventuras", "Juvenil", "Infantil", "Poesía",
    "Ensayo", "Biografía", "Autoayuda", "Cómic", "Clásicos", "Humor", "Drama"
)

/** Nombre legible de un género a partir de su id (se busca en la lista maestra). */
fun genreName(id: String): String =
    DEFAULT_GENRES.firstOrNull { it.slug() == id } ?: id.replace('-', ' ').replaceFirstChar { it.uppercase() }
