/**
 * Mi Rincón Literario
 * Fichero: CoverPicker.kt
 * Funcionalidad: Selector de portada reutilizable (alta manual y ficha del libro). Permite elegir una foto de la
 *                galería, pegar un enlace a una imagen o buscar portadas en Open Library y elegir una.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.repository.BookSearchService
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.util.CoverUtils
import com.example.mirinconliterario.util.UiState
import com.example.mirinconliterario.util.toErrorRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Búsqueda de portadas candidatas (estado de la pestaña "Buscar"). */
class CoverSearchViewModel(private val service: BookSearchService = Graph.bookSearchService) : ViewModel() {
    private val _results = MutableStateFlow<UiState<List<String>>>(UiState.Idle)
    val results: StateFlow<UiState<List<String>>> = _results.asStateFlow()

    fun search(query: String) {
        if (query.isBlank()) return
        _results.value = UiState.Loading
        viewModelScope.launch {
            _results.value = try { UiState.Success(service.searchCovers(query)) }
            catch (e: Exception) { UiState.Error(e.toErrorRes()) }
        }
    }
}

/**
 * @param initialQuery texto con el que se rellena la búsqueda (título y autor del libro)
 * @param onPick recibe un enlace https o una imagen reducida (data URI)
 * @param onReset si no es null se muestra el botón de restaurar la portada original
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoverPickerSheet(
    initialQuery: String, onDismiss: () -> Unit, onPick: (String) -> Unit, onReset: (() -> Unit)? = null,
    vm: CoverSearchViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val results by vm.results.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf(initialQuery) }
    var link by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }

    // Selector de fotos del sistema: no necesita permisos
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val data = CoverUtils.readAsDataUri(context, uri)
            if (data != null) { onPick(data); onDismiss() } else error = R.string.err_cover_image
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(R.string.cover_choose), style = MaterialTheme.typography.titleLarge)

            // 1) Galería
            Button({ gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.PhotoLibrary, null)
                Text(stringResource(R.string.cover_gallery), Modifier.padding(start = 8.dp))
            }
            error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }

            HorizontalDivider()

            // 2) Enlace
            Text(stringResource(R.string.cover_link), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(link, { link = it; error = null }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.cover_link_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
            val normalized = CoverUtils.normalizeUrl(link)
            if (normalized != null) {
                BookCover(normalized, width = 80.dp)
                OutlinedButton({ onPick(normalized); onDismiss() }) { Text(stringResource(R.string.cover_use_link)) }
            } else if (link.isNotBlank()) {
                Text(stringResource(R.string.err_cover_url), color = MaterialTheme.colorScheme.error)
            }

            HorizontalDivider()

            // 3) Buscar
            Text(stringResource(R.string.cover_search), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                query, { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.cover_search_hint)) },
                trailingIcon = { IconButton({ vm.search(query) }) { Icon(Icons.Filled.Search, stringResource(R.string.search_title)) } },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.search(query) })
            )
            when (val r = results) {
                UiState.Idle -> Unit
                UiState.Loading -> Text(stringResource(R.string.loading))
                is UiState.Error -> ErrorText(r)
                is UiState.Success ->
                    if (r.data.isEmpty()) Text(stringResource(R.string.cover_none_found))
                    else LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(r.data, key = { it }) { url ->
                            BookCover(url, Modifier.clickable { onPick(url); onDismiss() }, width = 90.dp)
                        }
                    }
            }

            onReset?.let {
                HorizontalDivider()
                OutlinedButton({ it(); onDismiss() }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.cover_restore)) }
            }
        }
    }
}
