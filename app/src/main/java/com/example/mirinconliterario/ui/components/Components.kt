/**
 * Mi Rincón Literario
 * Fichero: Components.kt
 * Funcionalidad: Componentes reutilizables de interfaz: portada, valoración con estrellas, barra de progreso,
 *                cabecera de pantalla, estados vacíos/errores y texto con protección de spoilers.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.StarHalf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import com.example.mirinconliterario.util.CoverUtils
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.mirinconliterario.R
import com.example.mirinconliterario.util.UiState

/** Portada de libro con marcador cuando no hay imagen. */
@Composable
fun BookCover(url: String, modifier: Modifier = Modifier, width: Dp = 64.dp) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier.width(width).height3x2(width).clip(shape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center
    ) {
        // Las portadas subidas desde la galería se guardan como data URI; el resto son enlaces https
        val uploaded = remember(url) { if (CoverUtils.isDataUri(url)) CoverUtils.decodeDataUri(url)?.asImageBitmap() else null }
        when {
            uploaded != null -> Image(uploaded, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            url.isBlank() || CoverUtils.isDataUri(url) ->
                Icon(Icons.Filled.Book, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            else -> AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize())
        }
    }
}

private fun Modifier.height3x2(width: Dp): Modifier = this.size(width, width * 1.5f)

/** Valoración de 0,5 a 5 estrellas. Si onChange es null solo se muestra. */
@Composable
fun RatingBar(rating: Double, modifier: Modifier = Modifier, size: Dp = 24.dp, onChange: ((Double) -> Unit)? = null) {
    Row(modifier) {
        for (i in 1..5) {
            val icon = when {
                rating >= i -> Icons.Filled.Star
                rating >= i - 0.5 -> Icons.Filled.StarHalf
                else -> Icons.Filled.StarBorder
            }
            val click = if (onChange == null) Modifier else Modifier.clickable {
                // Primer toque en la estrella = entera; si ya estaba entera pasa a media
                onChange(if (rating == i.toDouble()) i - 0.5 else i.toDouble())
            }
            Icon(icon, null, tint = MaterialTheme.colorScheme.secondary, modifier = click.size(size))
        }
    }
}

/** Barra de progreso con porcentaje. */
@Composable
fun ProgressBar(progress: Float, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.weight(1f))
        Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = 8.dp))
    }
}

/** Cabecera estándar con botón de volver. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title, maxLines = 1) },
        navigationIcon = {
            if (onBack != null) IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 16.dp, bottom = 8.dp))
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ErrorText(state: UiState<*>, modifier: Modifier = Modifier) {
    if (state is UiState.Error) {
        Text(stringResource(state.messageRes), color = MaterialTheme.colorScheme.error, modifier = modifier)
    }
}

/** Texto oculto hasta que la persona decide verlo (opiniones con spoilers). */
@Composable
fun SpoilerText(text: String, hasSpoilers: Boolean, modifier: Modifier = Modifier) {
    var revealed by remember(text) { mutableStateOf(false) }
    if (!hasSpoilers || revealed) {
        Text(text, modifier = modifier)
    } else {
        Column(modifier) {
            Text(stringResource(R.string.spoiler_hidden), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { revealed = true }) { Text(stringResource(R.string.spoiler_show)) }
        }
    }
}

@Composable
fun RowSpaced(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically, content = content)
}
