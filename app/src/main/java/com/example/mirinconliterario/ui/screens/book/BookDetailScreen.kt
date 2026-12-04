/**
 * Mi Rincón Literario
 * Fichero: BookDetailScreen.kt
 * Funcionalidad: Ficha de libro: datos, estado/formato, progreso, historial de lecturas, valoración con opinión
 *                (casilla de spoilers), opiniones públicas, géneros, colecciones y acceso a citas y lecturas conjuntas.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.book

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.mirinconliterario.R
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.mirinconliterario.data.model.BookCollection
import com.example.mirinconliterario.data.model.EstadoLectura
import com.example.mirinconliterario.util.slug
import com.example.mirinconliterario.data.model.Formato
import com.example.mirinconliterario.data.model.Reading
import com.example.mirinconliterario.data.repository.Session
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.example.mirinconliterario.ui.components.AppTopBar
import com.example.mirinconliterario.ui.components.BookCover
import com.example.mirinconliterario.ui.components.CoverPickerSheet
import com.example.mirinconliterario.ui.components.DatePickerDialogSimple
import com.example.mirinconliterario.ui.components.ErrorText
import com.example.mirinconliterario.ui.components.FormatChips
import com.example.mirinconliterario.ui.components.LoadingBox
import com.example.mirinconliterario.ui.components.ProgressBar
import com.example.mirinconliterario.ui.components.RatingBar
import com.example.mirinconliterario.ui.components.ReviewCard
import com.example.mirinconliterario.ui.components.SectionTitle
import com.example.mirinconliterario.ui.components.StatusChips
import com.example.mirinconliterario.ui.components.label
import com.example.mirinconliterario.util.genreName
import com.example.mirinconliterario.util.parseHoursMinutes
import com.example.mirinconliterario.util.toDateString
import com.example.mirinconliterario.util.toHoursMinutes

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun BookDetailScreen(
    bookId: String, onBack: () -> Unit, onOpenAuthor: (String) -> Unit,
    onOpenQuotes: (String) -> Unit, onNewBuddyRead: (String) -> Unit
) {
    val vm: BookDetailViewModel = viewModel(key = "book_$bookId", factory = viewModelFactory {
        initializer { BookDetailViewModel(bookId) }
    })
    val ui by vm.ui.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val removed by vm.removed.collectAsStateWithLifecycle()
    val genres by vm.genres.collectAsStateWithLifecycle()
    val quotes by vm.quotes.collectAsStateWithLifecycle()
    val myUid = Session.uid

    var dialog by remember { mutableStateOf<String?>(null) }  // progress, dates, genres, collection, delete
    LaunchedEffect(removed) { if (removed) onBack() }

    Column(Modifier.fillMaxSize()) {
        // Si la persona editó el título en su biblioteca, se ve el suyo; si no, el del catálogo
        val shownTitle = ui.userBook?.title?.takeIf { it.isNotBlank() } ?: ui.book?.title ?: stringResource(R.string.book)
        AppTopBar(shownTitle, onBack, actions = {
            if (ui.book != null) IconButton({ dialog = "info" }) {
                Icon(Icons.Filled.Info, stringResource(R.string.book_info))
            }
            if (ui.userBook != null) IconButton({ dialog = "names" }) {
                Icon(Icons.Filled.Edit, stringResource(R.string.edit_names))
            }
        })
        val book = ui.book
        if (ui.loading) { LoadingBox(); return@Column }
        if (book == null) {
            Text(stringResource(R.string.book_not_found), Modifier.padding(16.dp)); return@Column
        }
        val ub = ui.userBook
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (ub != null) item {
                // Estado | Inicio | Fin | ? (formato), encima de la portada
                val dr = ui.dateReading
                BookStatusRow(
                    status = ub.status, format = ub.format, startDate = dr?.startDate ?: 0L, endDate = dr?.endDate ?: 0L,
                    hasReading = dr != null, nextUp = ub.nextUp,
                    onStatus = { vm.changeStatus(it) }, onToggleNext = { vm.setNextUp(!ub.nextUp) },
                    onFormat = { vm.changeFormat(it) },
                    onStart = { d -> dr?.let { vm.saveDates(it, d, it.endDate) } },
                    onEnd = { d -> dr?.let { vm.saveDates(it, it.startDate, d) } }
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Si la persona cambió la portada, se ve la suya; si no, la del catálogo
                    val cover = ub?.coverUrl?.takeIf { it.isNotBlank() } ?: book.coverUrl
                    BookCover(cover, if (ub != null) Modifier.clickable { dialog = "cover" } else Modifier, width = 110.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(shownTitle, style = MaterialTheme.typography.headlineMedium)
                        val authorNames = ub?.authorNames?.takeIf { it.isNotEmpty() } ?: book.authorNames
                        val authorIds = if (ub?.authorNames?.isNotEmpty() == true) ub.authorIds else book.authorIds
                        authorNames.forEachIndexed { i, name ->
                            TextButton(onClick = { authorIds.getOrNull(i)?.let(onOpenAuthor) }) { Text(name) }
                        }
                        // El año y el ISBN no se muestran aquí: están en la ventana de información y en la de edición
                        val meta = listOfNotNull(
                            // Si la persona corrigió el total en su biblioteca, se ve el suyo; si no, el del catálogo
                            (ub?.totalPages?.takeIf { it > 0 } ?: book.pages).takeIf { it > 0 }
                                ?.let { stringResource(R.string.pages_count, it) },
                            (ub?.totalMinutes?.takeIf { it > 0 } ?: book.audioMinutes).takeIf { it > 0 }
                                ?.let { stringResource(R.string.audiobook_duration, it.toHoursMinutes()) }
                        ).joinToString(" · ")
                        if (meta.isNotBlank()) Text(meta, color = MaterialTheme.colorScheme.onSurfaceVariant)                    }
                }
            }
            item {
                // FlowRow: si no caben en una línea, los géneros y el botón pasan a la siguiente
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    val ids = ub?.genreIds ?: book.genreIds
                    ids.take(4).forEach { FilterChip(false, {}, label = { Text(genreName(it), maxLines = 1) }) }
                    TextButton({ vm.loadGenres(); dialog = "genres" }) { Text(stringResource(R.string.edit_genres), maxLines = 1) }
                }
            }
            if (book.description.isNotBlank()) item {
                var more by remember { mutableStateOf(false) }
                Column {
                    Text(book.description, maxLines = if (more) Int.MAX_VALUE else 5)
                    TextButton({ more = !more }) { Text(stringResource(if (more) R.string.see_less else R.string.see_more)) }
                }
            }
            item { ErrorText(message) }

            if (ub == null) {
                item { AddToLibraryCard { s, f -> vm.addToLibrary(s, f) } }
            } else {
                ui.activeReading?.let { r ->
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.reading_progress), style = MaterialTheme.typography.titleMedium)
                                ProgressBar(r.progress)
                                Text(progressText(r))
                                Button({ dialog = "progress" }) { Text(stringResource(R.string.update_progress)) }
                            }
                        }
                    }
                }
                // Citas y notas como post-its (la lista completa sigue en "Ver todos")
                item {
                    PostItSection(quotes, vm::addQuote, vm::updateQuote, vm::deleteQuote, onSeeAll = { onOpenQuotes(book.id) })
                }
                item {
                    OutlinedButton({ onNewBuddyRead(book.id) }) { Text(stringResource(R.string.buddy_read)) }
                }
                if (ub.status == EstadoLectura.LEIDO) item {
                    OutlinedButton({ vm.reread() }) { Text(stringResource(R.string.reread)) }
                }
                item { RatingSection(ub.rating, ub.review, ub.hasSpoilers, vm::saveReview, vm::deleteReview) }

                if (ui.readings.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.reading_history)) }
                    items(ui.readings, key = { it.id }) { r ->
                        var editing by remember { mutableStateOf(false) }
                        Card(Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${r.startDate.toDateString()} → ${if (r.endDate > 0) r.endDate.toDateString() else "…"}")
                                    Text("${r.status.label()} · ${r.format.label()}", style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton({ editing = true }) { Text(stringResource(R.string.edit_dates)) }
                            }
                        }
                        if (editing) EditDatesDialog(r, { editing = false }) { s, e -> vm.saveDates(r, s, e) }
                    }
                }
                item {
                    TextButton({ dialog = "delete" }) {
                        Text(stringResource(R.string.remove_from_library), color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            item { SectionTitle(stringResource(R.string.public_reviews)) }
            if (ui.reviews.isEmpty()) item { Text(stringResource(R.string.no_reviews)) }
            items(ui.reviews, key = { it.id }) { rv ->
                ReviewCard(rv, myUid, showBookTitle = false, onLike = { vm.toggleLike(rv) },
                    onReply = { vm.reply(rv, it) }, repliesProvider = vm::repliesOf)
            }
        }
    }

    when (dialog) {
        "info" -> ui.book?.let { b ->
            AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text(stringResource(R.string.book_info)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(ui.userBook?.title?.takeIf { it.isNotBlank() } ?: b.title, style = MaterialTheme.typography.titleMedium)
                        Text("${stringResource(R.string.isbn)}: " + b.isbn.ifBlank { stringResource(R.string.isbn_unknown) })
                        if (b.publishedYear > 0) Text(stringResource(R.string.published_year, b.publishedYear))
                    }
                },
                confirmButton = { TextButton({ dialog = null }) { Text(stringResource(R.string.close)) } }
            )
        }
        "names" -> ui.userBook?.let { ub ->
            val audio = ub.format == Formato.AUDIOLIBRO
            // Valor actual: el de la biblioteca de la persona o, si no lo tiene, el del catálogo
            val total = if (audio) (ub.totalMinutes.takeIf { it > 0 } ?: ui.book?.audioMinutes ?: 0).let { if (it > 0) it.toHoursMinutes() else "" }
            else (ub.totalPages.takeIf { it > 0 } ?: ui.book?.pages ?: 0).let { if (it > 0) it.toString() else "" }
            EditBookDialog(
                title = ub.title.ifBlank { ui.book?.title.orEmpty() },
                authors = ub.authorNames.ifEmpty { ui.book?.authorNames.orEmpty() }.joinToString(", "),
                audio = audio, total = total,
                collections = ui.collections, bookId = bookId,
                onDismiss = { dialog = null },
                onSave = { t, a, n, c -> vm.saveDetails(t, a, n); vm.assignToCollection(c) }
            )
        }
        "cover" -> ui.book?.let { b ->
            val changed = ui.userBook?.coverUrl?.let { it.isNotBlank() && it != b.coverUrl } == true
            CoverPickerSheet(
                initialQuery = b.isbn.ifBlank { (listOf(b.title) + b.authorNames.take(1)).joinToString(" ") },
                onDismiss = { dialog = null }, onPick = { vm.changeCover(it) },
                onReset = if (changed) ({ vm.changeCover(b.coverUrl) }) else null
            )
        }
        "progress" -> ui.activeReading?.let { r ->
            ProgressDialog(r, { dialog = null }) { page, min, tp, tm -> vm.saveProgress(r, page, min, tp, tm) }
        }
        "genres" -> GenresDialog(genres.map { it.id to it.name }, ui.userBook?.genreIds ?: ui.book?.genreIds.orEmpty(),
            { dialog = null }) { vm.saveGenres(it) }
        "delete" -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(stringResource(R.string.remove_from_library)) },
            text = { Text(stringResource(R.string.remove_confirm)) },
            confirmButton = { TextButton({ dialog = null; vm.remove() }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton({ dialog = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

/**
 * Edita título, autores y total de páginas (o duración, si es audiolibro) del libro en la biblioteca de la persona
 * (el catálogo compartido no se toca). También permite añadir el libro a una colección: se busca entre las ya
 * creadas y, si no existe ninguna con ese nombre, se crea una nueva al guardar.
 */
@Composable
private fun EditBookDialog(
    title: String, authors: String, audio: Boolean, total: String,
    collections: List<BookCollection>, bookId: String,
    onDismiss: () -> Unit, onSave: (String, String, String, String) -> Unit
) {
    var t by remember { mutableStateOf(title) }
    var a by remember { mutableStateOf(authors) }
    var n by remember { mutableStateOf(total) }
    var collection by remember { mutableStateOf("") }

    val memberOf = collections.filter { bookId in it.bookIds }.joinToString(", ") { it.name }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_names)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(t, { t = it }, label = { Text(stringResource(R.string.book_title)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(a, { a = it }, label = { Text(stringResource(R.string.authors_comma)) }, modifier = Modifier.fillMaxWidth())
                // En audiolibros se edita la duración (hh:mm o hh:mm:ss); en el resto, el número de páginas
                OutlinedTextField(
                    n, { n = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(if (audio) R.string.total_time else R.string.total_pages)) },
                    keyboardOptions = KeyboardOptions(keyboardType = if (audio) KeyboardType.Text else KeyboardType.Number)
                )
                Text(stringResource(R.string.edit_names_note), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)

                // Colección: se escribe el nombre; si ya existe se añade el libro a ella y, si no, se crea al guardar
                OutlinedTextField(
                    collection, { collection = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.collection_field)) }
                )
                if (memberOf.isNotEmpty()) {
                    Text(stringResource(R.string.collection_member_of, memberOf), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            TextButton({ onSave(t, a, n, collection); onDismiss() }, enabled = t.isNotBlank()) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun progressText(r: Reading): String =
    if (r.format == Formato.AUDIOLIBRO)
        stringResource(R.string.progress_minutes, r.currentMinutes.toHoursMinutes(), r.totalMinutes.toHoursMinutes())
    else stringResource(R.string.progress_pages, r.currentPage, r.totalPages)

@Composable
private fun AddToLibraryCard(onAdd: (EstadoLectura, Formato) -> Unit) {
    var status by remember { mutableStateOf(EstadoLectura.POR_LEER) }
    var format by remember { mutableStateOf(Formato.FISICO) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.not_in_library), style = MaterialTheme.typography.titleMedium)
            StatusChips(status, { status = it })
            FormatChips(format, { format = it })
            Button({ onAdd(status, format) }) { Text(stringResource(R.string.add_to_library)) }
        }
    }
}

@Composable
private fun RatingSection(
    rating: Double, review: String, spoilers: Boolean,
    onSave: (Double, String, Boolean) -> Unit, onDelete: () -> Unit
) {
    var r by remember(rating) { mutableStateOf(rating) }
    var text by remember(review) { mutableStateOf(review) }
    var sp by remember(spoilers) { mutableStateOf(spoilers) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.my_rating), style = MaterialTheme.typography.titleMedium)
            RatingBar(r, size = 36.dp, onChange = { r = it })
            OutlinedTextField(text, { text = it }, label = { Text(stringResource(R.string.my_review)) },
                modifier = Modifier.fillMaxWidth(), minLines = 3)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(sp, { sp = it })
                Text(stringResource(R.string.contains_spoilers))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ onSave(r, text, sp) }) { Text(stringResource(R.string.save_review)) }
                if (rating > 0 || review.isNotBlank()) TextButton(onDelete) { Text(stringResource(R.string.delete)) }
            }
        }
    }
}

@Composable
private fun ProgressDialog(r: Reading, onDismiss: () -> Unit, onSave: (Int, Int, Int, Int) -> Unit) {
    val audio = r.format == Formato.AUDIOLIBRO
    var current by remember { mutableStateOf(if (audio) r.currentMinutes.toHoursMinutes() else r.currentPage.toString()) }
    var total by remember {
        mutableStateOf(
            if (audio) (if (r.totalMinutes > 0) r.totalMinutes.toHoursMinutes() else "")
            else (if (r.totalPages > 0) r.totalPages.toString() else "")
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.update_progress)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(current, { current = it }, singleLine = true,
                    label = { Text(stringResource(if (audio) R.string.current_time else R.string.current_page)) },
                    keyboardOptions = KeyboardOptions(keyboardType = if (audio) KeyboardType.Text else KeyboardType.Number))
                OutlinedTextField(total, { total = it }, singleLine = true,
                    label = { Text(stringResource(if (audio) R.string.total_time else R.string.total_pages)) },
                    keyboardOptions = KeyboardOptions(keyboardType = if (audio) KeyboardType.Text else KeyboardType.Number))
            }
        },
        confirmButton = {
            TextButton({
                if (audio) {
                    val c = parseHoursMinutes(current) ?: 0
                    val t = parseHoursMinutes(total) ?: 0
                    onSave(0, c, 0, t)
                } else {
                    onSave(current.toIntOrNull() ?: 0, 0, total.toIntOrNull() ?: 0, 0)
                }
                onDismiss()
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun EditDatesDialog(r: Reading, onDismiss: () -> Unit, onSave: (Long, Long) -> Unit) {
    var start by remember { mutableStateOf(r.startDate) }
    var end by remember { mutableStateOf(r.endDate) }
    var picking by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_dates)) },
        text = {
            Column {
                OutlinedButton({ picking = "start" }) { Text(stringResource(R.string.start_date, start.toDateString())) }
                OutlinedButton({ picking = "end" }, Modifier.padding(top = 8.dp)) {
                    Text(stringResource(R.string.end_date, end.toDateString()))
                }
            }
        },
        confirmButton = { TextButton({ onSave(start, end); onDismiss() }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
    when (picking) {
        "start" -> DatePickerDialogSimple(start, { picking = null }) { start = it }
        "end" -> DatePickerDialogSimple(end, { picking = null }) { end = it }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun GenresDialog(all: List<Pair<String, String>>, selected: List<String>, onDismiss: () -> Unit, onSave: (List<String>) -> Unit) {
    var sel by remember { mutableStateOf(selected.toSet()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_genres)) },
        text = {
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                all.forEach { (id, name) ->
                    FilterChip(id in sel, { sel = if (id in sel) sel - id else sel + id }, label = { Text(name) })
                }
            }
        },
        confirmButton = { TextButton({ onSave(sel.toList()); onDismiss() }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
