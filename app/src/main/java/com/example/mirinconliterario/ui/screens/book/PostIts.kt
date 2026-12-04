/**
 * Mi Rincón Literario
 * Fichero: PostIts.kt
 * Funcionalidad: Sección de la ficha del libro con las citas y notas privadas como post-its de colores
 *                (ligeramente girados), con un post-it "+" para añadir y un diálogo para crear, editar o borrar.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.book

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.Quote
import com.example.mirinconliterario.data.model.TipoNota
import com.example.mirinconliterario.ui.components.ChipRow
import com.example.mirinconliterario.ui.components.SectionTitle
import com.example.mirinconliterario.ui.theme.PostItBlue
import com.example.mirinconliterario.ui.theme.PostItGreen
import com.example.mirinconliterario.ui.theme.PostItInk
import com.example.mirinconliterario.ui.theme.PostItPink
import com.example.mirinconliterario.ui.theme.PostItYellow

private val postItColors = listOf(PostItYellow, PostItPink, PostItGreen, PostItBlue)
private val postItTilt = listOf(-2f, 1.5f, -1f, 2f)

/** Sección "Post-its": un post-it por cada cita o nota del libro y uno "+" al final para añadir. */
@Composable
fun PostItSection(
    quotes: List<Quote>, onAdd: (TipoNota, String, String) -> Unit,
    onEdit: (Quote, TipoNota, String, String) -> Unit, onDelete: (Quote) -> Unit, onSeeAll: () -> Unit
) {
    // null = diálogo cerrado; Quote() sin id = nuevo; con id = edición
    var editing by remember { mutableStateOf<Quote?>(null) }

    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { SectionTitle(stringResource(R.string.postits_title)) }
            TextButton(onSeeAll) { Text(stringResource(R.string.postits_see_all)) }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            itemsIndexed(quotes, key = { _, q -> q.id }) { i, q ->
                PostIt(postItColors[i % postItColors.size], postItTilt[i % postItTilt.size], Modifier.clickable { editing = q }) {
                    Text(
                        if (q.type == TipoNota.CITA) "“${q.text}”" else q.text,
                        style = MaterialTheme.typography.bodyMedium, color = PostItInk,
                        fontStyle = if (q.type == TipoNota.CITA) FontStyle.Italic else FontStyle.Normal,
                        maxLines = 6, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                    )
                    if (q.location.isNotBlank()) Text(q.location, style = MaterialTheme.typography.labelSmall, color = PostItInk)
                }
            }
            item(key = "add") {
                PostIt(postItColors[quotes.size % postItColors.size], postItTilt[quotes.size % postItTilt.size],
                    Modifier.clickable { editing = Quote() }) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Add, stringResource(R.string.add), Modifier.size(36.dp), tint = PostItInk)
                    }
                }
            }
        }
    }

    editing?.let { q ->
        QuoteDialog(
            initial = q, onDismiss = { editing = null },
            onSave = { type, text, loc -> if (q.id.isEmpty()) onAdd(type, text, loc) else onEdit(q, type, text, loc) },
            onDelete = if (q.id.isNotEmpty()) ({ onDelete(q) }) else null
        )
    }
}

/** Un post-it: papel de color con esquinas casi rectas, sombra suave y un pequeño giro. */
@Composable
private fun PostIt(color: Color, tilt: Float, modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Surface(
        modifier.width(150.dp).height(150.dp).rotate(tilt),
        shape = RoundedCornerShape(4.dp), color = color, shadowElevation = 4.dp
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}

/** Crea o edita una cita/nota. Si [onDelete] no es null, se ofrece también borrarla. */
@Composable
private fun QuoteDialog(
    initial: Quote, onDismiss: () -> Unit, onSave: (TipoNota, String, String) -> Unit, onDelete: (() -> Unit)?
) {
    var type by remember { mutableStateOf(initial.type) }
    var text by remember { mutableStateOf(initial.text) }
    var location by remember { mutableStateOf(initial.location) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (onDelete == null) R.string.new_quote else R.string.edit_postit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipRow(TipoNota.entries, type, { stringResource(if (it == TipoNota.CITA) R.string.quote else R.string.note) }, { type = it })
                OutlinedTextField(text, { text = it }, minLines = 3, modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.text)) })
                OutlinedTextField(location, { location = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.page_or_location)) })
            }
        },
        confirmButton = {
            TextButton({ if (text.isNotBlank()) { onSave(type, text, location); onDismiss() } }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton({ onDelete(); onDismiss() }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
                TextButton(onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        }
    )
}
