/**
 * Mi Rincón Literario
 * Fichero: BookSearchService.kt
 * Funcionalidad: Búsqueda de libros con respaldo: se consulta primero Google Books y, si alcanza su límite de
 *                consultas (HTTP 429/403) o no está disponible, se usa Open Library de forma transparente.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.data.repository

import com.example.mirinconliterario.data.model.Book
import com.example.mirinconliterario.data.remote.GoogleBooksApi
import com.example.mirinconliterario.data.remote.OpenLibraryApi
import com.example.mirinconliterario.data.remote.openLibraryCoverByIsbn
import com.example.mirinconliterario.data.remote.openLibraryCoverUrl
import com.example.mirinconliterario.data.remote.toBook
import com.example.mirinconliterario.util.Isbn
import retrofit2.HttpException

enum class SearchMode { GENERAL, TITLE, AUTHOR, ISBN }

/** Fuente de la que han salido los resultados (por si se quiere indicar en la interfaz). */
enum class SearchSource { GOOGLE_BOOKS, OPEN_LIBRARY }

data class SearchResult(val books: List<Book>, val source: SearchSource)

class BookSearchService(
    private val google: GoogleBooksApi,
    private val openLibrary: OpenLibraryApi
) {

    suspend fun search(query: String, mode: SearchMode): SearchResult {
        val q = query.trim()
        if (q.isEmpty()) return SearchResult(emptyList(), SearchSource.GOOGLE_BOOKS)
        return try {
            SearchResult(searchGoogle(q, mode), SearchSource.GOOGLE_BOOKS)
        } catch (e: Exception) {
            // Solo se usa el respaldo si el fallo es de cuota/disponibilidad de Google, no por cualquier error
            if (!shouldFallback(e)) throw e
            SearchResult(searchOpenLibrary(q, mode), SearchSource.OPEN_LIBRARY)
        }
    }

    private suspend fun searchGoogle(q: String, mode: SearchMode): List<Book> {
        val apiQuery = when (mode) {
            SearchMode.GENERAL -> q
            SearchMode.TITLE -> "intitle:$q"
            SearchMode.AUTHOR -> "inauthor:$q"
            SearchMode.ISBN -> "isbn:${Isbn.clean(q)}"
        }
        return google.searchVolumes(apiQuery).items.orEmpty().mapNotNull { it.toBook() }
    }

    /**
     * La app es para hispanohablantes: primero se buscan obras con edición en español (con sus títulos y portadas
     * en español). Si no hay ninguna, se repite la búsqueda sin filtro de idioma.
     */
    private suspend fun searchOpenLibrary(q: String, mode: SearchMode): List<Book> {
        // Un ISBN identifica una edición concreta: no se filtra por idioma y se prueban sus dos formas (10 y 13)
        if (mode == SearchMode.ISBN) {
            for (isbn in Isbn.variants(q)) {
                val found = openLibrary.search(isbn = isbn).docs.orEmpty().mapNotNull { it.toBook() }
                if (found.isNotEmpty()) return found
            }
            return emptyList()
        }
        suspend fun run(language: String?) = when (mode) {
            SearchMode.GENERAL -> openLibrary.search(q = q, language = language)
            SearchMode.TITLE -> openLibrary.search(title = q, language = language)
            SearchMode.AUTHOR -> openLibrary.search(author = q, language = language)
            SearchMode.ISBN -> error("tratado arriba")
        }.docs.orEmpty().mapNotNull { it.toBook() }

        return run("spa").ifEmpty { run(null) }
    }

    /**
     * Busca portadas candidatas en Open Library para que la persona elija una (no necesita clave).
     * Si el texto parece un ISBN, la portada de ese ISBN va la primera.
     */
    suspend fun searchCovers(query: String): List<String> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val digits = q.replace("-", "").replace(" ", "")
        val byIsbn = if (digits.length in listOf(10, 13) && digits.all { it.isDigit() })
            listOf(openLibraryCoverByIsbn(digits)) else emptyList()
        val docs = openLibrary.search(q = q, language = "spa", limit = 20).docs.orEmpty()
            .ifEmpty { openLibrary.search(q = q, limit = 20).docs.orEmpty() }
        val byWork = docs.flatMap { listOfNotNull(it.editions?.docs?.firstOrNull()?.coverId, it.coverId) }
            .distinct().map { openLibraryCoverUrl(it) }
        return (byIsbn + byWork).distinct()
    }

    companion object {
        /** 429 (límite de consultas), 403 (cuota/clave) y 5xx (servicio caído) justifican usar el respaldo. */
        fun shouldFallback(e: Exception): Boolean =
            e is HttpException && (e.code() == 429 || e.code() == 403 || e.code() in 500..599)
    }
}
