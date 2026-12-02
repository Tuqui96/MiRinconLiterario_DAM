/**
 * Mi Rincón Literario
 * Fichero: UserRepository.kt
 * Funcionalidad: Perfiles de usuario, búsqueda de usuarios y relaciones de seguimiento.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.data.repository

import com.example.mirinconliterario.data.model.AppNotification
import com.example.mirinconliterario.data.model.TipoNotificacion
import com.example.mirinconliterario.data.model.UserProfile
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

/** users/{uid}/following/{otherUid} */
data class FollowingEntry(
    @DocumentId var uid: String = "",
    val username: String = "",
    val displayName: String = "",
    val createdAt: Long = 0L
)

class UserRepository(private val db: FirebaseFirestore) {

    private fun users() = db.collection("users")

    suspend fun getUser(uid: String): UserProfile? =
        users().document(uid).get().await().toObject(UserProfile::class.java)

    fun observeUser(uid: String): Flow<UserProfile?> = users().document(uid).asFlow<UserProfile>()

    /** Busca por prefijo del nombre de usuario (insensible a mayúsculas: se guarda en minúsculas). */
    suspend fun searchUsers(prefix: String): List<UserProfile> {
        val q = prefix.trim().lowercase().removePrefix("@")
        if (q.isEmpty()) return emptyList()
        return users().orderBy("username").startAt(q).endAt(q + "").limit(20).get().await()
            .toObjects(UserProfile::class.java)
    }

    suspend fun updateProfile(uid: String, displayName: String, bio: String) {
        users().document(uid).update(mapOf("displayName" to displayName.trim(), "bio" to bio.trim())).await()
    }

    fun observeFollowing(uid: String): Flow<List<FollowingEntry>> =
        users().document(uid).collection("following").asFlow<FollowingEntry>()

    suspend fun follow(me: UserProfile, other: UserProfile) {
        users().document(me.uid).collection("following").document(other.uid).set(
            FollowingEntry(username = other.username, displayName = other.displayName,
                createdAt = System.currentTimeMillis())
        ).await()
        users().document(other.uid).collection("notifications").add(
            AppNotification(type = TipoNotificacion.NUEVO_SEGUIDOR, fromUid = me.uid,
                fromName = me.username, refId = me.uid, createdAt = System.currentTimeMillis())
        ).await()
    }

    suspend fun unfollow(meUid: String, otherUid: String) {
        users().document(meUid).collection("following").document(otherUid).delete().await()
    }
}
