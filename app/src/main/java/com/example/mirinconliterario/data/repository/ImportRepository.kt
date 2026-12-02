/**
 * Mi Rincón Literario
 * Fichero: ImportRepository.kt
 * Funcionalidad: Importación de libros desde un CSV: para cada fila localiza el libro en el catálogo (por ISBN o por
 *                título y autor) o lo crea, y lo añade a la biblioteca del usuario omitiendo los que ya tiene.
 *                Las series ("Título (Serie, #n)") se separan del título y, si se desea, se agrupan en colecciones
 *                ordenadas por número. Si un libro ya importado conserva el sufijo de serie, se repara su título.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.data.repository

import com.example.mirinconliterario.data.model.Book
import com.example.mirinconliterario.data.model.BookCollection
import com.example.mirinconliterario.data.model.TipoColeccion
import com.example.mirinconliterario.data.model.UserBook
import com.example.mirinconliterario.util.CsvImport
import com.example.mirinconliterario.util.ImportRow
import com.example.mirinconliterario.util.Isbn
import com.example.mirinconliterario.util.slug
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class ImportSummary(
    val imported: Int = 0,
    val duplicates: Int = 0,
    val failed: Int = 0,
    /** Libros que ya estaban y se han reparado (se les ha quitado el sufijo de serie del título). */
    val updated: Int = 0,
    val collectionsCreated: Int = 0,
    val collectionsUpdated: Int = 0
)

class ImportRepository(
    private val db: FirebaseFirestore,
    private val books: BookRepository,
    private val library: LibraryRepository,
    private val collections: CollectionRepository
) {

    /** Libros de una serie encontrados en el archivo: (número, bookId). */
    private class SeriesAcc(val name: String) { val members = mutableListOf<Pair<Double, String>>() }

    /**
     * Importa las filas una a una (para poder mostrar el progreso). Una fila que falla no detiene el resto.
     * Los libros que ya están en la biblioteca se omiten sin modificarlos, salvo que su título conserve el
     * sufijo de serie de una importación anterior: entonces solo se limpia el título.
     */
    suspend fun import(
        uid: String, rows: List<ImportRow>, createCollections: Boolean, onProgress: (Int) -> Unit
    ): ImportSummary {
        val existing = db.collection("users").document(uid).collection("library").get().await()
            .toObjects(UserBook::class.java)
        // La clave usa el título SIN sufijo de serie, así los ya importados con "(Serie, #n)" se reconocen
        val existingByKey = existing.associateBy {
            CsvImport.dedupeKey(CsvImport.splitSeries(it.title).title, it.authorNames.firstOrNull())
        }
        val knownBookIds = existing.map { it.bookId }.toMutableSet()
        val seenKeys = mutableSetOf<String>()
        val authorCache = mutableMapOf<String, List<Book>>()
        val series = linkedMapOf<String, SeriesAcc>()

        fun addToSeries(row: ImportRow, bookId: String) {
            if (row.series.isBlank()) return
            series.getOrPut(row.series.slug()) { SeriesAcc(row.series) }.members.add(row.seriesNumber to bookId)
        }

        var imported = 0; var duplicates = 0; var failed = 0; var updated = 0
        rows.forEachIndexed { i, row ->
            try {
                val key = CsvImport.dedupeKey(row.title, row.authors.firstOrNull())
                val already = existingByKey[key]
                when {
                    !seenKeys.add(key) -> duplicates++                    // repetido dentro del propio archivo
                    already != null -> {
                        if (CsvImport.splitSeries(already.title).series.isNotBlank()) {
                            library.updateNames(uid, already.bookId, row.title, already.authorNames.ifEmpty { row.authors })
                            updated++
                        } else duplicates++
                        addToSeries(row, already.bookId)
                    }
                    else -> {
                        val book = findOrCreate(row, authorCache)
                        if (book.id in knownBookIds) duplicates++   // mismo libro del catálogo ya en la biblioteca (p. ej. por ISBN)
                        else {
                            library.addImported(uid, book.copy(title = row.title), row)
                            knownBookIds += book.id
                            imported++
                        }
                        addToSeries(row, book.id)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failed++
            }
            onProgress(i + 1)
        }

        var created = 0; var touched = 0
        if (createCollections && series.isNotEmpty()) {
            val current = db.collection("users").document(uid).collection("collections").get().await()
                .toObjects(BookCollection::class.java)
            for ((slug, acc) in series) {
                try {
                    // Ordenados por el número de la serie (los que no lo traen, al final)
                    val ordered = acc.members.sortedBy { if (it.first > 0) it.first else Double.MAX_VALUE }
                        .map { it.second }.distinct()
                    val col = current.firstOrNull { it.name.slug() == slug }
                    if (col == null) {
                        collections.create(uid, BookCollection(name = acc.name, type = TipoColeccion.SAGA, bookIds = ordered))
                        created++
                    } else {
                        val merged = col.bookIds + ordered.filter { it !in col.bookIds }
                        if (merged != col.bookIds) { collections.setBooks(uid, col.id, merged); touched++ }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failed++
                }
            }
        }
        return ImportSummary(imported, duplicates, failed, updated, created, touched)
    }

    /** Busca el libro en el catálogo compartido (ISBN en sus dos formas, luego título + autor) y si no existe lo crea. */
    private suspend fun findOrCreate(row: ImportRow, authorCache: MutableMap<String, List<Book>>): Book {
        for (isbn in Isbn.variants(row.isbn)) {
            db.collection("books").whereEqualTo("isbn", isbn).limit(1).get().await()
                .toObjects(Book::class.java).firstOrNull()?.let { return it }
        }
        val authorSlug = row.authors.firstOrNull()?.slug().orEmpty()
        if (authorSlug.isNotBlank()) {
            val sameAuthor = authorCache.getOrPut(authorSlug) {
                db.collection("books").whereArrayContains("authorIds", authorSlug).get().await().toObjects(Book::class.java)
            }
            // Se compara sin el sufijo de serie: el catálogo puede tener el libro de una importación anterior
            sameAuthor.firstOrNull { CsvImport.splitSeries(it.title).title.slug() == row.title.slug() }?.let { return it }
        }
        val created = books.saveToCatalog(
            Book(
                title = row.title, authorNames = row.authors, authorIds = row.authors.map { it.slug() },
                isbn = row.isbn, pages = row.pages, publishedYear = row.year
            )
        )
        if (authorSlug.isNotBlank()) authorCache[authorSlug] = authorCache[authorSlug].orEmpty() + created
        return created
    }
}
