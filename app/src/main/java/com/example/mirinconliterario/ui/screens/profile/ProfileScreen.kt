/**
 * Mi Rincón Literario
 * Fichero: ProfileScreen.kt
 * Funcionalidad: Perfil del usuario (propio o público): libros leídos/pendientes/actuales, valoración media,
 *                géneros habituales, opiniones, accesos a estadísticas, citas y colecciones, y cierre de sesión.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.repository.Session
import com.example.mirinconliterario.ui.components.AppTopBar
import com.example.mirinconliterario.ui.components.BookCover
import com.example.mirinconliterario.ui.components.LoadingBox
import com.example.mirinconliterario.ui.components.RatingBar
import com.example.mirinconliterario.ui.components.ReviewCard
import com.example.mirinconliterario.ui.components.SectionTitle

/** @param uid null = perfil propio. */
@Composable
fun ProfileScreen(
    uid: String?, onOpenBook: (String) -> Unit, onOpenStats: () -> Unit, onOpenQuotes: () -> Unit,
    onOpenCollections: () -> Unit, onBack: (() -> Unit)?, onLogout: () -> Unit, onOpenImport: () -> Unit = {}
) {
    val target = uid ?: Session.uid
    val vm: ProfileViewModel = viewModel(key = "profile_$target", factory = viewModelFactory { initializer { ProfileViewModel(target) } })
    val ui by vm.ui.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        AppTopBar(ui.user?.let { "@${it.username}" } ?: stringResource(R.string.nav_profile), onBack)
        if (ui.loading) { LoadingBox(); return@Column }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(ui.user?.displayName.orEmpty(), style = MaterialTheme.typography.headlineMedium)
                if (!ui.user?.bio.isNullOrBlank()) Text(ui.user?.bio.orEmpty())
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceAround) {
                        Counter(ui.read.toString(), stringResource(R.string.status_read))
                        Counter(ui.reading.size.toString(), stringResource(R.string.status_reading))
                        Counter(ui.toRead.toString(), stringResource(R.string.status_to_read))
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.average_rating))
                    RatingBar(ui.averageRating, size = 20.dp)
                }
                if (ui.topGenres.isNotEmpty()) {
                    Text(stringResource(R.string.usual_genres, ui.topGenres.joinToString(", ")))
                }
            }
            if (vm.isMine) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onOpenStats) { Text(stringResource(R.string.statistics)) }
                        OutlinedButton(onOpenQuotes) { Text(stringResource(R.string.quotes_notes)) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onOpenCollections) { Text(stringResource(R.string.collections)) }
                        OutlinedButton({ editing = true }) { Text(stringResource(R.string.edit_profile)) }
                    }
                    OutlinedButton(onOpenImport) { Text(stringResource(R.string.import_books)) }
                    TextButton(onLogout) { Text(stringResource(R.string.logout), color = MaterialTheme.colorScheme.error) }
                }
            } else {
                item {
                    Button(vm::toggleFollow) { Text(stringResource(if (ui.following) R.string.unfollow else R.string.follow)) }
                }
            }
            if (ui.reading.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.reading_now)) }
                items(ui.reading, key = { it.id }) { b ->
                    Row(Modifier.fillMaxWidth().clickable { onOpenBook(b.bookId) }, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BookCover(b.coverUrl, width = 48.dp)
                        Column { Text(b.title, style = MaterialTheme.typography.titleMedium); Text(b.authorNames.joinToString(", ")) }
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.opinions)) }
            if (ui.reviews.isEmpty()) item { Text(stringResource(R.string.no_reviews)) }
            items(ui.reviews, key = { it.id }) { r ->
                ReviewCard(r, Session.uid, showBookTitle = true, onLike = { vm.toggleLike(r) }, onReply = { vm.reply(r, it) },
                    repliesProvider = vm::repliesOf, onOpenBook = onOpenBook)
            }
        }
    }

    if (editing) {
        var name by remember { mutableStateOf(ui.user?.displayName.orEmpty()) }
        var bio by remember { mutableStateOf(ui.user?.bio.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(stringResource(R.string.edit_profile)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, singleLine = true, label = { Text(stringResource(R.string.display_name)) })
                    OutlinedTextField(bio, { bio = it }, minLines = 3, label = { Text(stringResource(R.string.bio)) })
                }
            },
            confirmButton = { TextButton({ vm.saveProfile(name, bio); editing = false }) { Text(stringResource(R.string.save)) } },
            dismissButton = { TextButton({ editing = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@Composable
private fun Counter(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
