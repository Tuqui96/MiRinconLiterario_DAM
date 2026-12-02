/**
 * Mi Rincón Literario
 * Fichero: BookSearchServiceTest.kt
 * Funcionalidad: Tests unitarios del respaldo de búsqueda (Google Books -> Open Library) con APIs falsas,
 *                del mapper de Open Library y del traductor de géneros.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario

import com.example.mirinconliterario.data.remote.GoogleBooksApi
import com.example.mirinconliterario.data.remote.OpenLibraryApi
import com.example.mirinconliterario.data.remote.OpenLibraryDoc
import com.example.mirinconliterario.data.remote.OpenLibraryEdition
import com.example.mirinconliterario.data.remote.OpenLibraryEditions
import com.example.mirinconliterario.data.remote.OpenLibraryResponse
import com.example.mirinconliterario.data.remote.VolumeDto
import com.example.mirinconliterario.data.remote.VolumeInfoDto
import com.example.mirinconliterario.data.remote.VolumesResponse
import com.example.mirinconliterario.data.remote.toBook
import com.example.mirinconliterario.data.repository.BookSearchService
import com.example.mirinconliterario.data.repository.SearchMode
import com.example.mirinconliterario.data.repository.SearchSource
import com.example.mirinconliterario.util.GenreMapper
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class BookSearchServiceTest {

    private class FakeGoogle(private val failWith: Exception? = null) : GoogleBooksApi {
        var calls = 0
        override suspend fun searchVolumes(query: String, maxResults: Int, lang: String?, key: String?): VolumesResponse {
            calls++
            failWith?.let { throw it }
            return VolumesResponse(listOf(VolumeDto("g1", VolumeInfoDto(title = "Los juegos del hambre"))))
        }
    }

    private class FakeOpenLibrary(private val onlyEnglish: Boolean = false) : OpenLibraryApi {
        var calls = 0
        var lastTitle: String? = null
        val languages = mutableListOf<String?>()
        override suspend fun search(q: String?, title: String?, author: String?, isbn: String?, language: String?,
                                    limit: Int, fields: String): OpenLibraryResponse {
            calls++; lastTitle = title; languages += language
            // Con language=spa devuelve la edición en español; sin filtro solo la obra en inglés
            if (language == "spa" && onlyEnglish) return OpenLibraryResponse(emptyList())
            val spanish = if (language == "spa")
                OpenLibraryEditions(listOf(OpenLibraryEdition(title = "Los juegos del hambre", coverId = 999L,
                    isbn = listOf("8427202121", "9788427202122"), publishYears = listOf(2009, 2008), pages = 380)))
            else null
            return OpenLibraryResponse(listOf(OpenLibraryDoc(key = "/works/OL1W", title = "The Hunger Games",
                authorNames = listOf("Suzanne Collins"), coverId = 123L, pages = 397, editions = spanish)))
        }
    }

    private fun http(code: Int) = HttpException(Response.error<Any>(code, "".toResponseBody()))

    @Test
    fun usesGoogle_whenItWorks() = runTest {
        val ol = FakeOpenLibrary()
        val r = BookSearchService(FakeGoogle(), ol).search("hambre", SearchMode.GENERAL)
        assertEquals(SearchSource.GOOGLE_BOOKS, r.source)
        assertEquals("Los juegos del hambre", r.books.first().title)
        assertEquals(0, ol.calls)
    }

    @Test
    fun fallsBackToOpenLibrary_onQuotaError429() = runTest {
        val ol = FakeOpenLibrary()
        val r = BookSearchService(FakeGoogle(http(429)), ol).search("hunger games", SearchMode.TITLE)
        assertEquals(SearchSource.OPEN_LIBRARY, r.source)
        assertEquals(1, ol.calls)
        assertEquals("hunger games", ol.lastTitle)
        val book = r.books.first()
        assertEquals("Suzanne Collins", book.authorNames.first())
        assertEquals("/works/OL1W", book.openLibraryId)
        // Se piden ediciones en español y se usan su título, portada, ISBN-13, año más antiguo y páginas
        assertEquals(listOf<String?>("spa"), ol.languages)
        assertEquals("Los juegos del hambre", book.title)
        assertEquals("https://covers.openlibrary.org/b/id/999-M.jpg", book.coverUrl)
        assertEquals("9788427202122", book.isbn)
        assertEquals(2008, book.publishedYear)
        assertEquals(380, book.pages)
    }

    @Test
    fun openLibrary_retriesWithoutLanguage_whenNoSpanishEditionExists() = runTest {
        val ol = FakeOpenLibrary(onlyEnglish = true)
        val r = BookSearchService(FakeGoogle(http(429)), ol).search("hunger games", SearchMode.GENERAL)
        assertEquals(listOf<String?>("spa", null), ol.languages)
        // Sin edición en español se queda con los datos de la obra
        assertEquals("The Hunger Games", r.books.first().title)
        assertEquals("https://covers.openlibrary.org/b/id/123-M.jpg", r.books.first().coverUrl)
    }

    @Test
    fun fallsBackToOpenLibrary_on403And5xx() = runTest {
        for (code in listOf(403, 503)) {
            val ol = FakeOpenLibrary()
            val r = BookSearchService(FakeGoogle(http(code)), ol).search("x", SearchMode.AUTHOR)
            assertEquals(SearchSource.OPEN_LIBRARY, r.source)
        }
    }

    @Test
    fun doesNotFallBack_onOtherErrors() = runTest {
        val ol = FakeOpenLibrary()
        try {
            BookSearchService(FakeGoogle(http(404)), ol).search("x", SearchMode.GENERAL)
            fail("Debería haber propagado el error")
        } catch (e: HttpException) {
            assertEquals(404, e.code())
        }
        assertEquals(0, ol.calls)
    }

    /** Open Library que solo conoce el libro con su ISBN-10. */
    private class IsbnOnlyOpenLibrary : OpenLibraryApi {
        val isbnsTried = mutableListOf<String?>()
        override suspend fun search(q: String?, title: String?, author: String?, isbn: String?, language: String?,
                                    limit: Int, fields: String): OpenLibraryResponse {
            isbnsTried += isbn
            return if (isbn == "8425371740")
                OpenLibraryResponse(listOf(OpenLibraryDoc(key = "/works/OL9W", title = "Los finales perfectos no existen")))
            else OpenLibraryResponse(emptyList())
        }
    }

    @Test
    fun isbnSearch_triesBothIsbnFormsAndDoesNotFilterByLanguage() = runTest {
        val ol = IsbnOnlyOpenLibrary()
        val r = BookSearchService(FakeGoogle(http(429)), ol).search("978-84-253-7174-5", SearchMode.ISBN)
        assertEquals(listOf<String?>("9788425371745", "8425371740"), ol.isbnsTried)
        assertEquals("Los finales perfectos no existen", r.books.first().title)
    }

    @Test
    fun isbnSearch_returnsEmptyWhenNoSourceKnowsIt() = runTest {
        val ol = IsbnOnlyOpenLibrary()
        val r = BookSearchService(FakeGoogle(http(429)), ol).search("9780000000002", SearchMode.ISBN)
        assertTrue(r.books.isEmpty())
    }

    @Test
    fun emptyQuery_returnsNothingWithoutCallingApis() = runTest {
        val g = FakeGoogle(); val ol = FakeOpenLibrary()
        assertTrue(BookSearchService(g, ol).search("   ", SearchMode.GENERAL).books.isEmpty())
        assertEquals(0, g.calls + ol.calls)
    }

    @Test
    fun openLibraryMapper_prefersIsbn13_andSkipsUntitled() {
        val doc = OpenLibraryDoc(key = "/works/OL2W", title = "Mockingjay", isbn = listOf("0439023513", "9780439023511"),
            firstPublishYear = 2010)
        val book = doc.toBook()!!
        assertEquals("9780439023511", book.isbn)
        assertEquals(2010, book.publishedYear)
        assertEquals("", book.coverUrl)
        assertEquals(null, OpenLibraryDoc(title = " ").toBook())
    }

    @Test
    fun genreMapper_translatesKnownSubjectsAndDropsNoise() {
        val ids = GenreMapper.toGenreIds(listOf("Science fiction", "Young adult fiction", "Survival", "Juvenile Fiction / Fantasy"))
        // Cada texto da como mucho un género (el primero que encaja) y no se repiten
        assertEquals(listOf("ciencia-ficcion", "juvenil", "fantasia"), ids)
        assertEquals(listOf("novela"), GenreMapper.toGenreIds(listOf("Fiction")))
        assertTrue(GenreMapper.toGenreIds(listOf("Survival", "Television")).isEmpty())
    }
}
