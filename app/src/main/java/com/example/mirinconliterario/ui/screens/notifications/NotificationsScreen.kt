/**
 * Mi Rincón Literario
 * Fichero: NotificationsScreen.kt
 * Funcionalidad: Pantalla de notificaciones (invitaciones, interacciones y actividad de grupo) con marcado como leídas.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.notifications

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mirinconliterario.R
import com.example.mirinconliterario.data.model.AppNotification
import com.example.mirinconliterario.data.repository.Graph
import com.example.mirinconliterario.data.repository.Session
import com.example.mirinconliterario.ui.components.AppTopBar
import com.example.mirinconliterario.ui.components.EmptyState
import com.example.mirinconliterario.util.NotificationHelper
import com.example.mirinconliterario.util.toDateString
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotificationsViewModel : ViewModel() {
    private val repo = Graph.notificationRepository
    private val uid = Session.uid

    val notifications: StateFlow<List<AppNotification>> = repo.observe(uid)
        .map { it.sortedByDescending { n -> n.createdAt } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun open(n: AppNotification) { viewModelScope.launch { runCatching { repo.markRead(uid, n.id) } } }
    fun delete(n: AppNotification) { viewModelScope.launch { runCatching { repo.delete(uid, n.id) } } }
    fun markAll() {
        viewModelScope.launch { runCatching { repo.markAllRead(uid, notifications.value.filter { !it.read }.map { it.id }) } }
    }
}

@Composable
fun NotificationsScreen(onBack: () -> Unit, onOpen: (AppNotification) -> Unit, vm: NotificationsViewModel = viewModel()) {
    val list by vm.notifications.collectAsStateWithLifecycle()
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        AppTopBar(stringResource(R.string.notifications), onBack, actions = {
            IconButton(vm::markAll) { Icon(Icons.Filled.DoneAll, stringResource(R.string.mark_all_read)) }
        })
        if (list.isEmpty()) EmptyState(stringResource(R.string.notifications_empty))
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.id }) { n ->
                Card(
                    Modifier.fillMaxWidth().clickable { vm.open(n); onOpen(n) },
                    colors = CardDefaults.cardColors(containerColor =
                        if (n.read) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(NotificationHelper.message(context, n), fontWeight = if (n.read) FontWeight.Normal else FontWeight.Bold)
                            Text(n.createdAt.toDateString(), style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton({ vm.delete(n) }) { Icon(Icons.Filled.Close, stringResource(R.string.delete)) }
                    }
                }
            }
        }
    }
}
