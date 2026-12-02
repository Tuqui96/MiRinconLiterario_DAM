/**
 * Mi Rincón Literario
 * Fichero: BuddyReadRepository.kt
 * Funcionalidad: Lecturas conjuntas: creación, progreso de cada participante y comentarios por página.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.data.repository

import com.example.mirinconliterario.data.model.AppNotification
import com.example.mirinconliterario.data.model.BuddyComment
import com.example.mirinconliterario.data.model.BuddyProgress
import com.example.mirinconliterario.data.model.BuddyRead
import com.example.mirinconliterario.data.model.TipoNotificacion
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class BuddyReadRepository(private val db: FirebaseFirestore, private val notifications: NotificationRepository) {

    private fun col() = db.collection("buddyReads")

    fun observeMine(uid: String): Flow<List<BuddyRead>> =
        col().whereArrayContains("participantUids", uid).asFlow<BuddyRead>()

    fun observeByGroup(groupId: String): Flow<List<BuddyRead>> =
        col().whereEqualTo("groupId", groupId).asFlow<BuddyRead>()

    fun observe(id: String): Flow<BuddyRead?> = col().document(id).asFlow<BuddyRead>()

    fun observeProgress(id: String): Flow<List<BuddyProgress>> =
        col().document(id).collection("progress").asFlow<BuddyProgress>()

    fun observeComments(id: String): Flow<List<BuddyComment>> =
        col().document(id).collection("comments").asFlow<BuddyComment>()

    /** Crea la lectura conjunta e invita (notificación) a los demás participantes. */
    suspend fun create(read: BuddyRead, ownerName: String, ownerUid: String): String {
        val participants = (read.participantUids + ownerUid).distinct()
        val ref = col().document()
        ref.set(read.copy(ownerUid = ownerUid, participantUids = participants,
            createdAt = System.currentTimeMillis())).await()
        ref.collection("progress").document(ownerUid)
            .set(BuddyProgress(username = ownerName, currentPage = 0, updatedAt = System.currentTimeMillis())).await()
        notifications.sendToMany(
            participants - ownerUid,
            AppNotification(type = TipoNotificacion.INVITACION_LECTURA, fromUid = ownerUid, fromName = ownerName,
                refId = ref.id, text = read.bookTitle)
        )
        return ref.id
    }

    suspend fun addParticipants(read: BuddyRead, uids: List<String>, ownerName: String) {
        val newOnes = uids - read.participantUids.toSet()
        if (newOnes.isEmpty()) return
        col().document(read.id).update("participantUids", FieldValue.arrayUnion(*newOnes.toTypedArray())).await()
        notifications.sendToMany(
            newOnes,
            AppNotification(type = TipoNotificacion.INVITACION_LECTURA, fromUid = read.ownerUid,
                fromName = ownerName, refId = read.id, text = read.bookTitle)
        )
    }

    suspend fun setProgress(id: String, uid: String, username: String, page: Int) {
        col().document(id).collection("progress").document(uid)
            .set(BuddyProgress(username = username, currentPage = page, updatedAt = System.currentTimeMillis())).await()
    }

    suspend fun addComment(id: String, uid: String, username: String, page: Int, text: String) {
        col().document(id).collection("comments").add(
            BuddyComment(uid = uid, username = username, page = page, text = text.trim(),
                createdAt = System.currentTimeMillis())
        ).await()
    }

    suspend fun leave(id: String, uid: String) {
        col().document(id).update("participantUids", FieldValue.arrayRemove(uid)).await()
    }
}
