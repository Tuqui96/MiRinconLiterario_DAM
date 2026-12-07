/**
 * Mi Rincón Literario
 * Fichero: CollectionsScreen.kt
 * Funcionalidad: Lista de colecciones y detalle de una colección con libros ordenables y progreso
 *                (por ejemplo "3 de 5 leídos").
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.collections

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.TipoColeccion
import com.example.mirinconliterario.ui.components.AppTopBar
import com.example.mirinconliterario.ui.components.BookCover
import com.example.mirinconliterario.ui.components.ChipRow
import com.example.mirinconliterario.ui.components.EmptyState
import com.example.mirinconliterario.ui.components.ProgressBar
import com.example.mirinconliterario.ui.components.label
import com.example.mirinconliterario.util.slug

@Composable
fun CollectionsScreen(onBack: () -> Unit, onOpenCollection: (String) -> Unit, vm: CollectionsViewModel = viewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            AppTopBar(stringResource(R.string.collections), onBack)
            if (ui.collections.isEmpty()) EmptyState(stringResource(R.string.no_collections))
            LazyColumn(contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ui.collections, key = { it.id }) { c ->
                    Card(Modifier.fillMaxWidth().clickable { onOpenCollection(c.id) }) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(c.name, style = MaterialTheme.typography.titleMedium)
                            Text("${c.type.label()} · " + stringResource(R.string.collection_progress, ui.readCount(c), ui.totalOf(c)))
                            ProgressBar(if (ui.totalOf(c) == 0) 0f else ui.readCount(c).toFloat() / ui.totalOf(c))
                        }
                    }
                }
            }
        }
        FloatingActionButton({ creating = true }, Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
            Icon(Icons.Filled.Add, stringResource(R.string.new_collection))
        }
    }
    if (creating) {
        var name by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(TipoColeccion.SAGA) }
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text(stringResource(R.string.new_collection)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, singleLine = true, label = { Text(stringResource(R.string.name)) })
                    ChipRow(TipoColeccion.entries, type, { it.label() }, { type = it })
                }
            },
            confirmButton = { TextButton({ vm.create(name, type); creating = false }) { Text(stringResource(R.string.save)) } },
            dismissButton = { TextButton({ creating = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@Composable
fun CollectionDetailScreen(id: String, onBack: () -> Unit, onOpenBook: (String) -> Unit, vm: CollectionsViewModel = viewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val c = ui.collections.firstOrNull { it.id == id }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        AppTopBar(c?.name.orEmpty(), onBack, actions = {
            // Sin colección no tiene sentido añadir ni borrar
            if (c != null) {
                IconButton({ adding = true }) { Icon(Icons.Filled.Add, stringResource(R.string.add_book)) }
                IconButton({ deleting = true }) { Icon(Icons.Filled.Delete, stringResource(R.string.delete)) }
            }
        })
        if (c == null) {
            if (!ui.loading) EmptyState(stringResource(R.string.collection_not_found))
            return@Column
        }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.collection_progress, ui.readCount(c), ui.totalOf(c)), style = MaterialTheme.typography.titleMedium)
            ProgressBar(if (ui.totalOf(c) == 0) 0f else ui.readCount(c).toFloat() / ui.totalOf(c))
        }
        val books = ui.booksOf(c)
        if (books.isEmpty()) EmptyState(stringResource(R.string.collection_empty))
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(books, key = { _, b -> b.bookId }) { i, b ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${i + 1}", style = MaterialTheme.typography.titleLarge)
                    Row(Modifier.weight(1f).clickable { onOpenBook(b.bookId) }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BookCover(b.coverUrl, width = 48.dp)
                        Column {
                            Text(b.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                            Text(b.status.label(), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    IconButton({ vm.move(c, b.bookId, -1) }, enabled = i > 0) { Icon(Icons.Filled.ArrowUpward, null) }
                    IconButton({ vm.move(c, b.bookId, 1) }, enabled = i < books.lastIndex) { Icon(Icons.Filled.ArrowDownward, null) }
                    IconButton({ vm.removeBook(c, b.bookId) }) { Icon(Icons.Filled.Close, stringResource(R.string.remove)) }
                }
            }
        }
    }

    if (adding && c != null) {
        var query by remember { mutableStateOf("") }
        // Libros que aún no están en la colección y coinciden con el texto (sin distinguir tildes ni mayúsculas)
        val q = query.slug()
        val candidates = ui.library.filter { b ->
            b.bookId !in c.bookIds &&
                (q.isEmpty() || b.title.slug().contains(q) || b.authorNames.any { it.slug().contains(q) })
        }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text(stringResource(R.string.add_book)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        query, { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.search_library)) },
                        leadingIcon = { Icon(Icons.Filled.Search, null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(Icons.Filled.Close, stringResource(R.string.remove)) }
                        }
                    )
                    if (candidates.isEmpty()) Text(stringResource(R.string.search_empty))
                    LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(candidates, key = { it.id }) { b ->
                            TextButton({ vm.addBook(c, b.bookId); adding = false }) { Text(b.title, maxLines = 1) }
                        }
                    }
                }
            },
            confirmButton = { TextButton({ adding = false }) { Text(stringResource(R.string.close)) } }
        )
    }
    if (deleting && c != null) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text(stringResource(R.string.delete)) }, text = { Text(stringResource(R.string.collection_delete_confirm)) },
            confirmButton = { TextButton({ vm.delete(c); deleting = false; onBack() }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton({ deleting = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}
