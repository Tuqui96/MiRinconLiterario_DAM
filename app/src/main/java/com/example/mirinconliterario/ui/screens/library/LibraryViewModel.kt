/**
 * Mi Rincón Literario
 * Fichero: LibraryViewModel.kt
 * Funcionalidad: Biblioteca personal: combina los libros del usuario con los filtros, la búsqueda y la ordenación.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mirinconliterario.data.model.BookCollection
import com.example.mirinconliterario.data.model.EstadoLectura
import com.example.mirinconliterario.data.model.Formato
import com.example.mirinconliterario.data.model.UserBook
import com.example.mirinconliterario.data.repository.CollectionRepository
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.LibraryRepository
import com.example.mirinconliterario.data.repository.Session
import com.example.mirinconliterario.util.LibraryFilter
import com.example.mirinconliterario.util.LibrarySort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class LibraryFilters(
    val status: EstadoLectura = EstadoLectura.LEYENDO,
    val query: String = "",
    val genreId: String? = null,
    val format: Formato? = null,
    val author: String? = null,
    val collectionId: String? = null,
    val sort: LibrarySort = LibrarySort.FECHA,
    val grid: Boolean = true
)

data class LibraryUi(
    val loading: Boolean = true,
    val all: List<UserBook> = emptyList(),
    val shown: List<UserBook> = emptyList(),
    val collections: List<BookCollection> = emptyList(),
    val counts: Map<EstadoLectura, Int> = emptyMap(),
    val genres: List<String> = emptyList(),
    val authors: List<String> = emptyList()
)

class LibraryViewModel(
    library: LibraryRepository = Graph.libraryRepository,
    collections: CollectionRepository = Graph.collectionRepository
) : ViewModel() {

    private val _filters = MutableStateFlow(LibraryFilters())
    val filters: StateFlow<LibraryFilters> = _filters

    val ui: StateFlow<LibraryUi> = combine(
        library.observeLibrary(Session.uid), collections.observeCollections(Session.uid), _filters
    ) { books, cols, f ->
        val colBooks = f.collectionId?.let { id -> cols.firstOrNull { it.id == id }?.bookIds?.toSet() }
        LibraryUi(
            loading = false, all = books, collections = cols,
            shown = LibraryFilter.apply(books, f.status, f.query, f.genreId, f.format, f.author, colBooks, f.sort),
            counts = books.groupingBy { it.status }.eachCount(),
            genres = books.flatMap { it.genreIds }.distinct().sorted(),
            authors = books.flatMap { it.authorNames }.distinct().sorted()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUi())

    fun update(block: (LibraryFilters) -> LibraryFilters) = _filters.update(block)
    fun clearFilters() = _filters.update { it.copy(genreId = null, format = null, author = null, collectionId = null, query = "") }
}
