/**
 * Mi Rincón Literario
 * Fichero: HomeScreen.kt
 * Funcionalidad: Pantalla de inicio: saludo, lecturas en curso con su progreso, libros pendientes,
 *                resumen del año y acceso a notificaciones (con contador).
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.EstadoLectura
import com.example.mirinconliterario.data.model.Reading
import com.example.mirinconliterario.data.model.UserBook
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.Session
import com.example.mirinconliterario.ui.components.AppTopBar
import com.example.mirinconliterario.ui.components.BookCover
import com.example.mirinconliterario.ui.components.EmptyState
import com.example.mirinconliterario.ui.components.ProgressBar
import com.example.mirinconliterario.ui.components.SectionTitle
import com.example.mirinconliterario.util.toYear
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUi(
    val reading: List<Reading> = emptyList(),
    val lastRead: Reading? = null,     // última lectura terminada
    val nextUp: UserBook? = null,      // próximo libro pendiente
    val booksThisYear: Int = 0,
    val total: Int = 0
)

class HomeViewModel : ViewModel() {
    val ui: StateFlow<HomeUi> = combine(
        Graph.libraryRepository.observeReadings(Session.uid),
        Graph.libraryRepository.observeLibrary(Session.uid)
    ) { readings, library ->
        val year = System.currentTimeMillis().toYear()
        HomeUi(
            // Solo las lecturas en curso de libros que siguen en estado "Leyendo" en la biblioteca
            reading = readings.filter { r ->
                r.status == EstadoLectura.LEYENDO &&
                    library.any { it.bookId == r.bookId && it.status == EstadoLectura.LEYENDO }
            },
            lastRead = readings.filter { it.status == EstadoLectura.LEIDO && it.endDate > 0 }.maxByOrNull { it.endDate },
            // Solo la que la persona ha marcado como próxima lectura (desde el estado "TBR" de la ficha)
            nextUp = library.firstOrNull { it.nextUp && it.status == EstadoLectura.POR_LEER },
            booksThisYear = readings.count { it.status == EstadoLectura.LEIDO && it.endDate > 0 && it.endDate.toYear() == year },
            total = library.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUi())
}

@Composable
fun HomeScreen(
    unread: Int, onOpenBook: (String) -> Unit, onOpenNotifications: () -> Unit, onOpenSearch: () -> Unit,
    vm: HomeViewModel = viewModel()
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        AppTopBar(stringResource(R.string.app_name), actions = {
            IconButton(onOpenNotifications) {
                BadgedBox(badge = { if (unread > 0) Badge { Text("$unread") } }) {
                    Icon(Icons.Filled.Notifications, stringResource(R.string.notifications))
                }
            }
        })
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceAround) {
                        Stat(ui.booksThisYear.toString(), stringResource(R.string.read_this_year))
                        Stat(ui.total.toString(), stringResource(R.string.books_in_library))
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.reading_now)) }
            if (ui.reading.isEmpty()) item {
                Column {
                    EmptyState(stringResource(R.string.nothing_reading))
                    Button(onOpenSearch) { Text(stringResource(R.string.find_book)) }
                }
            }
            items(ui.reading, key = { it.id }) { r ->
                Card(Modifier.fillMaxWidth().clickable { onOpenBook(r.bookId) }) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BookCover(r.coverUrl)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(r.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                            Text(r.authorNames.joinToString(", "), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            ProgressBar(r.progress)
                        }
                    }
                }
            }
            // Tu recorrido: última lectura, la actual y la próxima, cada una con su portada
            val current = ui.reading.sortedByDescending { it.startDate }
            if (ui.lastRead != null || current.isNotEmpty() || ui.nextUp != null) {
                item { SectionTitle(stringResource(R.string.journey_title)) }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            JourneyItem(stringResource(R.string.journey_last), ui.lastRead?.title, ui.lastRead?.coverUrl,
                                Modifier.weight(1f)) { ui.lastRead?.let { onOpenBook(it.bookId) } }
                            CurrentReadingsItem(current, Modifier.weight(1f), onOpenBook)
                            JourneyItem(stringResource(R.string.journey_next), ui.nextUp?.title, ui.nextUp?.coverUrl,
                                Modifier.weight(1f)) { ui.nextUp?.let { onOpenBook(it.bookId) } }
                        }
                    }
                }
            }
        }
    }
}

/** Una de las tres casillas de "Tu recorrido": etiqueta, portada y título (o un hueco si no hay libro). */
@Composable
private fun JourneyItem(label: String, title: String?, coverUrl: String?, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clickable(enabled = title != null, onClick = onClick),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        BookCover(coverUrl.orEmpty(), width = 88.dp)
        Text(title ?: stringResource(R.string.journey_none), style = MaterialTheme.typography.bodyMedium,
            maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            color = if (title == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * Casilla central de "Tu recorrido": un carrusel con todos los libros que se están leyendo ahora.
 * Se desliza hacia los lados y, si hay más de uno, unos puntos indican cuál se ve.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun CurrentReadingsItem(readings: List<Reading>, modifier: Modifier, onOpenBook: (String) -> Unit) {
    if (readings.size <= 1) {
        val r = readings.firstOrNull()
        JourneyItem(stringResource(R.string.journey_current), r?.title, r?.coverUrl, modifier) { r?.let { onOpenBook(it.bookId) } }
        return
    }
    val pager = androidx.compose.foundation.pager.rememberPagerState { readings.size }
    Column(modifier, horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.journey_current), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        androidx.compose.foundation.pager.HorizontalPager(pager, Modifier.fillMaxWidth()) { page ->
            val r = readings[page]
            Column(
                Modifier.fillMaxWidth().clickable { onOpenBook(r.bookId) },
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BookCover(r.coverUrl, width = 88.dp)
                Text(r.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, color = MaterialTheme.colorScheme.onSurface,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(readings.size) { i ->
                androidx.compose.foundation.layout.Box(
                    Modifier.size(7.dp).background(
                        if (i == pager.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        androidx.compose.foundation.shape.CircleShape
                    )
                )
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
