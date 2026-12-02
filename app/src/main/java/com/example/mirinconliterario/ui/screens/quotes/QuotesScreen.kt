/**
 * Mi Rincón Literario
 * Fichero: QuotesScreen.kt
 * Funcionalidad: Citas y notas privadas por libro (o todas): texto, página/ubicación y fecha.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.quotes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import com.example.mirinconliterario.data.model.Quote
import com.example.mirinconliterario.data.model.TipoNota
import com.example.mirinconliterario.data.model.UserBook
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.QuoteRepository
import com.example.mirinconliterario.data.repository.Session
import com.example.mirinconliterario.ui.components.AppTopBar
import com.example.mirinconliterario.ui.components.ChipRow
import com.example.mirinconliterario.ui.components.EmptyState
import com.example.mirinconliterario.util.toDateString
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class QuotesViewModel(
    private val bookId: String,
    private val repo: QuoteRepository = Graph.quoteRepository
) : ViewModel() {
    private val uid = Session.uid

    val quotes: StateFlow<List<Quote>> = repo.observeQuotes(uid).combine(
        Graph.libraryRepository.observeLibrary(uid)
    ) { q, _ ->
        q.filter { bookId == "all" || it.bookId == bookId }.sortedByDescending { it.createdAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Libros de la biblioteca (para elegir a cuál pertenece la cita cuando se ve "todas"). */
    val library: StateFlow<List<UserBook>> = Graph.libraryRepository.observeLibrary(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun add(type: TipoNota, text: String, location: String, book: UserBook?) {
        if (text.isBlank()) return
        val target = book ?: library.value.firstOrNull { it.bookId == bookId } ?: return
        viewModelScope.launch {
            repo.add(uid, Quote(bookId = target.bookId, bookTitle = target.title, type = type,
                text = text.trim(), location = location.trim()))
        }
    }

    fun delete(q: Quote) { viewModelScope.launch { repo.delete(uid, q.id) } }
}

@Composable
fun QuotesScreen(bookId: String, onBack: () -> Unit) {
    val vm: QuotesViewModel = viewModel(key = "quotes_$bookId", factory = viewModelFactory { initializer { QuotesViewModel(bookId) } })
    val quotes by vm.quotes.collectAsStateWithLifecycle()
    val library by vm.library.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            AppTopBar(stringResource(R.string.quotes_notes), onBack)
            Text(stringResource(R.string.quotes_private), Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (quotes.isEmpty()) EmptyState(stringResource(R.string.quotes_empty))
            LazyColumn(contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(quotes, key = { it.id }) { q ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(if (q.type == TipoNota.CITA) "“${q.text}”" else q.text,
                                    style = if (q.type == TipoNota.CITA) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge)
                                val meta = listOf(q.bookTitle, q.location.takeIf { it.isNotBlank() }, q.createdAt.toDateString())
                                    .filterNotNull().joinToString(" · ")
                                Text(meta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton({ vm.delete(q) }) { Icon(Icons.Filled.Delete, stringResource(R.string.delete)) }
                        }
                    }
                }
            }
        }
        FloatingActionButton({ adding = true }, Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
            Icon(Icons.Filled.Add, stringResource(R.string.add))
        }
    }

    if (adding) {
        var type by remember { mutableStateOf(TipoNota.CITA) }
        var text by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("") }
        var chosen by remember { mutableStateOf<UserBook?>(null) }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text(stringResource(R.string.new_quote)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChipRow(TipoNota.entries, type, { stringResource(if (it == TipoNota.CITA) R.string.quote else R.string.note) }, { type = it })
                    if (bookId == "all") {
                        Text(stringResource(R.string.book), style = MaterialTheme.typography.labelLarge)
                        ChipRow(library, chosen, { it.title.take(24) }, { chosen = it })
                    }
                    OutlinedTextField(text, { text = it }, minLines = 3, label = { Text(stringResource(R.string.text)) })
                    OutlinedTextField(location, { location = it }, singleLine = true,
                        label = { Text(stringResource(R.string.page_or_location)) })
                }
            },
            confirmButton = {
                TextButton({
                    if (bookId != "all" || chosen != null) { vm.add(type, text, location, chosen); adding = false }
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton({ adding = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}
