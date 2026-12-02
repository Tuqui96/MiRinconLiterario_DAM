/**
 * Mi Rincón Literario
 * Fichero: NotificationRepository.kt
 * Funcionalidad: Notificaciones por usuario (users/{uid}/notifications) con escucha en tiempo real.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.data.repository

import com.example.mirinconliterario.data.model.AppNotification
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class NotificationRepository(private val db: FirebaseFirestore) {
    private fun col(uid: String) = db.collection("users").document(uid).collection("notifications")

    fun observe(uid: String): Flow<List<AppNotification>> = col(uid).asFlow<AppNotification>()

    /** Envía una notificación a otro usuario (no se notifica a uno mismo). */
    suspend fun send(toUid: String, notification: AppNotification) {
        if (toUid.isBlank() || toUid == notification.fromUid) return
        col(toUid).add(notification.copy(createdAt = System.currentTimeMillis(), read = false)).await()
    }

    suspend fun sendToMany(toUids: Collection<String>, notification: AppNotification) {
        toUids.distinct().forEach { send(it, notification) }
    }

    suspend fun markRead(uid: String, id: String) {
        col(uid).document(id).update("read", true).await()
    }

    suspend fun markAllRead(uid: String, ids: List<String>) {
        ids.forEach { col(uid).document(it).update("read", true).await() }
    }

    suspend fun delete(uid: String, id: String) {
        col(uid).document(id).delete().await()
    }
}
