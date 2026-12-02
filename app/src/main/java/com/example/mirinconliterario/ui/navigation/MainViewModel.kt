/**
 * Mi Rincón Literario
 * Fichero: MainViewModel.kt
 * Funcionalidad: Escucha en tiempo real las notificaciones del usuario: contador de no leídas para el icono
 *                y aviso de las nuevas para mostrar una notificación del sistema mientras la app está abierta.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mirinconliterario.data.model.AppNotification
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.NotificationRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(private val repo: NotificationRepository = Graph.notificationRepository) : ViewModel() {

    private val _unread = MutableStateFlow(0)
    val unread: StateFlow<Int> = _unread.asStateFlow()

    private val _incoming = MutableSharedFlow<AppNotification>(extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST)
    /** Notificaciones nuevas llegadas mientras la app está abierta. */
    val incoming: SharedFlow<AppNotification> = _incoming.asSharedFlow()

    private var job: Job? = null
    private val seen = mutableSetOf<String>()
    private var initialised = false

    /** Empieza a escuchar las notificaciones de la persona con sesión iniciada. */
    fun start(uid: String) {
        if (uid.isBlank()) return
        job?.cancel()
        seen.clear(); initialised = false
        job = viewModelScope.launch {
            repo.observe(uid).collect { list ->
                _unread.value = list.count { !it.read }
                if (!initialised) {
                    // La primera carga son notificaciones anteriores: no se avisan
                    seen.addAll(list.map { it.id }); initialised = true
                } else {
                    list.filter { it.id !in seen && !it.read }.forEach { _incoming.tryEmit(it) }
                    seen.addAll(list.map { it.id })
                }
            }
        }
    }

    fun stop() { job?.cancel(); _unread.value = 0 }
}
