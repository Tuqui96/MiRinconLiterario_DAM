/**
 * Mi Rincón Literario
 * Fichero: LibraryScreen.kt
 * Funcionalidad: Biblioteca personal con pestañas de estado, vista en cuadrícula o lista,
 *                búsqueda, filtros (género, formato, autor, colección) y ordenación.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.EstadoLectura
import com.example.mirinconliterario.data.model.Formato
import com.example.mirinconliterario.ui.components.AppTopBar
import com.example.mirinconliterario.ui.components.EmptyState
import com.example.mirinconliterario.ui.components.LoadingBox
import com.example.mirinconliterario.ui.components.UserBookGridItem
import com.example.mirinconliterario.ui.components.UserBookRow
import com.example.mirinconliterario.ui.components.label
import com.example.mirinconliterario.util.LibrarySort
import com.example.mirinconliterario.util.genreName

@Composable
private fun LibrarySort.label() = stringResource(
    when (this) {
        LibrarySort.TITULO -> R.string.sort_title
        LibrarySort.AUTOR -> R.string.sort_author
        LibrarySort.FECHA -> R.string.sort_date
        LibrarySort.VALORACION -> R.string.sort_rating
    }
)

@Composable
fun LibraryScreen(onOpenBook: (String) -> Unit, onOpenCollections: () -> Unit, vm: LibraryViewModel = viewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val f by vm.filters.collectAsStateWithLifecycle()
    var showFilters by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        AppTopBar(stringResource(R.string.nav_library), actions = {
            TextButton(onOpenCollections) { Text(stringResource(R.string.collections)) }
            IconButton({ vm.update { it.copy(grid = !it.grid) } }) {
                Icon(if (f.grid) Icons.Filled.ViewList else Icons.Filled.GridView, stringResource(R.string.change_view))
            }
            IconButton({ showFilters = !showFilters }) { Icon(Icons.Filled.FilterList, stringResource(R.string.filters)) }
        })
        ScrollableTabRow(selectedTabIndex = EstadoLectura.entries.indexOf(f.status), edgePadding = 8.dp) {
            EstadoLectura.entries.forEach { s ->
                Tab(f.status == s, { vm.update { it.copy(status = s) } },
                    text = { Text("${s.label()} (${ui.counts[s] ?: 0})") })
            }
        }
        OutlinedTextField(f.query, { q -> vm.update { it.copy(query = q) } }, singleLine = true,
            label = { Text(stringResource(R.string.search_library)) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp))

        if (showFilters) FiltersPanel(ui, f, vm)

        when {
            ui.loading -> LoadingBox()
            ui.shown.isEmpty() -> EmptyState(stringResource(R.string.library_empty))
            f.grid -> LazyVerticalGrid(GridCells.Adaptive(100.dp), contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                items(ui.shown, key = { it.id }) { UserBookGridItem(it) { onOpenBook(it.bookId) } }
            }
            else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(ui.shown, key = { it.id }) { UserBookRow(it, { onOpenBook(it.bookId) }) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FiltersPanel(ui: LibraryUi, f: LibraryFilters, vm: LibraryViewModel) {
    val formatOptions = Formato.entries.map { it.name to it.label() }
    val sortOptions = LibrarySort.entries.map { it.name to it.label() }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuButton(stringResource(R.string.genre), f.genreId?.let { genreName(it) }, ui.genres.map { it to genreName(it) }) { id ->
                vm.update { it.copy(genreId = id) }
            }
            MenuButton(stringResource(R.string.format), formatOptions.firstOrNull { it.first == f.format?.name }?.second,
                formatOptions) { id -> vm.update { it.copy(format = id?.let { n -> Formato.valueOf(n) }) } }
            MenuButton(stringResource(R.string.author), f.author, ui.authors.map { it to it }) { id ->
                vm.update { it.copy(author = id) }
            }
            MenuButton(stringResource(R.string.collection), ui.collections.firstOrNull { it.id == f.collectionId }?.name,
                ui.collections.map { it.id to it.name }) { id -> vm.update { it.copy(collectionId = id) } }
            MenuButton(stringResource(R.string.sort_by), sortOptions.firstOrNull { it.first == f.sort.name }?.second,
                sortOptions, allowClear = false) { id ->
                id?.let { n -> vm.update { it.copy(sort = LibrarySort.valueOf(n)) } }
            }
        }
        TextButton({ vm.clearFilters() }) { Text(stringResource(R.string.clear_filters)) }
    }
}

/** Botón con menú desplegable de opciones (id, texto). */
@Composable
private fun MenuButton(
    title: String, current: String?, options: List<Pair<String, String>>, allowClear: Boolean = true,
    onSelect: (String?) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Column {
        TextButton({ open = true }) { Text(if (current != null) "$title: $current" else title) }
        DropdownMenu(open, { open = false }) {
            if (allowClear) DropdownMenuItem({ Text(stringResource(R.string.all)) }, { onSelect(null); open = false })
            options.forEach { (id, text) ->
                DropdownMenuItem({ Text(text) }, { onSelect(id); open = false })
            }
        }
    }
}
