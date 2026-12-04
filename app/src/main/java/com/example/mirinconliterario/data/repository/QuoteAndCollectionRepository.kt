/**
 * Mi Rincón Literario
 * Fichero: QuoteAndCollectionRepository.kt
 * Funcionalidad: Citas y notas privadas, y colecciones (sagas, trilogías, bilogías) del usuario.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.data.repository

import com.example.mirinconliterario.data.model.BookCollection
import com.example.mirinconliterario.data.model.Quote
import com.example.mirinconliterario.data.model.TipoNota
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class QuoteRepository(private val db: FirebaseFirestore) {
    private fun col(uid: String) = db.collection("users").document(uid).collection("quotes")

    fun observeQuotes(uid: String): Flow<List<Quote>> = col(uid).asFlow<Quote>()

    suspend fun add(uid: String, quote: Quote) {
        col(uid).add(quote.copy(createdAt = System.currentTimeMillis())).await()
    }

    /** Edita el tipo, el texto y la página/ubicación de una cita o nota ya guardada. */
    suspend fun update(uid: String, quoteId: String, type: TipoNota, text: String, location: String) {
        col(uid).document(quoteId).update(mapOf("type" to type, "text" to text, "location" to location)).await()
    }

    suspend fun delete(uid: String, quoteId: String) {
        col(uid).document(quoteId).delete().await()
    }
}

class CollectionRepository(private val db: FirebaseFirestore) {
    private fun col(uid: String) = db.collection("users").document(uid).collection("collections")

    fun observeCollections(uid: String): Flow<List<BookCollection>> = col(uid).asFlow<BookCollection>()

    suspend fun create(uid: String, collection: BookCollection) {
        col(uid).add(collection).await()
    }

    /** Guarda la lista ordenada de libros de la colección. */
    suspend fun setBooks(uid: String, collectionId: String, bookIds: List<String>) {
        col(uid).document(collectionId).update("bookIds", bookIds).await()
    }

    suspend fun rename(uid: String, collectionId: String, name: String) {
        col(uid).document(collectionId).update("name", name.trim()).await()
    }

    suspend fun delete(uid: String, collectionId: String) {
        col(uid).document(collectionId).delete().await()
    }
}
