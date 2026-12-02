/**
 * Mi Rincón Literario
 * Fichero: BookItems.kt
 * Funcionalidad: Elementos de lista/cuadrícula para libros de la biblioteca.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mirinconliterario.data.model.UserBook

@Composable
fun UserBookRow(book: UserBook, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().clickable(onClick = onClick), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BookCover(book.coverUrl)
        Column(Modifier.weight(1f)) {
            Text(book.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
            Text(book.authorNames.joinToString(", "), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(book.status.label(), style = MaterialTheme.typography.bodyMedium)
                if (book.rating > 0) RatingBar(book.rating, Modifier.padding(start = 8.dp), size = 16.dp)
            }
        }
    }
}

@Composable
fun UserBookGridItem(book: UserBook, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        BookCover(book.coverUrl, width = 96.dp)
        Text(book.title, maxLines = 2, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp))
    }
}
