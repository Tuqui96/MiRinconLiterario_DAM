/**
 * Mi Rincón Literario
 * Fichero: GroupScreens.kt
 * Funcionalidad: Pantallas de grupos y clubes de lectura: lista y creación, y detalle con miembros (rol de
 *                administradora), próximas lecturas, lecturas conjuntas del grupo y conversación.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.groups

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.UserBook
import com.example.mirinconliterario.data.repository.Session
import com.example.mirinconliterario.ui.components.AppTopBar
import com.example.mirinconliterario.ui.components.BookCover
import com.example.mirinconliterario.ui.components.ChipRow
import com.example.mirinconliterario.ui.components.DatePickerDialogSimple
import com.example.mirinconliterario.ui.components.EmptyState
import com.example.mirinconliterario.ui.components.SectionTitle
import com.example.mirinconliterario.util.toDateString

@Composable
fun GroupsScreen(onBack: () -> Unit, onOpenGroup: (String) -> Unit, vm: GroupsViewModel = viewModel()) {
    val groups by vm.groups.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            AppTopBar(stringResource(R.string.groups), onBack)
            if (groups.isEmpty()) EmptyState(stringResource(R.string.groups_empty))
            LazyColumn(contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(groups, key = { it.id }) { g ->
                    Card(Modifier.fillMaxWidth().clickable { onOpenGroup(g.id) }) {
                        Column(Modifier.padding(12.dp)) {
                            Text(g.name, style = MaterialTheme.typography.titleMedium)
                            if (g.description.isNotBlank()) Text(g.description, maxLines = 2)
                            Text(pluralStringResource(R.plurals.members_count, g.memberUids.size, g.memberUids.size), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        FloatingActionButton({ creating = true }, Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
            Icon(Icons.Filled.Add, stringResource(R.string.new_group))
        }
    }
    if (creating) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var priv by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text(stringResource(R.string.new_group)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, singleLine = true, label = { Text(stringResource(R.string.name)) })
                    OutlinedTextField(desc, { desc = it }, label = { Text(stringResource(R.string.description)) })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(priv, { priv = it }); Text(stringResource(R.string.private_group))
                    }
                }
            },
            confirmButton = { TextButton({ vm.create(name, desc, priv); creating = false }) { Text(stringResource(R.string.create)) } },
            dismissButton = { TextButton({ creating = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@Composable
fun GroupDetailScreen(
    id: String, onBack: () -> Unit, onOpenBuddy: (String) -> Unit, onNewBuddy: () -> Unit, onOpenBook: (String) -> Unit
) {
    val vm: GroupDetailViewModel = viewModel(key = "group_$id", factory = viewModelFactory { initializer { GroupDetailViewModel(id) } })
    val ui by vm.ui.collectAsStateWithLifecycle()
    val results by vm.searchResults.collectAsStateWithLifecycle()
    var dialog by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var pickedBook by remember { mutableStateOf<UserBook?>(null) }
    var pickedDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var pickingDate by remember { mutableStateOf(false) }
    val group = ui.group

    // Si me expulsan o salgo del grupo, vuelvo atrás
    val removed = group != null && Session.uid !in group.memberUids
    androidx.compose.runtime.LaunchedEffect(removed) { if (removed) onBack() }
    if (removed) return

    Column(Modifier.fillMaxSize()) {
        AppTopBar(group?.name.orEmpty(), onBack)
        // El grupo se borró o ya no soy miembro (por ejemplo, al abrir una notificación antigua)
        if (group == null) {
            if (!ui.loading) EmptyState(stringResource(R.string.group_not_found))
            return@Column
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (group.description.isNotBlank()) item { Text(group.description) }

            item { SectionTitle(stringResource(R.string.members)) }
            items(ui.members, key = { "m" + it.uid }) { m ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("@${m.username}" + if (m.uid == group.ownerUid) " · " + stringResource(R.string.admin) else "",
                        Modifier.weight(1f))
                    if (ui.isOwner && m.uid != group.ownerUid) {
                        IconButton({ vm.expel(m.uid) }) { Icon(Icons.Filled.Close, stringResource(R.string.expel)) }
                    }
                }
            }
            if (ui.isOwner) item { OutlinedButton({ dialog = "invite" }) { Text(stringResource(R.string.invite_member)) } }

            item { SectionTitle(stringResource(R.string.upcoming_reads)) }
            if (ui.upcoming.isEmpty()) item { Text(stringResource(R.string.upcoming_empty)) }
            items(ui.upcoming, key = { "u" + it.id }) { u ->
                Row(Modifier.fillMaxWidth().clickable { onOpenBook(u.bookId) }, verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BookCover(u.coverUrl, width = 40.dp)
                    Column(Modifier.weight(1f)) { Text(u.bookTitle); Text(u.date.toDateString()) }
                    if (ui.isOwner) IconButton({ vm.removeUpcoming(u) }) { Icon(Icons.Filled.Close, stringResource(R.string.remove)) }
                }
            }
            if (ui.isOwner) item { OutlinedButton({ dialog = "upcoming" }) { Text(stringResource(R.string.add_upcoming)) } }

            item { SectionTitle(stringResource(R.string.group_buddy_reads)) }
            items(ui.buddyReads, key = { "b" + it.id }) { b ->
                TextButton({ onOpenBuddy(b.id) }) { Text(b.bookTitle) }
            }
            item { OutlinedButton(onNewBuddy) { Text(stringResource(R.string.new_buddy_read)) } }

            item { SectionTitle(stringResource(R.string.conversation)) }
            items(ui.messages, key = { "c" + it.id }) { m ->
                Text("@${m.username}: ${m.text}")
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(message, { message = it }, singleLine = true, modifier = Modifier.weight(1f),
                        label = { Text(stringResource(R.string.write_message)) })
                    IconButton({ vm.send(message); message = "" }, enabled = message.isNotBlank()) {
                        Icon(Icons.Filled.Send, stringResource(R.string.send))
                    }
                }
            }
            item {
                if (ui.isOwner) {
                    TextButton({ dialog = "delete" }) { Text(stringResource(R.string.delete_group), color = MaterialTheme.colorScheme.error) }
                } else {
                    TextButton({ vm.leave() }) { Text(stringResource(R.string.leave_group), color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }

    when (dialog) {
        "invite" -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(stringResource(R.string.invite_member)) },
            text = {
                Column {
                    OutlinedTextField(query, { query = it }, singleLine = true, label = { Text(stringResource(R.string.search_users)) },
                        trailingIcon = { IconButton({ vm.searchUsers(query) }) { Icon(Icons.Filled.Search, null) } })
                    results.forEach { u -> TextButton({ vm.invite(u) }) { Text("@${u.username}") } }
                }
            },
            confirmButton = { TextButton({ dialog = null }) { Text(stringResource(R.string.close)) } }
        )
        "upcoming" -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(stringResource(R.string.add_upcoming)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChipRow(ui.library, pickedBook, { it.title.take(24) }, { pickedBook = it })
                    OutlinedButton({ pickingDate = true }) { Text(pickedDate.toDateString()) }
                }
            },
            confirmButton = {
                TextButton({ pickedBook?.let { vm.addUpcoming(it, pickedDate) }; dialog = null }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton({ dialog = null }) { Text(stringResource(R.string.cancel)) } }
        )
        "delete" -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(stringResource(R.string.delete_group)) }, text = { Text(stringResource(R.string.delete_group_confirm)) },
            confirmButton = { TextButton({ vm.deleteGroup(); dialog = null; onBack() }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton({ dialog = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
    if (pickingDate) DatePickerDialogSimple(pickedDate, { pickingDate = false }) { pickedDate = it }
}

