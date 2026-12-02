/**
 * Mi Rincón Literario
 * Fichero: StatsScreen.kt
 * Funcionalidad: Estadísticas de lectura con gráficos (Vico): libros y páginas por mes/año, horas de audiolibro,
 *                géneros y autores más leídos, valoraciones, formatos y progreso de colecciones.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.Formato
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.Session
import com.example.mirinconliterario.ui.components.AppTopBar
import com.example.mirinconliterario.ui.components.BarChart
import com.example.mirinconliterario.ui.components.ChipRow
import com.example.mirinconliterario.ui.components.EmptyState
import com.example.mirinconliterario.ui.components.ProgressBar
import com.example.mirinconliterario.ui.components.SectionTitle
import com.example.mirinconliterario.ui.components.label
import com.example.mirinconliterario.util.ReadingStats
import com.example.mirinconliterario.util.StatsCalculator
import com.example.mirinconliterario.util.toHoursMinutes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class StatsUi(val years: List<Int> = emptyList(), val stats: ReadingStats = ReadingStats())

class StatsViewModel : ViewModel() {
    /** null = todos los años (agrupado por año); un año concreto agrupa por mes. */
    val year = MutableStateFlow<Int?>(null)

    val ui: StateFlow<StatsUi> = combine(
        Graph.libraryRepository.observeReadings(Session.uid),
        Graph.libraryRepository.observeLibrary(Session.uid),
        Graph.collectionRepository.observeCollections(Session.uid),
        year
    ) { readings, library, collections, y ->
        StatsUi(StatsCalculator.years(readings), StatsCalculator.compute(readings, library, collections, y))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatsUi())
}

@Composable
fun StatsScreen(onBack: () -> Unit, vm: StatsViewModel = viewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val year by vm.year.collectAsStateWithLifecycle()
    val s = ui.stats

    Column(Modifier.fillMaxSize()) {
        AppTopBar(stringResource(R.string.statistics), onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChipRow(listOf<Int?>(null) + ui.years, year, { it?.toString() ?: stringResource(R.string.all_years) }, { vm.year.value = it })

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                Kpi(s.totalBooks.toString(), stringResource(R.string.books))
                Kpi(s.totalPages.toString(), stringResource(R.string.pages))
                Kpi(s.totalAudioMinutes.toHoursMinutes(), stringResource(R.string.audio_hours))
            }
            if (s.totalBooks == 0) { EmptyState(stringResource(R.string.stats_empty)); return@Column }

            ChartCard(stringResource(if (year == null) R.string.books_per_year else R.string.books_per_month),
                s.booksByPeriod.map { it.first.takeLast(if (year == null) 4 else 2) }, s.booksByPeriod.map { it.second })
            ChartCard(stringResource(if (year == null) R.string.pages_per_year else R.string.pages_per_month),
                s.pagesByPeriod.map { it.first.takeLast(if (year == null) 4 else 2) }, s.pagesByPeriod.map { it.second })
            ChartCard(stringResource(R.string.top_genres), s.topGenres.map { it.first.take(8) }, s.topGenres.map { it.second })
            ChartCard(stringResource(R.string.top_authors), s.topAuthors.map { it.first.substringAfterLast(' ').take(8) }, s.topAuthors.map { it.second })
            ChartCard(stringResource(R.string.rating_distribution),
                s.ratingDistribution.map { it.first.toString() }, s.ratingDistribution.map { it.second })

            SectionTitle(stringResource(R.string.formats_used))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    s.formats.forEach { (f: Formato, n) -> Text("${f.label()}: $n") }
                }
            }
            if (s.collections.isNotEmpty()) {
                SectionTitle(stringResource(R.string.collections))
                s.collections.forEach { c ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(c.name, style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.collection_progress, c.read, c.total))
                            ProgressBar(if (c.total == 0) 0f else c.read.toFloat() / c.total)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Kpi(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ChartCard(title: String, labels: List<String>, values: List<Number>) {
    if (values.isEmpty()) return
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            BarChart(labels, values)
        }
    }
}
