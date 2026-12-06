/**
 * Mi Rincón Literario
 * Fichero: SearchScreen.kt
 * Funcionalidad: Pantalla de búsqueda de libros (Google Books), con bottom sheet para elegir estado y formato
 *                y formulario de alta manual.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.Book
import com.example.mirinconliterario.data.model.EstadoLectura
import com.example.mirinconliterario.data.model.Formato
import com.example.mirinconliterario.data.repository.SearchMode
import com.example.mirinconliterario.ui.components.AppTopBar
import com.example.mirinconliterario.ui.components.BookCover
import com.example.mirinconliterario.ui.components.ChipRow
import com.example.mirinconliterario.ui.components.CoverPickerSheet
import com.example.mirinconliterario.ui.components.EmptyState
import com.example.mirinconliterario.ui.components.ErrorText
import com.example.mirinconliterario.ui.components.FormatChips
import com.example.mirinconliterario.ui.components.LoadingBox
import com.example.mirinconliterario.ui.components.StatusChips
import com.example.mirinconliterario.util.Isbn
import com.example.mirinconliterario.util.UiState

@Composable
private fun SearchMode.label() = stringResource(
    when (this) {
        SearchMode.GENERAL -> R.string.search_mode_all
        SearchMode.TITLE -> R.string.search_mode_title
        SearchMode.AUTHOR -> R.string.search_mode_author
        SearchMode.ISBN -> R.string.search_mode_isbn
    }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(onOpenBook: (String) -> Unit, vm: SearchViewModel = viewModel()) {
    val results by vm.results.collectAsStateWithLifecycle()
    val adding by vm.adding.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var mode by remember { mutableStateOf(SearchMode.GENERAL) }
    var selected by remember { mutableStateOf<Book?>(null) }
    var showManual by remember { mutableStateOf(false) }
    var manualIsbn by remember { mutableStateOf("") }  // ISBN con el que se rellena el alta manual

    LaunchedEffect(Unit) {
        vm.opened.collect { selected = null; showManual = false; vm.clearAdding(); onOpenBook(it) }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            AppTopBar(stringResource(R.string.search_title))
            Column(Modifier.padding(horizontal = 16.dp)) {
                OutlinedTextField(
                    query, { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.search_hint)) },
                    trailingIcon = {
                        IconButton({ vm.search(query, mode) }) { Icon(Icons.Filled.Search, stringResource(R.string.search_title)) }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.search(query, mode) })
                )
                ChipRow(SearchMode.entries, mode, { it.label() }, { mode = it }, Modifier.padding(top = 8.dp))
            }
            when (val r = results) {
                UiState.Idle -> EmptyState(stringResource(R.string.search_idle))
                UiState.Loading -> LoadingBox()
                is UiState.Error -> ErrorText(r, Modifier.padding(16.dp))
                is UiState.Success -> if (r.data.isEmpty() && mode == SearchMode.ISBN) {
                    // Un ISBN no encontrado casi siempre es un problema de cobertura de las bases de datos
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(
                            if (Isbn.looksLikeIsbn(query)) R.string.search_empty_isbn else R.string.search_isbn_invalid))
                        if (Isbn.looksLikeIsbn(query)) OutlinedButton({ manualIsbn = Isbn.clean(query); showManual = true }) {
                            Text(stringResource(R.string.add_manual_with_isbn))
                        }
                    }
                } else if (r.data.isEmpty()) EmptyState(stringResource(R.string.search_empty))
                else LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // La clave lleva la posición: dos ediciones pueden tener el mismo título
                    // y, sin googleId (resultados de Open Library), la clave se repetía y la app se cerraba.
                    itemsIndexed(r.data, key = { i, b -> "$i-${b.googleId}${b.openLibraryId}" }) { _, b ->
                        Row(Modifier.fillMaxWidth().clickable { selected = b }, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            BookCover(b.coverUrl)
                            Column(Modifier.weight(1f)) {
                                Text(b.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                                Text(b.authorNames.joinToString(", "), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                if (b.publishedYear > 0) Text(b.publishedYear.toString(), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { manualIsbn = ""; showManual = true },
            icon = { Icon(Icons.Filled.Add, null) }, text = { Text(stringResource(R.string.add_manual)) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        )
    }

    selected?.let { book ->
        AddBookSheet(book, adding, onDismiss = { selected = null; vm.clearAdding() },
            onAdd = { s, f -> vm.addBook(book, s, f) })
    }
    if (showManual) {
        ManualBookDialog(adding, manualIsbn, onDismiss = { showManual = false; vm.clearAdding() },
            onSave = { t, a, p, y, i, s, f, c -> vm.addManual(t, a, p, y, i, s, f, c) })
    }
}

/** Bottom sheet para elegir estado y formato antes de añadir el libro. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddBookSheet(book: Book, adding: UiState<Unit>, onDismiss: () -> Unit, onAdd: (EstadoLectura, Formato) -> Unit) {
    var status by remember { mutableStateOf(EstadoLectura.POR_LEER) }
    var format by remember { mutableStateOf(Formato.FISICO) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BookCover(book.coverUrl)
                Column {
                    Text(book.title, style = MaterialTheme.typography.titleLarge)
                    Text(book.authorNames.joinToString(", "))
                    if (book.pages > 0) Text(stringResource(R.string.pages_count, book.pages))
                }
            }
            Text(stringResource(R.string.status), style = MaterialTheme.typography.labelLarge)
            StatusChips(status, { status = it })
            Text(stringResource(R.string.format), style = MaterialTheme.typography.labelLarge)
            FormatChips(format, { format = it })
            ErrorText(adding)
            Button({ onAdd(status, format) }, enabled = adding !is UiState.Loading, modifier = Modifier.fillMaxWidth()) {
                if (adding is UiState.Loading) CircularProgressIndicator(Modifier.padding(2.dp), strokeWidth = 2.dp)
                else Text(stringResource(R.string.add_to_library))
            }
        }
    }
}

@Composable
private fun ManualBookDialog(
    adding: UiState<Unit>, initialIsbn: String, onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, EstadoLectura, Formato, String) -> Unit
) {
    var cover by remember { mutableStateOf("") }
    var pickingCover by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var authors by remember { mutableStateOf("") }
    var pages by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }
    var isbn by remember { mutableStateOf(initialIsbn) }
    var status by remember { mutableStateOf(EstadoLectura.POR_LEER) }
    var format by remember { mutableStateOf(Formato.FISICO) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_manual)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Portada: galería, enlace o búsqueda (opcional)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    BookCover(cover, Modifier.clickable { pickingCover = true }, width = 64.dp)
                    OutlinedButton({ pickingCover = true }) {
                        Text(stringResource(if (cover.isBlank()) R.string.cover_add else R.string.cover_change))
                    }
                }
                OutlinedTextField(title, { title = it }, label = { Text(stringResource(R.string.book_title)) }, singleLine = true)
                OutlinedTextField(authors, { authors = it }, label = { Text(stringResource(R.string.authors_comma)) }, singleLine = true)
                val audio = format == Formato.AUDIOLIBRO
                // En audiolibros se pide la duración (como en Audible) en lugar de las páginas
                if (audio) {
                    OutlinedTextField(pages, { pages = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.audio_duration)) },
                        placeholder = { Text("13:53:33") },
                        supportingText = { Text(stringResource(R.string.audio_duration_hint)) })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!audio) OutlinedTextField(pages, { pages = it }, label = { Text(stringResource(R.string.pages)) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(year, { year = it }, label = { Text(stringResource(R.string.year)) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(isbn, { isbn = it }, label = { Text(stringResource(R.string.isbn)) }, singleLine = true)
                StatusChips(status, { status = it })
                FormatChips(format, { format = it; pages = "" })  // páginas y duración no se mezclan
                ErrorText(adding)
            }
        },
        confirmButton = { TextButton({ onSave(title, authors, pages, year, isbn, status, format, cover) },
            enabled = adding !is UiState.Loading) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
    if (pickingCover) {
        // La búsqueda de portadas parte del título y el autor ya escritos (o del ISBN)
        CoverPickerSheet(
            initialQuery = isbn.ifBlank { listOf(title, authors).filter { it.isNotBlank() }.joinToString(" ") },
            onDismiss = { pickingCover = false }, onPick = { cover = it }
        )
    }
}
