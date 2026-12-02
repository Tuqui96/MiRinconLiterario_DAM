/**
 * Mi Rincón Literario
 * Fichero: ErrorMapper.kt
 * Funcionalidad: Traduce excepciones de Firebase/red a mensajes en español (recursos de strings).
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.util

import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.repository.UsernameTakenException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import java.io.IOException

fun Throwable.toErrorRes(): Int = when (this) {
    is FirebaseAuthInvalidCredentialsException, is FirebaseAuthInvalidUserException -> R.string.err_invalid_credentials
    is FirebaseAuthUserCollisionException -> R.string.err_email_in_use
    is FirebaseAuthWeakPasswordException -> R.string.err_weak_password
    is UsernameTakenException -> R.string.err_username_taken
    is retrofit2.HttpException ->
        if (code() == 429 || code() == 403) R.string.err_books_quota else R.string.err_generic
    is FirebaseNetworkException, is IOException -> R.string.err_network
    is FirebaseFirestoreException ->
        if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED) R.string.err_permission else R.string.err_generic
    else -> R.string.err_generic
}

/** Validaciones de formularios (sin dependencias de Android para poder probarlas con JUnit). */
object Validators {
    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val USERNAME = Regex("^[a-z0-9_.]{3,20}$")

    fun isEmail(s: String) = EMAIL.matches(s.trim())
    fun isPassword(s: String) = s.length >= 6
    fun isUsername(s: String) = USERNAME.matches(s.trim().lowercase())
}
