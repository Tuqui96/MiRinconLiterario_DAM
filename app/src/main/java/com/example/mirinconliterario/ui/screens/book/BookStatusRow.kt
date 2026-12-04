/**
 * Mi Rincón Literario
 * Fichero: BookStatusRow.kt
 * Funcionalidad: Fila superior de la ficha del libro: una única cápsula con cuatro casillas del mismo tamaño:
 *                Estado (desplegable, con la opción de marcar la próxima lectura), Inicio y Fin de la lectura
 *                (selector de fecha) y "?" con el formato del libro.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.book

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.EstadoLectura
import com.example.mirinconliterario.data.model.Formato
import com.example.mirinconliterario.ui.components.DatePickerDialogSimple
import com.example.mirinconliterario.ui.components.label
import com.example.mirinconliterario.ui.components.menuLabel
import com.example.mirinconliterario.ui.components.shortLabel
import com.example.mirinconliterario.util.toDateString

/**
 * @param startDate / endDate fechas de la lectura de referencia (0 = sin fecha)
 * @param hasReading false si el libro aún no tiene ninguna lectura (p. ej. está en "Por leer"): las fechas se desactivan
 */
@Composable
fun BookStatusRow(
    status: EstadoLectura, format: Formato, startDate: Long, endDate: Long, hasReading: Boolean, nextUp: Boolean,
    onStatus: (EstadoLectura) -> Unit, onToggleNext: () -> Unit, onFormat: (Formato) -> Unit,
    onStart: (Long) -> Unit, onEnd: (Long) -> Unit, modifier: Modifier = Modifier
) {
    var statusMenu by remember { mutableStateOf(false) }
    var formatMenu by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf<String?>(null) }

    // Una sola cápsula; las cuatro casillas reparten el ancho a partes iguales
    Surface(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            // Estado
            Box(Modifier.weight(1f).fillMaxHeight()) {
                Cell(stringResource(R.string.status), status.shortLabel(), dropdown = true, onClick = { statusMenu = true })
                DropdownMenu(statusMenu, { statusMenu = false }) {
                    EstadoLectura.entries.forEach { s ->
                        DropdownMenuItem(
                            text = { Text(s.menuLabel()) },
                            trailingIcon = { if (s == status) Icon(Icons.Filled.Check, null) },
                            onClick = { statusMenu = false; if (s != status) onStatus(s) }
                        )
                    }
                    // Solo los libros en "Por leer" pueden ser la próxima lectura
                    if (status == EstadoLectura.POR_LEER) {
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(if (nextUp) R.string.unmark_next_read else R.string.mark_next_read)) },
                            onClick = { statusMenu = false; onToggleNext() }
                        )
                    }
                }
            }
            Separator()
            // Inicio
            Box(Modifier.weight(1f).fillMaxHeight()) {
                Cell(stringResource(R.string.row_start), startDate.toDateString(), enabled = hasReading,
                    onClick = { picking = "start" })
            }
            Separator()
            // Fin
            Box(Modifier.weight(1f).fillMaxHeight()) {
                Cell(stringResource(R.string.row_end), endDate.toDateString(), enabled = hasReading,
                    onClick = { picking = "end" })
            }
            Separator()
            // Formato (solo el "?", sin etiqueta encima)
            Box(Modifier.weight(1f).fillMaxHeight()) {
                Cell(null, "?", big = true, onClick = { formatMenu = true })
                DropdownMenu(formatMenu, { formatMenu = false }) {
                    Formato.entries.forEach { f ->
                        DropdownMenuItem(
                            text = { Text(f.label()) },
                            trailingIcon = { if (f == format) Icon(Icons.Filled.Check, null) },
                            onClick = { formatMenu = false; if (f != format) onFormat(f) }
                        )
                    }
                }
            }
        }
    }

    when (picking) {
        "start" -> DatePickerDialogSimple(startDate, { picking = null }, onStart)
        "end" -> DatePickerDialogSimple(endDate, { picking = null }, onEnd)
    }
}

/** Línea fina que separa dos casillas dentro de la cápsula. */
@Composable
private fun Separator() {
    Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 8.dp).background(MaterialTheme.colorScheme.outlineVariant))
}

/**
 * Casilla de la fila: etiqueta pequeña arriba (opcional) y valor debajo. Los tamaños de letra son fijos y
 * pequeños para que "Abandonado" y las fechas (dd/MM/yyyy) quepan enteros en un cuarto del ancho.
 */
@Composable
private fun Cell(
    label: String?, value: String, onClick: () -> Unit, enabled: Boolean = true,
    dropdown: Boolean = false, big: Boolean = false
) {
    Column(
        Modifier.fillMaxSize().clickable(enabled = enabled, onClick = onClick).padding(horizontal = 2.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        if (label != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                if (dropdown) Icon(Icons.Filled.ArrowDropDown, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            value, fontSize = if (big) 20.sp else 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false,
            textAlign = TextAlign.Center,
            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
