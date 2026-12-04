/**
 * Mi Rincón Literario
 * Fichero: Pickers.kt
 * Funcionalidad: Selectores reutilizables (estado, formato) y textos en español de los enums.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.EstadoLectura
import com.example.mirinconliterario.data.model.Formato
import com.example.mirinconliterario.data.model.TipoColeccion

@Composable
fun EstadoLectura.label(): String = stringResource(
    when (this) {
        EstadoLectura.LEYENDO -> R.string.status_reading
        EstadoLectura.POR_LEER -> R.string.status_to_read
        EstadoLectura.LEIDO -> R.string.status_read
        EstadoLectura.PAUSADO -> R.string.status_paused
        EstadoLectura.ABANDONADO -> R.string.status_abandoned
    }
)

/** Nombre del estado en singular, para el desplegable de la ficha del libro ("Leído", "TBR (Por leer)"...). */
@Composable
fun EstadoLectura.menuLabel(): String = stringResource(
    when (this) {
        EstadoLectura.LEYENDO -> R.string.status_reading
        EstadoLectura.POR_LEER -> R.string.status_tbr_menu
        EstadoLectura.LEIDO -> R.string.status_read_single
        EstadoLectura.PAUSADO -> R.string.status_paused_single
        EstadoLectura.ABANDONADO -> R.string.status_abandoned_single
    }
)

/** Nombre corto del estado para la casilla "Estado" de la ficha ("TBR" en lugar de "Por leer"). */
@Composable
fun EstadoLectura.shortLabel(): String =
    if (this == EstadoLectura.POR_LEER) stringResource(R.string.status_tbr) else menuLabel()

@Composable
fun Formato.label(): String = stringResource(
    when (this) {
        Formato.FISICO -> R.string.format_physical
        Formato.DIGITAL -> R.string.format_digital
        Formato.AUDIOLIBRO -> R.string.format_audio
    }
)

@Composable
fun TipoColeccion.label(): String = stringResource(
    when (this) {
        TipoColeccion.SAGA -> R.string.col_saga
        TipoColeccion.TRILOGIA -> R.string.col_trilogy
        TipoColeccion.BILOGIA -> R.string.col_bilogy
        TipoColeccion.OTRA -> R.string.col_other
    }
)

@Composable
fun StatusChips(selected: EstadoLectura?, onSelect: (EstadoLectura) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EstadoLectura.entries.forEach {
            FilterChip(selected == it, { onSelect(it) }, label = { Text(it.label()) })
        }
    }
}

@Composable
fun FormatChips(selected: Formato?, onSelect: (Formato) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Formato.entries.forEach {
            FilterChip(selected == it, { onSelect(it) }, label = { Text(it.label()) })
        }
    }
}

@Composable
fun <T> ChipRow(items: List<T>, selected: T?, label: @Composable (T) -> String, onSelect: (T) -> Unit,
                modifier: Modifier = Modifier) {
    Row(modifier.horizontalScroll(rememberScrollState()).padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { FilterChip(selected == it, { onSelect(it) }, label = { Text(label(it)) }) }
    }
}
