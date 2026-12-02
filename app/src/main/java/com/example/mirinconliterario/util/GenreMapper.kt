/**
 * Mi Rincón Literario
 * Fichero: GenreMapper.kt
 * Funcionalidad: Traduce las categorías/temas en inglés que devuelven las APIs de libros a los géneros maestros
 *                en español de la app. Lo que no se reconoce se descarta (los temas de las APIs son muy ruidosos).
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.util

object GenreMapper {
    /** Fragmento en minúsculas (inglés o español) -> nombre del género maestro. */
    private val rules: List<Pair<String, String>> = listOf(
        "science fiction" to "Ciencia ficción", "ciencia ficción" to "Ciencia ficción", "dystopia" to "Ciencia ficción",
        "fantasy" to "Fantasía", "fantasía" to "Fantasía",
        "mystery" to "Misterio", "detective" to "Misterio", "misterio" to "Misterio",
        "thriller" to "Thriller", "suspense" to "Thriller",
        "romance" to "Romance", "love stories" to "Romance",
        "horror" to "Terror", "terror" to "Terror",
        "historical" to "Histórica", "histórica" to "Histórica",
        "adventure" to "Aventuras", "aventura" to "Aventuras",
        "young adult" to "Juvenil", "juvenile" to "Juvenil", "juvenil" to "Juvenil",
        "children" to "Infantil", "infantil" to "Infantil",
        "poetry" to "Poesía", "poesía" to "Poesía",
        "essay" to "Ensayo", "ensayo" to "Ensayo",
        "biograph" to "Biografía",
        "self-help" to "Autoayuda", "autoayuda" to "Autoayuda",
        "comic" to "Cómic", "graphic novel" to "Cómic",
        "classic" to "Clásicos", "clásico" to "Clásicos",
        "humor" to "Humor", "humour" to "Humor",
        "drama" to "Drama",
        "fiction" to "Novela", "novel" to "Novela", "novela" to "Novela"
    )

    /** Devuelve hasta [max] ids de género maestro, sin repetir y en el orden de aparición. */
    fun toGenreIds(raw: List<String>, max: Int = 4): List<String> =
        raw.flatMap { it.split("/") }
            .mapNotNull { text ->
                val t = text.trim().lowercase()
                rules.firstOrNull { (key, _) -> t.contains(key) }?.second?.slug()
            }
            .distinct()
            .take(max)
}
