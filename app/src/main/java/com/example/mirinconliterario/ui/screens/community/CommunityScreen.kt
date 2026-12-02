/**
 * Mi Rincón Literario
 * Fichero: CommunityScreen.kt
 * Funcionalidad: Comunidad: búsqueda de usuarios por nombre, personas a las que sigo, opiniones recientes
 *                de quienes sigo (con "me gusta" y respuestas) y accesos a lecturas conjuntas y grupos.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.community

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.Review
import com.example.mirinconliterario.data.model.UserProfile
import com.example.mirinconliterario.data.repository.FollowingEntry
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.Session
import com.example.mirinconliterario.ui.components.AppTopBar
import com.example.mirinconliterario.ui.components.ReviewCard
import com.example.mirinconliterario.ui.components.SectionTitle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class CommunityViewModel : ViewModel() {
    private val users = Graph.userRepository

    val following: StateFlow<List<FollowingEntry>> = users.observeFollowing(Session.uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val feed: StateFlow<List<Review>> = following.flatMapLatest { f ->
        Graph.reviewRepository.observeFeed(f.map { it.uid })
    }.map { list -> list.sortedByDescending { it.createdAt }.take(30) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _results = MutableStateFlow<List<UserProfile>?>(null)
    val results: StateFlow<List<UserProfile>?> = _results

    fun search(q: String) {
        viewModelScope.launch {
            _results.value = runCatching { users.searchUsers(q).filter { it.uid != Session.uid } }.getOrDefault(emptyList())
        }
    }

    fun toggleLike(r: Review) {
        viewModelScope.launch { runCatching { Graph.reviewRepository.toggleLike(r, Session.uid, Session.profile().username) } }
    }

    fun reply(r: Review, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch { runCatching { Graph.reviewRepository.reply(r, Session.uid, Session.profile().username, text) } }
    }

    fun repliesOf(id: String) = Graph.reviewRepository.observeReplies(id)
}

@Composable
fun CommunityScreen(
    onOpenUser: (String) -> Unit, onOpenBook: (String) -> Unit, onOpenBuddyReads: () -> Unit, onOpenGroups: () -> Unit,
    vm: CommunityViewModel = viewModel()
) {
    val following by vm.following.collectAsStateWithLifecycle()
    val feed by vm.feed.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        AppTopBar(stringResource(R.string.nav_community))
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onOpenBuddyReads) { Text(stringResource(R.string.buddy_reads)) }
                    OutlinedButton(onOpenGroups) { Text(stringResource(R.string.groups)) }
                }
            }
            item {
                OutlinedTextField(query, { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.search_users)) },
                    trailingIcon = { IconButton({ vm.search(query) }) { Icon(Icons.Filled.Search, stringResource(R.string.search_title)) } },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.search(query) }))
            }
            results?.let { list ->
                if (list.isEmpty()) item { Text(stringResource(R.string.no_users_found)) }
                items(list, key = { "u" + it.uid }) { u ->
                    Column(Modifier.fillMaxWidth().clickable { onOpenUser(u.uid) }.padding(vertical = 4.dp)) {
                        Text("@${u.username}", style = MaterialTheme.typography.titleMedium)
                        Text(u.displayName, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.following)) }
            if (following.isEmpty()) item { Text(stringResource(R.string.following_empty)) }
            items(following, key = { "f" + it.uid }) { f ->
                Text("@${f.username}", Modifier.fillMaxWidth().clickable { onOpenUser(f.uid) }.padding(vertical = 6.dp),
                    style = MaterialTheme.typography.titleMedium)
            }
            item { SectionTitle(stringResource(R.string.recent_opinions)) }
            if (feed.isEmpty()) item { Text(stringResource(R.string.feed_empty)) }
            items(feed, key = { "r" + it.id }) { r ->
                ReviewCard(r, Session.uid, showBookTitle = true, onLike = { vm.toggleLike(r) }, onReply = { vm.reply(r, it) },
                    repliesProvider = vm::repliesOf, onOpenUser = onOpenUser, onOpenBook = onOpenBook)
            }
        }
    }
}
