/**
 * Mi Rincón Literario
 * Fichero: ImportViewModel.kt
 * Funcionalidad: Estado de la importación de libros desde un CSV: lectura del archivo, vista previa, progreso y resumen.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.importbooks

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.ImportRepository
import com.example.mirinconliterario.data.repository.ImportSummary
import com.example.mirinconliterario.data.repository.Session
import com.example.mirinconliterario.util.CsvImport
import com.example.mirinconliterario.util.ImportParseResult
import com.example.mirinconliterario.util.toErrorRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ImportUi {
    data object Idle : ImportUi
    data object Reading : ImportUi
    data class Preview(val result: ImportParseResult) : ImportUi
    data class Importing(val done: Int, val total: Int) : ImportUi
    data class Done(val summary: ImportSummary) : ImportUi
    data class Error(@StringRes val messageRes: Int) : ImportUi
}

class ImportViewModel(private val repo: ImportRepository = Graph.importRepository) : ViewModel() {

    private val _state = MutableStateFlow<ImportUi>(ImportUi.Idle)
    val state: StateFlow<ImportUi> = _state.asStateFlow()

    fun reading() { _state.value = ImportUi.Reading }

    /** Recibe los bytes del archivo elegido (null si no se ha podido leer) y prepara la vista previa. */
    fun onFileRead(bytes: ByteArray?) {
        _state.value = when {
            bytes == null || bytes.isEmpty() -> ImportUi.Error(R.string.err_import_read)
            bytes.size > MAX_BYTES -> ImportUi.Error(R.string.err_import_too_big)
            else -> {
                val result = CsvImport.parse(CsvImport.decode(bytes))
                when {
                    !result.hasTitleColumn -> ImportUi.Error(R.string.err_import_no_title)
                    result.rows.isEmpty() -> ImportUi.Error(R.string.err_import_empty)
                    result.rows.size > MAX_ROWS -> ImportUi.Error(R.string.err_import_too_many)
                    else -> ImportUi.Preview(result)
                }
            }
        }
    }

    /** @param createCollections agrupar las series del archivo en colecciones (saga) ordenadas por número */
    fun start(createCollections: Boolean) {
        val preview = _state.value as? ImportUi.Preview ?: return
        val rows = preview.result.rows
        _state.value = ImportUi.Importing(0, rows.size)
        viewModelScope.launch {
            _state.value = try {
                val summary = repo.import(Session.uid, rows, createCollections) { done ->
                    _state.value = ImportUi.Importing(done, rows.size)
                }
                ImportUi.Done(summary)
            } catch (e: Exception) {
                ImportUi.Error(e.toErrorRes())
            }
        }
    }

    fun reset() { _state.value = ImportUi.Idle }

    companion object {
        const val MAX_BYTES = 5 * 1024 * 1024
        const val MAX_ROWS = 2000
    }
}
