/**
 * Mi Rincón Literario
 * Fichero: GroupRepository.kt
 * Funcionalidad: Grupos y clubes de lectura: miembros, próximas lecturas y conversación.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.data.repository

import com.example.mirinconliterario.data.model.AppNotification
import com.example.mirinconliterario.data.model.Group
import com.example.mirinconliterario.data.model.GroupMessage
import com.example.mirinconliterario.data.model.GroupUpcoming
import com.example.mirinconliterario.data.model.TipoNotificacion
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class GroupRepository(private val db: FirebaseFirestore, private val notifications: NotificationRepository) {

    private fun col() = db.collection("groups")

    fun observeMine(uid: String): Flow<List<Group>> =
        col().whereArrayContains("memberUids", uid).asFlow<Group>()

    fun observe(id: String): Flow<Group?> = col().document(id).asFlow<Group>()

    suspend fun create(uid: String, name: String, description: String, isPrivate: Boolean): String {
        val ref = col().document()
        ref.set(Group(name = name.trim(), description = description.trim(), ownerUid = uid,
            memberUids = listOf(uid), isPrivate = isPrivate, createdAt = System.currentTimeMillis())).await()
        return ref.id
    }

    /** Añade un miembro (invitación) y le avisa con una notificación. */
    suspend fun invite(group: Group, newUid: String, fromName: String) {
        if (newUid in group.memberUids) return
        col().document(group.id).update("memberUids", FieldValue.arrayUnion(newUid)).await()
        notifications.send(
            newUid, AppNotification(type = TipoNotificacion.INVITACION_GRUPO, fromUid = group.ownerUid,
                fromName = fromName, refId = group.id, text = group.name)
        )
    }

    /** Expulsa a un miembro (solo la administradora) o permite abandonar el grupo. */
    suspend fun removeMember(groupId: String, uid: String) {
        col().document(groupId).update("memberUids", FieldValue.arrayRemove(uid)).await()
    }

    suspend fun delete(groupId: String) {
        val g = col().document(groupId)
        listOf("upcoming", "messages").forEach { sub ->
            g.collection(sub).get().await().documents.forEach { it.reference.delete().await() }
        }
        g.delete().await()
    }

    fun observeUpcoming(groupId: String): Flow<List<GroupUpcoming>> =
        col().document(groupId).collection("upcoming").asFlow<GroupUpcoming>()

    suspend fun addUpcoming(group: Group, item: GroupUpcoming, fromUid: String, fromName: String) {
        col().document(group.id).collection("upcoming").add(item).await()
        notifications.sendToMany(
            group.memberUids - fromUid,
            AppNotification(type = TipoNotificacion.ACTIVIDAD_GRUPO, fromUid = fromUid, fromName = fromName,
                refId = group.id, text = "${group.name}: ${item.bookTitle}")
        )
    }

    suspend fun removeUpcoming(groupId: String, id: String) {
        col().document(groupId).collection("upcoming").document(id).delete().await()
    }

    fun observeMessages(groupId: String): Flow<List<GroupMessage>> =
        col().document(groupId).collection("messages").asFlow<GroupMessage>()

    suspend fun sendMessage(groupId: String, uid: String, username: String, text: String) {
        col().document(groupId).collection("messages").add(
            GroupMessage(uid = uid, username = username, text = text.trim(), createdAt = System.currentTimeMillis())
        ).await()
    }
}
