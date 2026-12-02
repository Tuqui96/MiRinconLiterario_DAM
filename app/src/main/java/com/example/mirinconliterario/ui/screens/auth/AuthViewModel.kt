/**
 * Mi Rincón Literario
 * Fichero: AuthViewModel.kt
 * Funcionalidad: Lógica de login, registro y recuperación de contraseña con validación y estado UiState.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.repository.AuthApi
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.Session
import com.example.mirinconliterario.util.UiState
import com.example.mirinconliterario.util.Validators
import com.example.mirinconliterario.util.toErrorRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(private val repo: AuthApi = Graph.authRepository) : ViewModel() {

    private val _state = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val state: StateFlow<UiState<Unit>> = _state.asStateFlow()

    fun reset() { _state.value = UiState.Idle }

    private fun run(block: suspend () -> Unit) {
        _state.value = UiState.Loading
        viewModelScope.launch {
            _state.value = try {
                block(); UiState.Success(Unit)
            } catch (e: Exception) {
                UiState.Error(e.toErrorRes())
            }
        }
    }

    fun login(email: String, password: String) {
        when {
            !Validators.isEmail(email) -> _state.value = UiState.Error(R.string.err_email_invalid)
            password.isBlank() -> _state.value = UiState.Error(R.string.err_password_empty)
            else -> run { Session.clear(); repo.login(email, password) }
        }
    }

    fun register(email: String, password: String, repeat: String, username: String, displayName: String) {
        when {
            !Validators.isUsername(username) -> _state.value = UiState.Error(R.string.err_username_invalid)
            !Validators.isEmail(email) -> _state.value = UiState.Error(R.string.err_email_invalid)
            !Validators.isPassword(password) -> _state.value = UiState.Error(R.string.err_weak_password)
            password != repeat -> _state.value = UiState.Error(R.string.err_passwords_differ)
            else -> run { Session.clear(); repo.register(email, password, username, displayName) }
        }
    }

    fun sendReset(email: String) {
        if (!Validators.isEmail(email)) {
            _state.value = UiState.Error(R.string.err_email_invalid)
        } else run { repo.sendPasswordReset(email) }
    }
}
