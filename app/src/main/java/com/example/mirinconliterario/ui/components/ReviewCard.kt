/**
 * Mi Rincón Literario
 * Fichero: ReviewCard.kt
 * Funcionalidad: Tarjeta de opinión pública con valoración, texto (oculto si tiene spoilers),
 *                "me gusta" y respuestas. También el selector de fecha reutilizable.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.Review
import com.example.mirinconliterario.data.model.ReviewReply
import com.example.mirinconliterario.util.toDateString
import kotlinx.coroutines.flow.Flow

@Composable
fun ReviewCard(
    review: Review,
    myUid: String,
    showBookTitle: Boolean,
    onLike: () -> Unit,
    onReply: (String) -> Unit,
    repliesProvider: (String) -> Flow<List<ReviewReply>>,
    onOpenUser: ((String) -> Unit)? = null,
    onOpenBook: ((String) -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    var replyText by remember { mutableStateOf("") }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onOpenUser != null) {
                    TextButton(onClick = { onOpenUser(review.uid) }) {
                        Text("@${review.username}", style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    Text("@${review.username}", style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 8.dp))
                }
                RatingBar(review.rating, size = 18.dp)
            }
            if (showBookTitle) {
                TextButton(onClick = { onOpenBook?.invoke(review.bookId) }, enabled = onOpenBook != null) {
                    Text(review.bookTitle)
                }
            }
            if (review.text.isNotBlank()) SpoilerText(review.text, review.hasSpoilers)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onLike) {
                    Icon(if (myUid in review.likedBy) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        stringResource(R.string.like), tint = MaterialTheme.colorScheme.primary)
                }
                Text("${review.likes}")
                TextButton(onClick = { expanded = !expanded }) { Text(stringResource(R.string.replies)) }
                Text(review.createdAt.toDateString(), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (expanded) {
                val replies by remember(review.id) { repliesProvider(review.id) }
                    .collectAsStateWithLifecycle(emptyList())
                replies.sortedBy { it.createdAt }.forEach {
                    Text("@${it.username}: ${it.text}", style = MaterialTheme.typography.bodyMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(replyText, { replyText = it }, modifier = Modifier.weight(1f),
                        label = { Text(stringResource(R.string.write_reply)) }, singleLine = true)
                    IconButton(onClick = { onReply(replyText); replyText = "" }, enabled = replyText.isNotBlank()) {
                        Icon(Icons.Filled.Send, stringResource(R.string.send))
                    }
                }
            }
        }
    }
}

/** Diálogo con selector de fecha. Devuelve milisegundos UTC a mediodía para evitar saltos de día. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDialogSimple(initial: Long, onDismiss: () -> Unit, onPick: (Long) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = if (initial > 0) initial else System.currentTimeMillis())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton({ state.selectedDateMillis?.let { onPick(it + 12 * 3600_000L) }; onDismiss() }) {
                Text(stringResource(R.string.accept))
            }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } }
    ) { DatePicker(state) }
}
