/**
 * Mi Rincón Literario
 * Fichero: BookDetailViewModel.kt
 * Funcionalidad: Lógica de la ficha de libro: datos del catálogo, estado y formato, progreso de lectura,
 *                relecturas, valoración con opinión (y spoilers), opiniones públicas, géneros y colecciones.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.book

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.Book
import com.example.mirinconliterario.data.model.BookCollection
import com.example.mirinconliterario.data.model.EstadoLectura
import com.example.mirinconliterario.data.model.Formato
import com.example.mirinconliterario.data.model.Genre
import com.example.mirinconliterario.data.model.Reading
import com.example.mirinconliterario.data.model.Quote
import com.example.mirinconliterario.data.model.Review
import com.example.mirinconliterario.data.model.TipoColeccion
import com.example.mirinconliterario.data.model.TipoNota
import com.example.mirinconliterario.util.slug
import com.example.mirinconliterario.data.repository.QuoteRepository
import kotlinx.coroutines.flow.map
import com.example.mirinconliterario.data.model.UserBook
import com.example.mirinconliterario.data.repository.BookRepository
import com.example.mirinconliterario.data.repository.CollectionRepository
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.LibraryRepository
import com.example.mirinconliterario.data.repository.ReviewRepository
import com.example.mirinconliterario.data.repository.Session
import com.example.mirinconliterario.util.UiState
import com.example.mirinconliterario.util.parseHoursMinutes
import com.example.mirinconliterario.util.toErrorRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BookDetailUi(
    val loading: Boolean = true,
    val book: Book? = null,
    val userBook: UserBook? = null,
    val readings: List<Reading> = emptyList(),
    val reviews: List<Review> = emptyList(),
    val collections: List<BookCollection> = emptyList()
) {
    /** Lectura abierta: en curso o en pausa (si la hay). */
    val activeReading: Reading? get() {
        val s = userBook?.status
        if (s != EstadoLectura.LEYENDO && s != EstadoLectura.PAUSADO) return null   // en TBR, leído... no hay lectura en curso
        return readings.firstOrNull { it.status == EstadoLectura.LEYENDO || it.status == EstadoLectura.PAUSADO }
    }
    /** Lectura a la que se refieren las fechas de la fila superior: la abierta o, si no, la más reciente. */
    val dateReading: Reading? get() = activeReading ?: readings.firstOrNull()
    val myReview: Review? get() = reviews.firstOrNull { it.uid == Session.uid }
}

class BookDetailViewModel(
    private val bookId: String,
    private val books: BookRepository = Graph.bookRepository,
    private val library: LibraryRepository = Graph.libraryRepository,
    private val reviewsRepo: ReviewRepository = Graph.reviewRepository,
    private val collectionsRepo: CollectionRepository = Graph.collectionRepository,
    private val quotesRepo: QuoteRepository = Graph.quoteRepository
) : ViewModel() {

    private val uid = Session.uid

    /** Citas y notas de este libro (se muestran como post-its), de la más antigua a la más reciente. */
    val quotes: StateFlow<List<Quote>> = quotesRepo.observeQuotes(uid)
        .map { list -> list.filter { it.bookId == bookId }.sortedBy { it.createdAt } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ui: StateFlow<BookDetailUi> = combine(
        books.observeBook(bookId),
        library.observeUserBook(uid, bookId),
        library.observeReadings(uid),
        reviewsRepo.observeBookReviews(bookId),
        collectionsRepo.observeCollections(uid)
    ) { book, ub, readings, reviews, cols ->
        BookDetailUi(
            loading = false, book = book, userBook = ub,
            readings = readings.filter { it.bookId == bookId }.sortedByDescending { it.startDate },
            reviews = reviews.sortedByDescending { it.createdAt },
            collections = cols
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BookDetailUi())

    private val _genres = MutableStateFlow<List<Genre>>(emptyList())
    val genres: StateFlow<List<Genre>> = _genres.asStateFlow()

    private val _message = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    /** Último error de una acción (para mostrarlo en pantalla). */
    val message: StateFlow<UiState<Unit>> = _message.asStateFlow()

    private val _removed = MutableStateFlow(false)
    val removed: StateFlow<Boolean> = _removed.asStateFlow()

    private fun act(block: suspend () -> Unit) {
        viewModelScope.launch {
            _message.value = try { block(); UiState.Idle } catch (e: Exception) { UiState.Error(e.toErrorRes()) }
        }
    }

    fun loadGenres() {
        if (_genres.value.isNotEmpty()) return
        act { _genres.value = books.getGenres() }
    }

    fun addToLibrary(status: EstadoLectura, format: Formato) {
        val book = ui.value.book ?: return
        act { library.addToLibrary(uid, book, status, format) }
    }

    fun changeStatus(status: EstadoLectura) {
        val ub = ui.value.userBook ?: return
        if (ub.status != status) act { library.changeStatus(uid, ub, status) }
    }

    fun setNextUp(value: Boolean) = act { library.setNextUp(uid, bookId, value) }

    fun changeFormat(format: Formato) {
        val ub = ui.value.userBook ?: return
        act { library.changeFormat(uid, ub.bookId, format) }
    }

    /** Vuelve a leer un libro ya terminado: se crea una nueva lectura en el historial. */
    fun reread() {
        val ub = ui.value.userBook ?: return
        act { library.changeStatus(uid, ub, EstadoLectura.LEYENDO) }
    }

    fun remove() {
        act { library.removeFromLibrary(uid, bookId); _removed.value = true }
    }

    /**
     * Guarda el progreso. Si llega al total, el libro pasa a "Leído".
     * El total escrito en el diálogo se respeta aunque el libro ya tuviera uno (antes se ignoraba sin avisar);
     * si se deja vacío o a 0, se mantiene el que había.
     */
    fun saveProgress(reading: Reading, page: Int, minutes: Int, totalPages: Int, totalMinutes: Int) {
        val isAudio = reading.format == Formato.AUDIOLIBRO
        val pagesTotal = if (totalPages > 0) totalPages else reading.totalPages
        val minutesTotal = if (totalMinutes > 0) totalMinutes else reading.totalMinutes
        if ((!isAudio && pagesTotal > 0 && page > pagesTotal) || (isAudio && minutesTotal > 0 && minutes > minutesTotal)) {
            _message.value = UiState.Error(R.string.err_progress_over_total); return
        }
        act {
            if (pagesTotal != reading.totalPages || minutesTotal != reading.totalMinutes) {
                // Mismo cambio que "Editar datos del libro": biblioteca y todas las lecturas del libro quedan coherentes
                library.updateBookLength(uid, reading.bookId, pagesTotal, minutesTotal)
            }
            val updated = reading.copy(totalPages = pagesTotal, totalMinutes = minutesTotal)
            val finished = library.updateProgress(uid, updated, page, minutes)
            val ub = ui.value.userBook
            if (finished && ub != null) library.changeStatus(uid, ub, EstadoLectura.LEIDO)
        }
    }

    fun saveDates(reading: Reading, start: Long, end: Long) {
        if (end in 1 until start) { _message.value = UiState.Error(R.string.err_dates_order); return }
        act { library.updateReadingDates(uid, reading.id, start, end) }
    }

    /** Guarda valoración y opinión en la biblioteca y la publica en las opiniones públicas. */
    fun saveReview(rating: Double, text: String, spoilers: Boolean) {
        val ub = ui.value.userBook ?: return
        act {
            library.saveRating(uid, bookId, rating, text.trim(), spoilers)
            if (rating > 0.0 || text.isNotBlank()) {
                reviewsRepo.publish(uid, Session.profile().username, bookId, ub.title, rating, text, spoilers)
            }
        }
    }

    fun deleteReview() {
        act {
            library.saveRating(uid, bookId, 0.0, "", false)
            reviewsRepo.delete(uid, bookId)
        }
    }

    fun toggleLike(review: Review) = act { reviewsRepo.toggleLike(review, uid, Session.profile().username) }

    fun reply(review: Review, text: String) {
        if (text.isBlank()) return
        act { reviewsRepo.reply(review, uid, Session.profile().username, text) }
    }

    fun repliesOf(reviewId: String) = reviewsRepo.observeReplies(reviewId)

    fun saveGenres(ids: List<String>) {
        act {
            books.updateBookGenres(bookId, ids)
            if (ui.value.userBook != null) library.updateGenres(uid, bookId, ids)
        }
    }

    /**
     * Edita título, autores (separados por comas) y total de páginas (o duración si es audiolibro)
     * solo en la biblioteca de esta persona. Un total vacío significa "desconocido" (0).
     */
    fun saveDetails(title: String, authors: String, total: String) {
        val ub = ui.value.userBook ?: return
        if (title.isBlank()) { _message.value = UiState.Error(R.string.err_title_required); return }
        val audio = ub.format == Formato.AUDIOLIBRO
        val value = when {
            total.isBlank() -> 0
            audio -> parseHoursMinutes(total)
            else -> total.trim().toIntOrNull()?.takeIf { it >= 0 }
        }
        if (value == null) {
            _message.value = UiState.Error(if (audio) R.string.err_duration_invalid else R.string.err_pages_invalid)
            return
        }
        val names = authors.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        act {
            library.updateNames(uid, bookId, title.trim(), names)
            if (audio) library.updateBookLength(uid, bookId, ub.totalPages, value)
            else library.updateBookLength(uid, bookId, value, ub.totalMinutes)
        }
    }

    /** Cambia la portada solo en la biblioteca de esta persona (el catálogo compartido no se toca). */
    fun changeCover(url: String) {
        if (ui.value.userBook == null) return
        act { library.updateCover(uid, bookId, url) }
    }

    fun addQuote(type: TipoNota, text: String, location: String) {
        val ub = ui.value.userBook ?: return
        if (text.isBlank()) return
        act {
            quotesRepo.add(uid, Quote(bookId = bookId, bookTitle = ub.title, type = type,
                text = text.trim(), location = location.trim()))
        }
    }

    fun updateQuote(q: Quote, type: TipoNota, text: String, location: String) {
        if (text.isBlank()) return
        act { quotesRepo.update(uid, q.id, type, text.trim(), location.trim()) }
    }

    fun deleteQuote(q: Quote) = act { quotesRepo.delete(uid, q.id) }

    fun addToCollection(c: BookCollection) {
        if (bookId in c.bookIds) return
        act { collectionsRepo.setBooks(uid, c.id, c.bookIds + bookId) }
    }

    /**
     * Añade el libro a la colección con ese nombre. Si no existe ninguna con ese nombre (sin distinguir tildes
     * ni mayúsculas), se crea una nueva ya con este libro dentro.
     */
    fun assignToCollection(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val existing = ui.value.collections.firstOrNull { it.name.slug() == clean.slug() }
        if (existing != null) addToCollection(existing)
        else act { collectionsRepo.create(uid, BookCollection(name = clean, type = TipoColeccion.SAGA, bookIds = listOf(bookId))) }
    }
}
