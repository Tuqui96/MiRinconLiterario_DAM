/**
 * Mi Rincón Literario
 * Fichero: StatsAndLogicTest.kt
 * Funcionalidad: Tests unitarios (JUnit) de las estadísticas, el filtrado de la biblioteca,
 *                la protección de spoilers, las validaciones y los formateadores.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario

import com.example.mirinconliterario.data.model.BookCollection
import com.example.mirinconliterario.data.model.EstadoLectura
import com.example.mirinconliterario.data.model.Formato
import com.example.mirinconliterario.data.model.Reading
import com.example.mirinconliterario.data.model.UserBook
import com.example.mirinconliterario.util.CoverUtils
import com.example.mirinconliterario.util.Isbn
import com.example.mirinconliterario.util.LibraryFilter
import com.example.mirinconliterario.util.LibrarySort
import com.example.mirinconliterario.util.SpoilerGuard
import com.example.mirinconliterario.util.StatsCalculator
import com.example.mirinconliterario.util.Validators
import com.example.mirinconliterario.util.parseHoursMinutes
import com.example.mirinconliterario.util.slug
import com.example.mirinconliterario.util.toHoursMinutes
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsAndLogicTest {

    private fun millis(year: Int, month: Int, day: Int = 10): Long =
        Calendar.getInstance().apply { set(year, month - 1, day, 12, 0, 0) }.timeInMillis

    private fun reading(book: String, end: Long, pages: Int = 300, format: Formato = Formato.FISICO,
                        status: EstadoLectura = EstadoLectura.LEIDO, minutes: Int = 0) =
        Reading(bookId = book, title = book, authorNames = listOf("Autora $book"), genreIds = listOf("novela"),
            format = format, endDate = end, startDate = end - 1000, totalPages = pages, totalMinutes = minutes, status = status)

    @Test
    fun stats_countBooksAndPages() {
        val readings = listOf(
            reading("a", millis(2025, 1), 200),
            reading("b", millis(2025, 1), 300),
            reading("c", millis(2025, 3), 100),
            reading("d", millis(2025, 3), 999, status = EstadoLectura.ABANDONADO)
        )
        val s = StatsCalculator.compute(readings, emptyList(), emptyList(), year = 2025)
        assertEquals(3, s.totalBooks)
        assertEquals(600, s.totalPages)
        assertEquals(listOf("2025-01" to 2, "2025-03" to 1), s.booksByPeriod)
    }

    @Test
    fun stats_audiobooksSumMinutesNotPages() {
        val readings = listOf(reading("a", millis(2024, 5), 0, Formato.AUDIOLIBRO, minutes = 600))
        val s = StatsCalculator.compute(readings, emptyList(), emptyList())
        assertEquals(600, s.totalAudioMinutes)
        assertEquals(0, s.totalPages)
        assertEquals(listOf("2024" to 1), s.booksByPeriod)
    }

    @Test
    fun stats_yearFilterAndYearsList() {
        val readings = listOf(reading("a", millis(2024, 5)), reading("b", millis(2025, 2)))
        assertEquals(listOf(2025, 2024), StatsCalculator.years(readings))
        assertEquals(1, StatsCalculator.compute(readings, emptyList(), emptyList(), 2024).totalBooks)
    }

    @Test
    fun stats_ratingDistributionAndCollections() {
        val lib = listOf(
            UserBook(bookId = "a", status = EstadoLectura.LEIDO, rating = 4.5),
            UserBook(bookId = "b", status = EstadoLectura.LEIDO, rating = 4.5),
            UserBook(bookId = "c", status = EstadoLectura.POR_LEER, rating = 0.0)
        )
        val cols = listOf(BookCollection(name = "Saga", bookIds = listOf("a", "b", "c")))
        val s = StatsCalculator.compute(emptyList(), lib, cols)
        assertEquals(listOf(4.5 to 2), s.ratingDistribution)
        assertEquals(2, s.collections.first().read)
        assertEquals(3, s.collections.first().total)
    }

    private val books = listOf(
        UserBook(id = "1", bookId = "1", title = "Dune", authorNames = listOf("Frank Herbert"), status = EstadoLectura.LEIDO,
            genreIds = listOf("ciencia-ficcion"), format = Formato.FISICO, rating = 5.0, addedAt = 1),
        UserBook(id = "2", bookId = "2", title = "Emma", authorNames = listOf("Jane Austen"), status = EstadoLectura.LEIDO,
            genreIds = listOf("romance"), format = Formato.DIGITAL, rating = 3.0, addedAt = 2),
        UserBook(id = "3", bookId = "3", title = "Anna Karenina", authorNames = listOf("Leo Tolstoy"), status = EstadoLectura.POR_LEER,
            addedAt = 3)
    )

    @Test
    fun filter_byStatusQueryAndSort() {
        val read = LibraryFilter.apply(books, EstadoLectura.LEIDO, "", null, null, null, null, LibrarySort.TITULO)
        assertEquals(listOf("Dune", "Emma"), read.map { it.title })
        val byRating = LibraryFilter.apply(books, EstadoLectura.LEIDO, "", null, null, null, null, LibrarySort.VALORACION)
        assertEquals("Dune", byRating.first().title)
        val search = LibraryFilter.apply(books, null, "austen", null, null, null, null, LibrarySort.TITULO)
        assertEquals(listOf("Emma"), search.map { it.title })
    }

    @Test
    fun filter_byGenreFormatAndCollection() {
        assertEquals(1, LibraryFilter.apply(books, null, "", "romance", null, null, null, LibrarySort.TITULO).size)
        assertEquals(1, LibraryFilter.apply(books, null, "", null, Formato.DIGITAL, null, null, LibrarySort.TITULO).size)
        assertEquals(2, LibraryFilter.apply(books, null, "", null, null, null, setOf("1", "3"), LibrarySort.TITULO).size)
    }

    @Test
    fun spoilerGuard_hidesCommentsBeyondMyProgress() {
        assertTrue(SpoilerGuard.isVisible(commentPage = 50, myProgress = 50))
        assertTrue(SpoilerGuard.isVisible(commentPage = 10, myProgress = 50))
        assertFalse(SpoilerGuard.isVisible(commentPage = 51, myProgress = 50))
        assertTrue(SpoilerGuard.isVisible(commentPage = 300, myProgress = 0, isMine = true))
    }

    @Test
    fun validators_work() {
        assertTrue(Validators.isEmail("marta@correo.es"))
        assertFalse(Validators.isEmail("marta@"))
        assertTrue(Validators.isPassword("123456"))
        assertFalse(Validators.isPassword("123"))
        assertTrue(Validators.isUsername("marta_g"))
        assertFalse(Validators.isUsername("a"))
        assertFalse(Validators.isUsername("con espacio"))
    }

    @Test
    fun formatters_work() {
        assertEquals("gabriel-garcia-marquez", "Gabriel García Márquez".slug())
        assertEquals("2:05", 125.toHoursMinutes())
        assertEquals(125, parseHoursMinutes("2:05"))
        assertEquals(90, parseHoursMinutes("90"))
        assertEquals(833, parseHoursMinutes("13:53"))
        assertEquals(833, parseHoursMinutes("13:53:20"))   // 20 s se redondean hacia abajo
        assertEquals(834, parseHoursMinutes("13:53:33"))   // 33 s se redondean hacia arriba
        assertNull(parseHoursMinutes("1:2:3:4"))
        assertNull(parseHoursMinutes("2:75"))
        assertNull(parseHoursMinutes("abc"))
    }

    @Test
    fun cover_urlValidationForcesHttps() {
        assertEquals("https://covers.example.com/a.jpg", CoverUtils.normalizeUrl(" http://covers.example.com/a.jpg "))
        assertEquals("https://covers.example.com/a.jpg", CoverUtils.normalizeUrl("https://covers.example.com/a.jpg"))
        assertNull(CoverUtils.normalizeUrl("covers.example.com/a.jpg"))   // sin esquema
        assertNull(CoverUtils.normalizeUrl("ftp://covers.example.com/a.jpg"))
        assertNull(CoverUtils.normalizeUrl("https://sin punto"))
        assertNull(CoverUtils.normalizeUrl(""))
    }

    @Test
    fun cover_sampleSizeShrinksBigPhotosButNotSmallOnes() {
        assertEquals(1, CoverUtils.inSampleSize(300, 450))
        assertEquals(1, CoverUtils.inSampleSize(700, 1000))
        assertEquals(4, CoverUtils.inSampleSize(3000, 4000))
        assertTrue(CoverUtils.isDataUri("data:image/jpeg;base64,AAAA"))
        assertFalse(CoverUtils.isDataUri("https://x.y/z.jpg"))
    }

    @Test
    fun isbn_cleaningValidationAndConversion() {
        assertEquals("9788425371745", Isbn.clean("978-84-253-7174-5"))
        assertTrue(Isbn.isValid13("9788425371745"))
        assertFalse(Isbn.isValid13("9788425371744"))          // dígito de control incorrecto
        assertEquals("8425371740", Isbn.to10("9788425371745"))
        assertEquals("9788425371745", Isbn.to13("8425371740"))
        assertTrue(Isbn.isValid10("8425371740"))
        assertNull(Isbn.to10("9791234567896"))                // el prefijo 979 no tiene ISBN-10
        assertEquals(listOf("9788425371745", "8425371740"), Isbn.variants("978 84 253 7174 5"))
        assertEquals(listOf("8425371740", "9788425371745"), Isbn.variants("84-253-7174-0"))
        assertTrue(Isbn.looksLikeIsbn("978-84-253-7174-5"))
        assertFalse(Isbn.looksLikeIsbn("12345"))
    }

    @Test
    fun reading_progressPercent() {
        assertEquals(0.5f, Reading(currentPage = 150, totalPages = 300).progress, 0.001f)
        assertEquals(0f, Reading(currentPage = 10, totalPages = 0).progress, 0.001f)
        assertEquals(0.25f, Reading(format = Formato.AUDIOLIBRO, currentMinutes = 30, totalMinutes = 120).progress, 0.001f)
    }
}
