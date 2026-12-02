/**
 * Mi Rincón Literario
 * Fichero: ReviewRepository.kt
 * Funcionalidad: Opiniones públicas de los libros, "me gusta" y respuestas.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.data.repository

import com.example.mirinconliterario.data.model.AppNotification
import com.example.mirinconliterario.data.model.Review
import com.example.mirinconliterario.data.model.ReviewReply
import com.example.mirinconliterario.data.model.TipoNotificacion
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await

class ReviewRepository(private val db: FirebaseFirestore, private val notifications: NotificationRepository) {

    private fun reviews() = db.collection("reviews")

    fun reviewId(uid: String, bookId: String) = "${uid}_$bookId"

    fun observeBookReviews(bookId: String): Flow<List<Review>> =
        reviews().whereEqualTo("bookId", bookId).asFlow<Review>()

    fun observeUserReviews(uid: String): Flow<List<Review>> =
        reviews().whereEqualTo("uid", uid).asFlow<Review>()

    /** Opiniones recientes de las personas a las que sigo. */
    fun observeFeed(followedUids: List<String>): Flow<List<Review>> =
        if (followedUids.isEmpty()) flowOf(emptyList())
        else reviews().whereIn("uid", followedUids.take(30)).asFlow<Review>()

    /** Publica o actualiza la opinión del usuario (conserva los "me gusta"). */
    suspend fun publish(uid: String, username: String, bookId: String, bookTitle: String,
                        rating: Double, text: String, spoilers: Boolean) {
        val data = mapOf(
            "bookId" to bookId, "uid" to uid, "username" to username, "bookTitle" to bookTitle,
            "rating" to rating, "text" to text.trim(), "hasSpoilers" to spoilers,
            "createdAt" to System.currentTimeMillis()
        )
        val ref = reviews().document(reviewId(uid, bookId))
        ref.set(data, SetOptions.merge()).await()
        // Garantiza los contadores en la primera publicación
        val snap = ref.get().await()
        if (!snap.contains("likes")) ref.update(mapOf("likes" to 0, "likedBy" to emptyList<String>())).await()
    }

    suspend fun delete(uid: String, bookId: String) {
        reviews().document(reviewId(uid, bookId)).delete().await()
    }

    suspend fun toggleLike(review: Review, meUid: String, meName: String) {
        val ref = reviews().document(review.id)
        if (meUid in review.likedBy) {
            ref.update(mapOf("likedBy" to FieldValue.arrayRemove(meUid), "likes" to FieldValue.increment(-1))).await()
        } else {
            ref.update(mapOf("likedBy" to FieldValue.arrayUnion(meUid), "likes" to FieldValue.increment(1))).await()
            notifications.send(
                review.uid, AppNotification(type = TipoNotificacion.ME_GUSTA, fromUid = meUid, fromName = meName,
                    refId = review.bookId, text = review.bookTitle)
            )
        }
    }

    fun observeReplies(reviewId: String): Flow<List<ReviewReply>> =
        reviews().document(reviewId).collection("replies").asFlow<ReviewReply>()

    suspend fun reply(review: Review, meUid: String, meName: String, text: String) {
        reviews().document(review.id).collection("replies").add(
            ReviewReply(uid = meUid, username = meName, text = text.trim(), createdAt = System.currentTimeMillis())
        ).await()
        notifications.send(
            review.uid, AppNotification(type = TipoNotificacion.RESPUESTA, fromUid = meUid, fromName = meName,
                refId = review.bookId, text = review.bookTitle)
        )
    }
}
