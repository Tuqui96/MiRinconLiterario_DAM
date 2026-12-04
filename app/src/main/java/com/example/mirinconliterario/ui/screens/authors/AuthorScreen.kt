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
import com.example.mirinconliterario.data.repository.BookRepository
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.LibraryRepository
import com.example.mirinconliterario.data.repository.Session
import com.example.mirinconliterario.ui.components.AppTopBar
import com.example.mirinconliterario.ui.components.BookCover
import com.example.mirinconliterario.ui.components.EmptyState
import com.example.mirinconliterario.ui.components.LoadingBox
import com.example.mirinconliterario.util.slug
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Libro mostrado en la ficha del autor (con los datos de la biblioteca si la persona lo tiene). */
data class AuthorBook(
    val bookId: String, val title: String, val coverUrl: String, val year: Int,
    val inLibrary: Boolean = false, val hadSuffix: Boolean = false
)

private val suffixRegex = Regex("\\s*\\([^()]*\\)\\s*$")

/** Quita un sufijo final entre paréntesis, como la serie: "Aprendiz del villano (Saga, #1)" -> "Aprendiz del villano". */
private fun baseTitle(title: String): String = title.replace(suffixRegex, "").trim().ifBlank { title.trim() }

private fun hasSuffix(title: String): Boolean = suffixRegex.containsMatchIn(title) && baseTitle(title) != title.trim()

data class AuthorUi(val loading: Boolean = true, val author: Author? = null, val books: List<AuthorBook> = emptyList())

class AuthorViewModel(
    private val authorId: String,
    private val repo: BookRepository = Graph.bookRepository,
    private val libraryRepo: LibraryRepository = Graph.libraryRepository
) : ViewModel() {
    private val _ui = MutableStateFlow(AuthorUi())
    val ui: StateFlow<AuthorUi> = _ui

    init { load() }

    /**
     * Los libros del autor salen de dos sitios:
     *  1. Tu biblioteca: manda el título, la portada y los autores que tú has dejado (pueden estar editados).
     *  2. El catálogo compartido: solo los libros que no tienes en tu biblioteca.
     * Un libro de tu biblioteca cuyo autor has cambiado deja de salir en el autor antiguo y pasa al nuevo.
     */
    private fun load() {
        viewModelScope.launch {
            val library = runCatching { libraryRepo.observeLibrary(Session.uid).first() }.getOrDefault(emptyList())
            val catalog = runCatching { repo.booksByAuthor(authorId) }.getOrDefault(emptyList())
            val libraryIds = library.map { it.bookId }.toSet()

            val mine = library.filter { ub -> ub.authorNames.any { it.slug() == authorId } }
            val others = catalog.filter { it.id !in libraryIds }

            // Se compara y se muestra el título sin el sufijo entre paréntesis ("Título (Saga, #1)" -> "Título")
            val books = (mine.map { AuthorBook(it.bookId, baseTitle(it.title), it.coverUrl, 0, true, hasSuffix(it.title)) } +
                others.map { AuthorBook(it.id, baseTitle(it.title), it.coverUrl, it.publishedYear, false, hasSuffix(it.title)) })
                .groupBy { it.title.slug() }                       // misma obra repetida: una sola
                .map { (_, same) ->
                    // Se prefiere la ficha de mi biblioteca, luego la que no traía sufijo y luego la que tenga portada
                    same.sortedWith(compareBy({ !it.inLibrary }, { it.hadSuffix }, { it.coverUrl.isBlank() })).first()
                }
                .sortedBy { it.title }

            val libraryName = mine.firstNotNullOfOrNull { ub -> ub.authorNames.firstOrNull { it.slug() == authorId } }
            val author = runCatching { repo.getAuthor(authorId) }.getOrNull()
                ?: Author(id = authorId, name = libraryName ?: catalog.firstNotNullOfOrNull { b ->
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
            items(ui.books, key = { it.bookId }) { b ->
                Row(Modifier.fillMaxWidth().clickable { onOpenBook(b.bookId) }, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BookCover(b.coverUrl, width = 56.dp)
                    Column {
                        Text(b.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                        if (b.year > 0) Text(b.year.toString())
                    }
                }
            }
        }
    }
}
