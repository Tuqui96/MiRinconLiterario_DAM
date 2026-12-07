/**
 * Mi Rincón Literario
 * Fichero: CollectionsViewModel.kt
 * Funcionalidad: Lógica de colecciones (sagas, trilogías, bilogías): crear, ordenar libros y calcular el progreso.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.collections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mirinconliterario.data.model.BookCollection
import com.example.mirinconliterario.data.model.EstadoLectura
import com.example.mirinconliterario.data.model.TipoColeccion
import com.example.mirinconliterario.data.model.UserBook
import com.example.mirinconliterario.data.repository.CollectionRepository
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.LibraryRepository
import com.example.mirinconliterario.data.repository.Session
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CollectionsUi(
    /** true hasta la primera respuesta de Firestore; así no se confunde "cargando" con "ya no existe". */
    val loading: Boolean = true,
    val collections: List<BookCollection> = emptyList(),
    val library: List<UserBook> = emptyList()
) {
    fun readCount(c: BookCollection): Int {
        val read = library.filter { it.status == EstadoLectura.LEIDO }.map { it.bookId }.toSet()
        return booksOf(c).count { it.bookId in read }
    }
    /** Libros de la colección que siguen en la biblioteca (se ignoran referencias viejas y repetidas). */
    fun booksOf(c: BookCollection): List<UserBook> {
        val byId = library.associateBy { it.bookId }
        return c.bookIds.distinct().mapNotNull { byId[it] }
    }
    /** Total real de la colección: solo cuenta los libros que existen en la biblioteca. */
    fun totalOf(c: BookCollection): Int = booksOf(c).size
}

class CollectionsViewModel(
    private val repo: CollectionRepository = Graph.collectionRepository,
    library: LibraryRepository = Graph.libraryRepository
) : ViewModel() {
    private val uid = Session.uid

    val ui: StateFlow<CollectionsUi> = combine(repo.observeCollections(uid), library.observeLibrary(uid)) { c, l ->
        CollectionsUi(loading = false, collections = c.sortedBy { it.name.lowercase() }, library = l)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CollectionsUi())

    fun create(name: String, type: TipoColeccion) {
        if (name.isBlank()) return
        viewModelScope.launch { repo.create(uid, BookCollection(name = name.trim(), type = type)) }
    }

    fun delete(c: BookCollection) { viewModelScope.launch { repo.delete(uid, c.id) } }

    fun addBook(c: BookCollection, bookId: String) {
        if (bookId in c.bookIds) return
        viewModelScope.launch { repo.setBooks(uid, c.id, c.bookIds + bookId) }
    }

    fun removeBook(c: BookCollection, bookId: String) {
        viewModelScope.launch { repo.setBooks(uid, c.id, c.bookIds - bookId) }
    }

    /** Mueve un libro una posición arriba (-1) o abajo (+1) en el orden de la colección. */
    fun move(c: BookCollection, bookId: String, delta: Int) {
        val list = c.bookIds.toMutableList()
        val i = list.indexOf(bookId)
        val j = i + delta
        if (i < 0 || j !in list.indices) return
        list[i] = list[j].also { list[j] = list[i] }
        viewModelScope.launch { repo.setBooks(uid, c.id, list) }
    }
}
