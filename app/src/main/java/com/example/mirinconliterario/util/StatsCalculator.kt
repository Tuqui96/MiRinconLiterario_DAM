/**
 * Mi Rincón Literario
 * Fichero: StatsCalculator.kt
 * Funcionalidad: Cálculos puros (sin Firebase) de las estadísticas de lectura, la ordenación/filtrado
 *                de la biblioteca y la regla de protección de spoilers. Se prueban con tests unitarios.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.util

import com.example.mirinconliterario.data.model.BookCollection
import com.example.mirinconliterario.data.model.EstadoLectura
import com.example.mirinconliterario.data.model.Formato
import com.example.mirinconliterario.data.model.Reading
import com.example.mirinconliterario.data.model.UserBook
import kotlin.math.roundToInt

data class CollectionProgress(val name: String, val read: Int, val total: Int)

data class ReadingStats(
    val totalBooks: Int = 0,
    val totalPages: Int = 0,
    val totalAudioMinutes: Int = 0,
    val booksByPeriod: List<Pair<String, Int>> = emptyList(),
    val pagesByPeriod: List<Pair<String, Int>> = emptyList(),
    val topGenres: List<Pair<String, Int>> = emptyList(),
    val topAuthors: List<Pair<String, Int>> = emptyList(),
    /** Clave: valoración (0.5 a 5.0) -> número de libros. */
    val ratingDistribution: List<Pair<Double, Int>> = emptyList(),
    val formats: List<Pair<Formato, Int>> = emptyList(),
    val collections: List<CollectionProgress> = emptyList()
)

object StatsCalculator {

    /** Una lectura cuenta como terminada si su estado es LEIDO. */
    private fun finished(r: Reading) = r.status == EstadoLectura.LEIDO

    /**
     * @param year si es null, agrupa por año; si no, agrupa por mes dentro de ese año.
     */
    fun compute(
        readings: List<Reading>,
        library: List<UserBook>,
        collections: List<BookCollection>,
        year: Int? = null
    ): ReadingStats {
        val done = readings.filter { finished(it) && it.endDate > 0L }
            .filter { year == null || it.endDate.toYear() == year }

        fun period(r: Reading) = if (year == null) r.endDate.toYear().toString() else r.endDate.toMonthKey()
        val books = done.groupingBy { period(it) }.eachCount().toSortedMap().toList()
        val pages = done.filter { it.format != Formato.AUDIOLIBRO }
            .groupBy { period(it) }.mapValues { e -> e.value.sumOf { it.totalPages } }.toSortedMap().toList()

        // Los géneros y autores actuales están en la biblioteca (se pueden editar); si no, los de la lectura
        val byBook = library.associateBy { it.bookId }
        val genres = done.flatMap { byBook[it.bookId]?.genreIds ?: it.genreIds }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.take(6).map { genreName(it.key) to it.value }
        val authors = done.flatMap { byBook[it.bookId]?.authorNames ?: it.authorNames }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.take(6).map { it.key to it.value }

        val doneBookIds = done.map { it.bookId }.toSet()
        val rated = library.filter { it.rating > 0.0 && (year == null || it.bookId in doneBookIds) }
        val ratingDist = rated.groupingBy { (it.rating * 2).roundToInt() / 2.0 }.eachCount()
            .toSortedMap().toList()

        val formats = done.groupingBy { it.format }.eachCount().toList()

        val readIds = library.filter { it.status == EstadoLectura.LEIDO }.map { it.bookId }.toSet()
        // Solo cuentan los libros que siguen en la biblioteca (una colección puede guardar referencias viejas)
        val colProgress = collections.map { c ->
            val existing = c.bookIds.distinct().filter { it in byBook }
            CollectionProgress(c.name, existing.count { it in readIds }, existing.size)
        }

        return ReadingStats(
            totalBooks = done.size,
            totalPages = done.filter { it.format != Formato.AUDIOLIBRO }.sumOf { it.totalPages },
            totalAudioMinutes = done.filter { it.format == Formato.AUDIOLIBRO }.sumOf { it.totalMinutes },
            booksByPeriod = books, pagesByPeriod = pages, topGenres = genres, topAuthors = authors,
            ratingDistribution = ratingDist, formats = formats, collections = colProgress
        )
    }

    /** Años en los que hay lecturas terminadas (para el selector de año). */
    fun years(readings: List<Reading>): List<Int> =
        readings.filter { finished(it) && it.endDate > 0L }.map { it.endDate.toYear() }.distinct().sortedDescending()
}

enum class LibrarySort { TITULO, AUTOR, FECHA, VALORACION }

object LibraryFilter {
    fun apply(
        books: List<UserBook>,
        status: EstadoLectura?,
        query: String,
        genreId: String?,
        format: Formato?,
        author: String?,
        collectionBookIds: Set<String>?,
        sort: LibrarySort
    ): List<UserBook> {
        val q = query.trim().lowercase()
        val filtered = books.filter { b ->
            (status == null || b.status == status) &&
                (q.isEmpty() || b.title.lowercase().contains(q) || b.authorNames.any { it.lowercase().contains(q) }) &&
                (genreId == null || genreId in b.genreIds) &&
                (format == null || b.format == format) &&
                (author == null || author in b.authorNames) &&
                (collectionBookIds == null || b.bookId in collectionBookIds)
        }
        return when (sort) {
            LibrarySort.TITULO -> filtered.sortedBy { it.title.lowercase() }
            LibrarySort.AUTOR -> filtered.sortedBy { it.authorNames.firstOrNull().orEmpty().lowercase() }
            LibrarySort.FECHA -> filtered.sortedByDescending { it.addedAt }
            LibrarySort.VALORACION -> filtered.sortedByDescending { it.rating }
        }
    }
}

object SpoilerGuard {
    /** Un comentario de lectura conjunta solo se ve si su página no supera mi progreso. */
    fun isVisible(commentPage: Int, myProgress: Int, isMine: Boolean = false): Boolean =
        isMine || commentPage <= myProgress
}
