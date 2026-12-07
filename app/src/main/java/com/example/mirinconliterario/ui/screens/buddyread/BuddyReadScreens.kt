/**
 * Mi Rincón Literario
 * Fichero: BuddyReadScreens.kt
 * Funcionalidad: Pantallas de lecturas conjuntas: lista, creación (libro + invitados) y detalle con progreso de cada
 *                participante y comentarios por página protegidos contra spoilers.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.buddyread

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.UserBook
import com.example.mirinconliterario.ui.components.AppTopBar
import com.example.mirinconliterario.ui.components.BookCover
import com.example.mirinconliterario.ui.components.ChipRow
import com.example.mirinconliterario.ui.components.EmptyState
import com.example.mirinconliterario.ui.components.ErrorText
import com.example.mirinconliterario.ui.components.ProgressBar
import com.example.mirinconliterario.ui.components.SectionTitle
import com.example.mirinconliterario.util.UiState

@Composable
fun BuddyReadsScreen(onBack: () -> Unit, onOpenBuddy: (String) -> Unit, onNew: () -> Unit, vm: BuddyReadsViewModel = viewModel()) {
    val reads by vm.reads.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            AppTopBar(stringResource(R.string.buddy_reads), onBack)
            if (reads.isEmpty()) EmptyState(stringResource(R.string.buddy_empty))
            LazyColumn(contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(reads, key = { it.id }) { r ->
                    Card(Modifier.fillMaxWidth().clickable { onOpenBuddy(r.id) }) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            BookCover(r.coverUrl, width = 56.dp)
                            Column {
                                Text(r.bookTitle, style = MaterialTheme.typography.titleMedium)
                                Text(pluralStringResource(R.plurals.participants_count, r.participantUids.size, r.participantUids.size))
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(onNew, Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
            Icon(Icons.Filled.Add, stringResource(R.string.new_buddy_read))
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun NewBuddyReadScreen(bookId: String?, groupId: String?, onBack: () -> Unit, onCreated: (String) -> Unit) {
    val vm: NewBuddyReadViewModel = viewModel(key = "newbuddy_$groupId", factory = viewModelFactory { initializer { NewBuddyReadViewModel(groupId) } })
    val ui by vm.ui.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    var book by remember { mutableStateOf<UserBook?>(null) }
    var invited by remember { mutableStateOf(setOf<String>()) }

    // Si venimos de la ficha de un libro, se preselecciona
    LaunchedEffect(ui.library, bookId) { if (book == null && bookId != null) book = ui.library.firstOrNull { it.bookId == bookId } }
    LaunchedEffect(state) { (state as? UiState.Success)?.let { onCreated(it.data) } }

    Column(Modifier.fillMaxSize()) {
        AppTopBar(stringResource(R.string.new_buddy_read), onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.book))
            if (ui.library.isEmpty()) Text(stringResource(R.string.library_empty))
            ChipRow(ui.library, book, { it.title.take(28) }, { book = it })
            if (ui.group != null) {
                Text(stringResource(R.string.buddy_group_info, ui.group!!.name))
            } else {
                SectionTitle(stringResource(R.string.invite_readers))
                if (ui.following.isEmpty()) Text(stringResource(R.string.invite_none))
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ui.following.forEach { f ->
                        FilterChip(f.uid in invited, { invited = if (f.uid in invited) invited - f.uid else invited + f.uid },
                            label = { Text("@${f.username}") })
                    }
                }
            }
            ErrorText(state)
            Button({ vm.create(book, invited) }, enabled = state !is UiState.Loading) { Text(stringResource(R.string.create)) }
        }
    }
}

@Composable
fun BuddyReadDetailScreen(id: String, onBack: () -> Unit) {
    val vm: BuddyReadDetailViewModel = viewModel(key = "buddy_$id", factory = viewModelFactory { initializer { BuddyReadDetailViewModel(id) } })
    val ui by vm.ui.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var pageText by remember(ui.myPage) { mutableStateOf(ui.myPage.toString()) }
    var commentText by remember { mutableStateOf("") }
    var commentPage by remember(ui.myPage) { mutableStateOf(ui.myPage.toString()) }
    val total = ui.read?.totalPages ?: 0

    Column(Modifier.fillMaxSize()) {
        AppTopBar(ui.read?.bookTitle.orEmpty(), onBack)
        // La lectura conjunta se borró o ya no participo (por ejemplo, al abrir una notificación antigua)
        val read = ui.read ?: run {
            if (!ui.loading) EmptyState(stringResource(R.string.buddy_not_found))
            return@Column
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BookCover(read.coverUrl, width = 72.dp)
                    Column {
                        Text(read.bookTitle, style = MaterialTheme.typography.titleLarge)
                        Text(pluralStringResource(R.plurals.participants_count, read.participantUids.size, read.participantUids.size))
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.progress_of_all)) }
            items(ui.progress, key = { it.uid }) { p ->
                Column {
                    Text("@${p.username} — " + stringResource(R.string.progress_pages, p.currentPage, total))
                    ProgressBar(if (total > 0) (p.currentPage.toFloat() / total).coerceIn(0f, 1f) else 0f)
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(pageText, { pageText = it }, singleLine = true, modifier = Modifier.weight(1f),
                        label = { Text(stringResource(R.string.my_page)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    Button({ vm.setProgress(pageText.toIntOrNull() ?: 0) }) { Text(stringResource(R.string.save)) }
                }
                ErrorText(error)
            }
            item { SectionTitle(stringResource(R.string.comments)) }
            item { Text(stringResource(R.string.spoiler_protection), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(ui.comments, key = { it.comment.id }) { cv ->
                val c = cv.comment
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                    containerColor = if (cv.visible) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("@${c.username} · " + stringResource(R.string.page_n, c.page), style = MaterialTheme.typography.labelLarge)
                        if (cv.visible) Text(c.text) else Text(stringResource(R.string.comment_locked, c.page))
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(commentPage, { commentPage = it }, singleLine = true,
                        label = { Text(stringResource(R.string.comment_page)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(commentText, { commentText = it }, modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.write_comment)) })
                    Button({ vm.comment(commentPage.toIntOrNull() ?: ui.myPage, commentText); commentText = "" },
                        enabled = commentText.isNotBlank()) { Text(stringResource(R.string.send)) }
                    TextButton({ vm.leave(); onBack() }) { Text(stringResource(R.string.leave_buddy), color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}

