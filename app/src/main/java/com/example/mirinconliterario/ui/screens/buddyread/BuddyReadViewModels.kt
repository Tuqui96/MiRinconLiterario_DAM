/**
 * Mi Rincón Literario
 * Fichero: BuddyReadViewModels.kt
 * Funcionalidad: ViewModels de lecturas conjuntas (lista, creación y detalle con progreso y comentarios).
 *                Usa listeners en tiempo real de Firestore.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.buddyread

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.BuddyComment
import com.example.mirinconliterario.data.model.BuddyProgress
import com.example.mirinconliterario.data.model.BuddyRead
import com.example.mirinconliterario.data.model.Group
import com.example.mirinconliterario.data.model.UserBook
import com.example.mirinconliterario.data.repository.BuddyReadRepository
import com.example.mirinconliterario.data.repository.FollowingEntry
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.Session
import com.example.mirinconliterario.util.SpoilerGuard
import com.example.mirinconliterario.util.UiState
import com.example.mirinconliterario.util.toErrorRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BuddyReadsViewModel(repo: BuddyReadRepository = Graph.buddyReadRepository) : ViewModel() {
    val reads: StateFlow<List<BuddyRead>> = repo.observeMine(Session.uid)
        .map { it.sortedByDescending { r -> r.createdAt } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

data class NewBuddyUi(
    val library: List<UserBook> = emptyList(),
    val following: List<FollowingEntry> = emptyList(),
    val group: Group? = null
)

class NewBuddyReadViewModel(
    private val groupId: String?,
    private val repo: BuddyReadRepository = Graph.buddyReadRepository
) : ViewModel() {

    private val groupFlow = if (groupId != null) Graph.groupRepository.observe(groupId) else kotlinx.coroutines.flow.flowOf(null)

    val ui: StateFlow<NewBuddyUi> = combine(
        Graph.libraryRepository.observeLibrary(Session.uid),
        Graph.userRepository.observeFollowing(Session.uid),
        groupFlow
    ) { l, f, g -> NewBuddyUi(l.sortedBy { it.title.lowercase() }, f, g) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NewBuddyUi())

    private val _state = MutableStateFlow<UiState<String>>(UiState.Idle)
    val state: StateFlow<UiState<String>> = _state.asStateFlow()

    fun create(book: UserBook?, invited: Set<String>) {
        if (book == null) { _state.value = UiState.Error(R.string.err_choose_book); return }
        val group = ui.value.group
        // En un grupo se invita a todos los miembros; si no, solo a quien se haya elegido
        val participants = if (group != null) group.memberUids else invited.toList()
        _state.value = UiState.Loading
        viewModelScope.launch {
            _state.value = try {
                val me = Session.profile()
                val id = repo.create(
                    BuddyRead(bookId = book.bookId, bookTitle = book.title, coverUrl = book.coverUrl,
                        totalPages = book.totalPages, groupId = groupId.orEmpty(), participantUids = participants),
                    ownerName = me.username, ownerUid = me.uid
                )
                UiState.Success(id)
            } catch (e: Exception) { UiState.Error(e.toErrorRes()) }
        }
    }
}

data class CommentView(val comment: BuddyComment, val visible: Boolean)

data class BuddyDetailUi(
    /** true hasta la primera respuesta de Firestore; así no se confunde "cargando" con "ya no existe". */
    val loading: Boolean = true,
    val read: BuddyRead? = null,
    val progress: List<BuddyProgress> = emptyList(),
    val comments: List<CommentView> = emptyList(),
    val myPage: Int = 0
)

class BuddyReadDetailViewModel(
    private val id: String,
    private val repo: BuddyReadRepository = Graph.buddyReadRepository
) : ViewModel() {
    private val me = Session.uid

    /**
     * Protección de spoilers: un comentario solo es visible si su página es <= a mi progreso
     * (o si es mío). Se recalcula cada vez que cambia mi progreso o llegan comentarios nuevos.
     */
    val ui: StateFlow<BuddyDetailUi> = combine(
        repo.observe(id), repo.observeProgress(id), repo.observeComments(id)
    ) { read, progress, comments ->
        val myPage = progress.firstOrNull { it.uid == me }?.currentPage ?: 0
        BuddyDetailUi(
            loading = false,
            read = read,
            progress = progress.sortedByDescending { it.currentPage },
            comments = comments.sortedBy { it.createdAt }.map { CommentView(it, SpoilerGuard.isVisible(it.page, myPage, it.uid == me)) },
            myPage = myPage
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BuddyDetailUi())

    private val _error = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val error: StateFlow<UiState<Unit>> = _error.asStateFlow()

    fun setProgress(page: Int) {
        val total = ui.value.read?.totalPages ?: 0
        if (total > 0 && page > total) { _error.value = UiState.Error(R.string.err_progress_over_total); return }
        viewModelScope.launch {
            _error.value = try { repo.setProgress(id, me, Session.profile().username, page); UiState.Idle }
            catch (e: Exception) { UiState.Error(e.toErrorRes()) }
        }
    }

    fun comment(page: Int, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _error.value = try { repo.addComment(id, me, Session.profile().username, page, text); UiState.Idle }
            catch (e: Exception) { UiState.Error(e.toErrorRes()) }
        }
    }

    fun leave() { viewModelScope.launch { runCatching { repo.leave(id, me) } } }
}
