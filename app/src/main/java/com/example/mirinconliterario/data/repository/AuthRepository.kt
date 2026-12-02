/**
 * Mi Rincón Literario
 * Fichero: AuthRepository.kt
 * Funcionalidad: Registro, inicio de sesión, recuperación de contraseña y cierre de sesión con Firebase Auth.
 *                Al registrarse crea el documento users/{uid}.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.data.repository

import com.example.mirinconliterario.data.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/** Se lanza cuando el nombre de usuario ya lo usa otra persona. */
class UsernameTakenException : Exception("username taken")

/** Operaciones de autenticación (interfaz para poder sustituirla por un falso en los tests). */
interface AuthApi {
    suspend fun login(email: String, password: String)
    suspend fun register(email: String, password: String, username: String, displayName: String)
    suspend fun sendPasswordReset(email: String)
}

class AuthRepository(private val auth: FirebaseAuth, private val db: FirebaseFirestore) : AuthApi {

    val currentUid: String? get() = auth.currentUser?.uid
    val isLoggedIn: Boolean get() = auth.currentUser != null

    override suspend fun login(email: String, password: String) {
        auth.signInWithEmailAndPassword(email.trim(), password).await()
    }

    /**
     * Crea la cuenta y su perfil. El nombre de usuario se comprueba una vez autenticada la
     * persona (las reglas de Firestore exigen sesión para leer); si está cogido se borra la cuenta.
     */
    override suspend fun register(email: String, password: String, username: String, displayName: String) {
        val uname = username.trim().lowercase()
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: error("Sin usuario")
        try {
            val taken = db.collection("users").whereEqualTo("username", uname).limit(1).get().await()
                .documents.any { it.id != user.uid }
            if (taken) throw UsernameTakenException()
            db.collection("users").document(user.uid).set(
                UserProfile(
                    username = uname,
                    displayName = displayName.trim().ifBlank { uname },
                    createdAt = System.currentTimeMillis()
                )
            ).await()
        } catch (e: Exception) {
            // No dejamos cuentas a medias
            runCatching { user.delete().await() }
            throw e
        }
    }

    override suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    fun logout() = auth.signOut()
}
