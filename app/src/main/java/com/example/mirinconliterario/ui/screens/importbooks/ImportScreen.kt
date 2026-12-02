/**
 * Mi Rincón Literario
 * Fichero: ImportScreen.kt
 * Funcionalidad: Pantalla para importar a la biblioteca libros ya leídos desde un archivo CSV (Goodreads, StoryGraph,
 *                Excel/Sheets): elegir archivo, vista previa, progreso y resumen final.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.importbooks

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mirinconliterario.R
import com.example.mirinconliterario.ui.components.AppTopBar
import com.example.mirinconliterario.ui.components.LoadingBox
import com.example.mirinconliterario.ui.components.SectionTitle
import com.example.mirinconliterario.ui.components.label
import com.example.mirinconliterario.util.toDateString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ImportScreen(onBack: () -> Unit, vm: ImportViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Selector de archivos del sistema: no necesita permisos de almacenamiento
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            vm.reading()
            scope.launch {
                val bytes = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
                }
                vm.onFileRead(bytes)
            }
        }
    }
    // Los CSV llegan con tipos MIME muy distintos según el origen (text/csv, text/plain, application/vnd.ms-excel…)
    val chooseFile = { picker.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel", "application/octet-stream")) }

    Column(Modifier.fillMaxSize()) {
        AppTopBar(stringResource(R.string.import_title), onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (val s = state) {
                ImportUi.Idle -> {
                    Text(stringResource(R.string.import_intro))
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.import_columns_title), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.import_columns_help))
                        }
                    }
                    Text(stringResource(R.string.import_notes), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(chooseFile, Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.UploadFile, null)
                        Text(stringResource(R.string.import_choose), Modifier.padding(start = 8.dp))
                    }
                }

                ImportUi.Reading -> LoadingBox(Modifier.padding(32.dp))

                is ImportUi.Preview -> {
                    val r = s.result
                    var createCollections by remember { mutableStateOf(true) }
                    val seriesCount = r.rows.map { it.series }.filter { it.isNotBlank() }.distinct().size
                    Text(pluralStringResource(R.plurals.import_detected, r.rows.size, r.rows.size),
                        style = MaterialTheme.typography.titleLarge)
                    if (r.skipped > 0) Text(pluralStringResource(R.plurals.import_skipped_no_title, r.skipped, r.skipped),
                        color = MaterialTheme.colorScheme.error)
                    Text(stringResource(R.string.import_recognised_columns, r.recognizedColumns.joinToString(", ")),
                        color = MaterialTheme.colorScheme.onSurfaceVariant)

                    SectionTitle(stringResource(R.string.import_preview))
                    r.rows.take(5).forEach { row ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Text(row.title, style = MaterialTheme.typography.titleMedium)
                                if (row.authors.isNotEmpty()) Text(row.authors.joinToString(", "))
                                val meta = listOfNotNull(
                                    row.status.label(), row.format.label(),
                                    row.rating.takeIf { it > 0 }?.let { "★ $it" },
                                    row.readDate.takeIf { it > 0 }?.toDateString(),
                                    row.series.takeIf { it.isNotBlank() }?.let { s ->
                                        val n = row.seriesNumber
                                        if (n > 0) "$s #" + (if (n % 1.0 == 0.0) n.toInt().toString() else n.toString()) else s
                                    }
                                ).joinToString(" · ")
                                Text(meta, style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (r.rows.size > 5) Text(stringResource(R.string.import_and_more, r.rows.size - 5),
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (seriesCount > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(createCollections, { createCollections = it })
                            Text(pluralStringResource(R.plurals.import_create_collections, seriesCount, seriesCount),
                                Modifier.weight(1f))
                        }
                    }
                    Button({ vm.start(createCollections && seriesCount > 0) }, Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.import_start))
                    }
                    OutlinedButton(chooseFile, Modifier.fillMaxWidth()) { Text(stringResource(R.string.import_choose_other)) }
                }

                is ImportUi.Importing -> {
                    Text(stringResource(R.string.import_progress, s.done, s.total), style = MaterialTheme.typography.titleLarge)
                    LinearProgressIndicator(progress = { if (s.total == 0) 0f else s.done.toFloat() / s.total },
                        modifier = Modifier.fillMaxWidth())
                    Text(stringResource(R.string.import_wait), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                is ImportUi.Done -> {
                    Text(stringResource(R.string.import_done), style = MaterialTheme.typography.titleLarge)
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(pluralStringResource(R.plurals.import_result_imported, s.summary.imported, s.summary.imported))
                            Text(pluralStringResource(R.plurals.import_result_duplicates, s.summary.duplicates, s.summary.duplicates))
                            if (s.summary.updated > 0) Text(
                                pluralStringResource(R.plurals.import_result_updated, s.summary.updated, s.summary.updated))
                            if (s.summary.collectionsCreated > 0) Text(
                                pluralStringResource(R.plurals.import_result_collections_created,
                                    s.summary.collectionsCreated, s.summary.collectionsCreated))
                            if (s.summary.collectionsUpdated > 0) Text(
                                pluralStringResource(R.plurals.import_result_collections_updated,
                                    s.summary.collectionsUpdated, s.summary.collectionsUpdated))
                            if (s.summary.failed > 0) Text(
                                pluralStringResource(R.plurals.import_result_failed, s.summary.failed, s.summary.failed),
                                color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Button(onBack, Modifier.fillMaxWidth()) { Text(stringResource(R.string.import_back)) }
                    OutlinedButton({ vm.reset() }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.import_another)) }
                }

                is ImportUi.Error -> {
                    Text(stringResource(s.messageRes), color = MaterialTheme.colorScheme.error)
                    Button(chooseFile, Modifier.fillMaxWidth()) { Text(stringResource(R.string.import_choose_other)) }
                    OutlinedButton({ vm.reset() }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.import_see_help)) }
                }
            }
        }
    }
}
