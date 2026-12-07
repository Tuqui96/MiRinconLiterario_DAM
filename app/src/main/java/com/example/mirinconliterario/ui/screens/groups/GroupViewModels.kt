/**
 * Mi Rincón Literario
 * Fichero: GroupViewModels.kt
 * Funcionalidad: ViewModels de grupos y clubes de lectura: lista, miembros (invitar/expulsar), próximas lecturas,
 *                lecturas conjuntas del grupo y conversación.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.groups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mirinconliterario.data.model.BuddyRead
import com.example.mirinconliterario.data.model.Group
import com.example.mirinconliterario.data.model.GroupMessage
import com.example.mirinconliterario.data.model.GroupUpcoming
import com.example.mirinconliterario.data.model.UserBook
import com.example.mirinconliterario.data.model.UserProfile
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.GroupRepository
import com.example.mirinconliterario.data.repository.Session
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GroupsViewModel(private val repo: GroupRepository = Graph.groupRepository) : ViewModel() {
    val groups: StateFlow<List<Group>> = repo.observeMine(Session.uid)
        .map { it.sortedBy { g -> g.name.lowercase() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun create(name: String, description: String, isPrivate: Boolean) {
        if (name.isBlank()) return
        viewModelScope.launch { runCatching { repo.create(Session.uid, name, description, isPrivate) } }
    }
}

data class GroupDetailUi(
    /** true hasta la primera respuesta de Firestore; así no se confunde "cargando" con "el grupo no existe". */
    val loading: Boolean = true,
    val group: Group? = null,
    val members: List<UserProfile> = emptyList(),
    val upcoming: List<GroupUpcoming> = emptyList(),
    val messages: List<GroupMessage> = emptyList(),
    val buddyReads: List<BuddyRead> = emptyList(),
    val library: List<UserBook> = emptyList()
) {
    val isOwner get() = group?.ownerUid == Session.uid
}

@OptIn(ExperimentalCoroutinesApi::class)
class GroupDetailViewModel(private val id: String, private val repo: GroupRepository = Graph.groupRepository) : ViewModel() {

    private val membersFlow = repo.observe(id).mapLatest { g ->
        g?.memberUids.orEmpty().mapNotNull { runCatching { Graph.userRepository.getUser(it) }.getOrNull() }
    }

    val ui: StateFlow<GroupDetailUi> = combine(
        repo.observe(id), membersFlow, repo.observeUpcoming(id), repo.observeMessages(id),
        Graph.buddyReadRepository.observeByGroup(id)
    ) { g, members, up, msgs, br ->
        GroupDetailUi(loading = false, group = g, members = members, upcoming = up.sortedBy { it.date },
            messages = msgs.sortedBy { it.createdAt }, buddyReads = br)
    }.combine(Graph.libraryRepository.observeLibrary(Session.uid)) { ui, lib -> ui.copy(library = lib) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GroupDetailUi())

    private val _searchResults = MutableStateFlow<List<UserProfile>>(emptyList())
    val searchResults: StateFlow<List<UserProfile>> = _searchResults.asStateFlow()

    fun searchUsers(q: String) {
        viewModelScope.launch {
            val members = ui.value.group?.memberUids.orEmpty().toSet()
            _searchResults.value = runCatching { Graph.userRepository.searchUsers(q).filter { it.uid !in members } }.getOrDefault(emptyList())
        }
    }

    fun invite(user: UserProfile) {
        val g = ui.value.group ?: return
        viewModelScope.launch {
            runCatching { repo.invite(g, user.uid, Session.profile().username) }
            _searchResults.value = _searchResults.value.filter { it.uid != user.uid }
        }
    }

    fun expel(uid: String) { viewModelScope.launch { runCatching { repo.removeMember(id, uid) } } }

    fun leave() { viewModelScope.launch { runCatching { repo.removeMember(id, Session.uid) } } }

    fun deleteGroup() { viewModelScope.launch { runCatching { repo.delete(id) } } }

    fun addUpcoming(book: UserBook, date: Long) {
        val g = ui.value.group ?: return
        viewModelScope.launch {
            runCatching {
                repo.addUpcoming(g, GroupUpcoming(bookId = book.bookId, bookTitle = book.title, coverUrl = book.coverUrl, date = date),
                    Session.uid, Session.profile().username)
            }
        }
    }

    fun removeUpcoming(item: GroupUpcoming) { viewModelScope.launch { runCatching { repo.removeUpcoming(id, item.id) } } }

    fun send(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch { runCatching { repo.sendMessage(id, Session.uid, Session.profile().username, text) } }
    }
}
