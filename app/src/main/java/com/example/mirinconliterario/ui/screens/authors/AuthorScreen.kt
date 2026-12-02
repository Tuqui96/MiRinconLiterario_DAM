/**
 * Mi Rincón Literario
 * Fichero: AuthorScreen.kt
 * Funcionalidad: Ficha de autor: nombre, información básica (editable) y sus libros, con navegación a cada libro.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.authors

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.Author
import com.example.mirinconliterario.data.model.Book
import com.example.mirinconliterario.data.repository.BookRepository
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.ui.components.AppTopBar
import com.example.mirinconliterario.ui.components.BookCover
import com.example.mirinconliterario.ui.components.EmptyState
import com.example.mirinconliterario.ui.components.LoadingBox
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AuthorUi(val loading: Boolean = true, val author: Author? = null, val books: List<Book> = emptyList())

class AuthorViewModel(private val authorId: String, private val repo: BookRepository = Graph.bookRepository) : ViewModel() {
    private val _ui = MutableStateFlow(AuthorUi())
    val ui: StateFlow<AuthorUi> = _ui

    init { load() }

    private fun load() {
        viewModelScope.launch {
            val books = runCatching { repo.booksByAuthor(authorId) }.getOrDefault(emptyList())
            val author = runCatching { repo.getAuthor(authorId) }.getOrNull()
                ?: Author(id = authorId, name = books.firstNotNullOfOrNull { b ->
                    b.authorIds.indexOf(authorId).takeIf { it >= 0 }?.let { b.authorNames.getOrNull(it) }
                } ?: authorId)
            _ui.value = AuthorUi(false, author, books)
        }
    }

    fun saveBio(bio: String) {
        viewModelScope.launch {
            runCatching { repo.updateAuthor(authorId, bio) }
            load()
        }
    }
}

@Composable
fun AuthorScreen(authorId: String, onBack: () -> Unit, onOpenBook: (String) -> Unit) {
    val vm: AuthorViewModel = viewModel(key = "author_$authorId", factory = viewModelFactory { initializer { AuthorViewModel(authorId) } })
    val ui by vm.ui.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }
    var bio by remember(ui.author) { mutableStateOf(ui.author?.bio.orEmpty()) }

    Column(Modifier.fillMaxSize()) {
        AppTopBar(ui.author?.name ?: stringResource(R.string.author), onBack)
        if (ui.loading) { LoadingBox(); return@Column }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(ui.author?.name.orEmpty(), style = MaterialTheme.typography.headlineMedium)
                if (editing) {
                    OutlinedTextField(bio, { bio = it }, minLines = 3, modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.author_bio)) })
                    TextButton({ vm.saveBio(bio); editing = false }) { Text(stringResource(R.string.save)) }
                } else {
                    Text(ui.author?.bio?.takeIf { it.isNotBlank() } ?: stringResource(R.string.author_no_bio))
                    TextButton({ editing = true }) { Text(stringResource(R.string.edit_bio)) }
                }
                Text(stringResource(R.string.author_books), style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 12.dp))
            }
            if (ui.books.isEmpty()) item { EmptyState(stringResource(R.string.no_books)) }
            items(ui.books, key = { it.id }) { b ->
                Row(Modifier.fillMaxWidth().clickable { onOpenBook(b.id) }, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BookCover(b.coverUrl, width = 56.dp)
                    Column {
                        Text(b.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                        if (b.publishedYear > 0) Text(b.publishedYear.toString())
                    }
                }
            }
        }
    }
}
