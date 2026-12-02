/**
 * Mi Rincón Literario
 * Fichero: Graph.kt
 * Funcionalidad: Punto único de acceso a Firebase, la API y los repositorios (sin Hilt, como pide el plan),
 *                más utilidades para convertir consultas de Firestore en Flow en tiempo real.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.data.repository

import android.util.Log
import com.example.mirinconliterario.data.remote.GoogleBooksApi
import com.example.mirinconliterario.data.remote.OpenLibraryApi
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

object Graph {
    val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    val booksApi: GoogleBooksApi by lazy { GoogleBooksApi.create() }
    val openLibraryApi: OpenLibraryApi by lazy { OpenLibraryApi.create() }
    val bookSearchService by lazy { BookSearchService(booksApi, openLibraryApi) }

    val authRepository by lazy { AuthRepository(auth, db) }
    val userRepository by lazy { UserRepository(db) }
    val bookRepository by lazy { BookRepository(db, bookSearchService) }
    val libraryRepository by lazy { LibraryRepository(db) }
    val importRepository by lazy { ImportRepository(db, bookRepository, libraryRepository, collectionRepository) }
    val quoteRepository by lazy { QuoteRepository(db) }
    val collectionRepository by lazy { CollectionRepository(db) }
    val notificationRepository by lazy { NotificationRepository(db) }
    val reviewRepository by lazy { ReviewRepository(db, notificationRepository) }
    val buddyReadRepository by lazy { BuddyReadRepository(db, notificationRepository) }
    val groupRepository by lazy { GroupRepository(db, notificationRepository) }
}

/** Datos de la sesión actual (uid y perfil en caché para no leer el perfil en cada pantalla). */
object Session {
    val uid: String get() = Graph.auth.currentUser?.uid.orEmpty()
    private var cached: com.example.mirinconliterario.data.model.UserProfile? = null

    suspend fun profile(): com.example.mirinconliterario.data.model.UserProfile {
        val c = cached
        if (c != null && c.uid == uid) return c
        val p = Graph.userRepository.getUser(uid)
            ?: com.example.mirinconliterario.data.model.UserProfile(uid = uid, username = "lector")
        cached = p
        return p
    }

    fun clear() { cached = null }
}

/** Escucha una consulta en tiempo real y emite la lista de objetos cada vez que cambia. */
inline fun <reified T : Any> Query.asFlow(): Flow<List<T>> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
        if (error != null) {
            Log.w("Firestore", "Error en listener: ${error.message}")
            trySend(emptyList())
            return@addSnapshotListener
        }
        trySend(snapshot?.toObjects(T::class.java).orEmpty())
    }
    awaitClose { registration.remove() }
}

/** Escucha un documento en tiempo real (null si no existe). */
inline fun <reified T : Any> DocumentReference.asFlow(): Flow<T?> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
        if (error != null) {
            Log.w("Firestore", "Error en listener: ${error.message}")
            trySend(null)
            return@addSnapshotListener
        }
        trySend(snapshot?.toObject(T::class.java))
    }
    awaitClose { registration.remove() }
}
