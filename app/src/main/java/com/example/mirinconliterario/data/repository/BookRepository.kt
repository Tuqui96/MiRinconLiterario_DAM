/**
 * Mi Rincón Literario
 * Fichero: BookRepository.kt
 * Funcionalidad: Catálogo compartido de libros (Firestore) combinado con la Google Books API.
 *                También gestiona autores y géneros (datos maestros).
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.data.repository

import com.example.mirinconliterario.data.model.Author
import com.example.mirinconliterario.data.model.Book
import com.example.mirinconliterario.data.model.Genre
import com.example.mirinconliterario.util.DEFAULT_GENRES
import com.example.mirinconliterario.util.slug
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class BookRepository(private val db: FirebaseFirestore, private val searchService: BookSearchService) {

    /**
     * Busca libros (Google Books con respaldo en Open Library).
     * Los resultados aún no están en el catálogo (id vacío).
     */
    suspend fun search(query: String, mode: SearchMode): List<Book> = searchService.search(query, mode).books

    /**
     * Guarda el libro en el catálogo si no existía y lo devuelve con su id.
     * Si viene de una API se evita duplicar buscando por googleId u openLibraryId.
     */
    suspend fun saveToCatalog(book: Book): Book {
        if (book.id.isNotBlank()) return book
        val (field, value) = when {
            book.googleId.isNotBlank() -> "googleId" to book.googleId
            book.openLibraryId.isNotBlank() -> "openLibraryId" to book.openLibraryId
            else -> null to null
        }
        if (field != null && value != null) {
            val existing = db.collection("books").whereEqualTo(field, value).limit(1)
                .get().await().toObjects(Book::class.java).firstOrNull()
            if (existing != null) return if (field == "openLibraryId") refreshFromEdition(existing, book) else existing
        }
        // Mismo libro desde otra fuente o añadido a mano: se reconoce por ISBN o por título + primer autor
        findDuplicate(book)?.let { return it }
        val ref = db.collection("books").document()
        ref.set(book).await()
        book.authorIds.zip(book.authorNames).forEach { (id, name) ->
            db.collection("authors").document(id).set(mapOf("name" to name), SetOptions.merge()).await()
        }
        return book.copy(id = ref.id)
    }

    /** Busca en el catálogo un libro que sea el mismo: igual ISBN o igual título (sin tildes) y primer autor. */
    private suspend fun findDuplicate(book: Book): Book? {
        if (book.isbn.isNotBlank()) {
            val byIsbn = db.collection("books").whereEqualTo("isbn", book.isbn).limit(1)
                .get().await().toObjects(Book::class.java).firstOrNull()
            if (byIsbn != null) return byIsbn
        }
        val authorId = book.authorIds.firstOrNull() ?: return null
        val key = book.title.slug()
        return db.collection("books").whereArrayContains("authorIds", authorId).get().await()
            .toObjects(Book::class.java).firstOrNull { it.title.slug() == key }
    }

    /**
     * Una misma obra de Open Library puede haberse guardado antes con otra edición (p. ej. el título en inglés).
     * Como la app es para hispanohablantes, se actualiza la ficha del catálogo con los datos de la edición nueva
     * (título, portada, ISBN, páginas y año) sin pisar los géneros que ya tuviera.
     */
    private suspend fun refreshFromEdition(existing: Book, incoming: Book): Book {
        val updated = existing.copy(
            title = incoming.title.ifBlank { existing.title },
            coverUrl = incoming.coverUrl.ifBlank { existing.coverUrl },
            isbn = incoming.isbn.ifBlank { existing.isbn },
            pages = if (incoming.pages > 0) incoming.pages else existing.pages,
            publishedYear = if (incoming.publishedYear > 0) incoming.publishedYear else existing.publishedYear
        )
        if (updated == existing) return existing
        db.collection("books").document(existing.id).update(
            mapOf("title" to updated.title, "coverUrl" to updated.coverUrl, "isbn" to updated.isbn,
                "pages" to updated.pages, "publishedYear" to updated.publishedYear)
        ).await()
        return updated
    }

    suspend fun getBook(id: String): Book? =
        db.collection("books").document(id).get().await().toObject(Book::class.java)

    fun observeBook(id: String): Flow<Book?> = db.collection("books").document(id).asFlow<Book>()

    suspend fun getAuthor(id: String): Author? =
        db.collection("authors").document(id).get().await().toObject(Author::class.java)

    suspend fun updateAuthor(id: String, bio: String) {
        db.collection("authors").document(id).set(mapOf("bio" to bio.trim()), SetOptions.merge()).await()
    }

    suspend fun booksByAuthor(authorId: String): List<Book> =
        db.collection("books").whereArrayContains("authorIds", authorId).get().await()
            .toObjects(Book::class.java)

    /** Géneros maestros; si la colección está vacía se siembra con la lista por defecto. */
    suspend fun getGenres(): List<Genre> {
        val snap = db.collection("genres").get().await()
        if (snap.isEmpty) {
            DEFAULT_GENRES.forEach { name ->
                runCatching { db.collection("genres").document(name.slug()).set(mapOf("name" to name)).await() }
            }
            return DEFAULT_GENRES.map { Genre(it.slug(), it) }
        }
        return snap.toObjects(Genre::class.java).sortedBy { it.name }
    }

    suspend fun updateBookGenres(bookId: String, genreIds: List<String>) {
        db.collection("books").document(bookId).update("genreIds", genreIds).await()
    }
}
