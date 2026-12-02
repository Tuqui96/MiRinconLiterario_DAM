/**
 * Mi Rincón Literario
 * Fichero: ProfileViewModel.kt
 * Funcionalidad: Datos del perfil propio o público: libros por estado, valoraciones, géneros habituales,
 *                opiniones, seguimiento y edición del perfil.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mirinconliterario.data.model.EstadoLectura
import com.example.mirinconliterario.data.model.Review
import com.example.mirinconliterario.data.model.UserBook
import com.example.mirinconliterario.data.model.UserProfile
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.Session
import com.example.mirinconliterario.data.repository.UserRepository
import com.example.mirinconliterario.util.genreName
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUi(
    val loading: Boolean = true,
    val user: UserProfile? = null,
    val library: List<UserBook> = emptyList(),
    val reviews: List<Review> = emptyList(),
    val following: Boolean = false
) {
    val read get() = library.count { it.status == EstadoLectura.LEIDO }
    val toRead get() = library.count { it.status == EstadoLectura.POR_LEER }
    val reading get() = library.filter { it.status == EstadoLectura.LEYENDO }
    val averageRating: Double
        get() = library.filter { it.rating > 0 }.map { it.rating }.average().takeIf { !it.isNaN() } ?: 0.0
    val topGenres: List<String>
        get() = library.flatMap { it.genreIds }.groupingBy { it }.eachCount().entries
            .sortedByDescending { it.value }.take(4).map { genreName(it.key) }
}

class ProfileViewModel(
    val targetUid: String,
    private val users: UserRepository = Graph.userRepository
) : ViewModel() {
    val isMine = targetUid == Session.uid

    val ui: StateFlow<ProfileUi> = combine(
        users.observeUser(targetUid),
        Graph.libraryRepository.observeLibrary(targetUid),
        Graph.reviewRepository.observeUserReviews(targetUid),
        users.observeFollowing(Session.uid)
    ) { user, lib, reviews, following ->
        ProfileUi(false, user, lib, reviews.sortedByDescending { it.createdAt }, following.any { it.uid == targetUid })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileUi())

    fun toggleFollow() {
        val user = ui.value.user ?: return
        viewModelScope.launch {
            runCatching {
                if (ui.value.following) users.unfollow(Session.uid, targetUid)
                else users.follow(Session.profile(), user)
            }
        }
    }

    fun saveProfile(displayName: String, bio: String) {
        viewModelScope.launch {
            runCatching { users.updateProfile(Session.uid, displayName, bio); Session.clear() }
        }
    }

    fun toggleLike(review: Review) {
        viewModelScope.launch { runCatching { Graph.reviewRepository.toggleLike(review, Session.uid, Session.profile().username) } }
    }

    fun reply(review: Review, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch { runCatching { Graph.reviewRepository.reply(review, Session.uid, Session.profile().username, text) } }
    }

    fun repliesOf(id: String) = Graph.reviewRepository.observeReplies(id)
}
