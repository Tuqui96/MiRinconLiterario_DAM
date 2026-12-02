/**
 * Mi Rincón Literario
 * Fichero: HomeScreen.kt
 * Funcionalidad: Pantalla de inicio: saludo, lecturas en curso con su progreso, libros pendientes,
 *                resumen del año y acceso a notificaciones (con contador).
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
    val toRead: List<UserBook> = emptyList(),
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
            reading = readings.filter { it.status == EstadoLectura.LEYENDO },
            toRead = library.filter { it.status == EstadoLectura.POR_LEER }.sortedByDescending { it.addedAt }.take(10),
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
            if (ui.toRead.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.up_next)) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(ui.toRead, key = { it.id }) { b ->
                            Column(Modifier.clickable { onOpenBook(b.bookId) }) { BookCover(b.coverUrl, width = 90.dp) }
                        }
                    }
                }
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
