/**
 * Mi Rincón Literario
 * Fichero: SearchViewModel.kt
 * Funcionalidad: Búsqueda en Google Books (título, autor o ISBN), alta de libros en la biblioteca
 *                y alta manual de libros que no aparecen en la API.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.Book
import com.example.mirinconliterario.data.model.EstadoLectura
import com.example.mirinconliterario.data.model.Formato
import com.example.mirinconliterario.data.repository.BookRepository
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.LibraryRepository
import com.example.mirinconliterario.data.repository.SearchMode
import com.example.mirinconliterario.data.repository.Session
import com.example.mirinconliterario.util.UiState
import com.example.mirinconliterario.util.parseHoursMinutes
import com.example.mirinconliterario.util.slug
import com.example.mirinconliterario.util.toErrorRes
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SearchViewModel(
    private val books: BookRepository = Graph.bookRepository,
    private val library: LibraryRepository = Graph.libraryRepository
) : ViewModel() {

    private val _results = MutableStateFlow<UiState<List<Book>>>(UiState.Idle)
    val results: StateFlow<UiState<List<Book>>> = _results.asStateFlow()

    private val _adding = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val adding: StateFlow<UiState<Unit>> = _adding.asStateFlow()

    private val _opened = MutableSharedFlow<String>(extraBufferCapacity = 1)
    /** Id del libro añadido (o ya existente) para abrir su ficha. */
    val opened: SharedFlow<String> = _opened.asSharedFlow()

    fun search(query: String, mode: SearchMode) {
        if (query.isBlank()) return
        _results.value = UiState.Loading
        viewModelScope.launch {
            _results.value = try {
                UiState.Success(books.search(query, mode))
            } catch (e: Exception) {
                UiState.Error(e.toErrorRes())
            }
        }
    }

    /** Guarda en el catálogo (si no estaba) y añade a la biblioteca con estado y formato. */
    fun addBook(book: Book, status: EstadoLectura, format: Formato) {
        _adding.value = UiState.Loading
        viewModelScope.launch {
            try {
                val saved = books.saveToCatalog(book)
                val uid = Session.uid
                if (library.getUserBook(uid, saved.id) == null) library.addToLibrary(uid, saved, status, format)
                _adding.value = UiState.Success(Unit)
                _opened.emit(saved.id)
            } catch (e: Exception) {
                _adding.value = UiState.Error(e.toErrorRes())
            }
        }
    }

    /**
     * Alta manual. Si el formato es audiolibro, [pages] se interpreta como duración ("13:53" o "13:53:33");
     * en otro caso es el número de páginas.
     */
    fun addManual(title: String, authors: String, pages: String, year: String, isbn: String,
                  status: EstadoLectura, format: Formato, coverUrl: String = "") {
        if (title.isBlank()) { _adding.value = UiState.Error(R.string.err_title_required); return }
        val audio = format == Formato.AUDIOLIBRO
        val minutes = if (audio && pages.isNotBlank()) parseHoursMinutes(pages) else 0
        if (minutes == null) { _adding.value = UiState.Error(R.string.err_duration_invalid); return }
        val names = authors.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        addBook(
            Book(title = title.trim(), authorNames = names, authorIds = names.map { it.slug() },
                pages = if (audio) 0 else pages.toIntOrNull() ?: 0, audioMinutes = minutes,
                publishedYear = year.toIntOrNull() ?: 0, isbn = isbn.trim(), coverUrl = coverUrl),
            status, format
        )
    }

    fun clearAdding() { _adding.value = UiState.Idle }
}
