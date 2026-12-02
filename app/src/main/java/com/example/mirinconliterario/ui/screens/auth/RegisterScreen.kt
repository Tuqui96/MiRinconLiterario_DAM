/**
 * Mi Rincón Literario
 * Fichero: RegisterScreen.kt
 * Funcionalidad: Pantalla de registro de usuarios (crea la cuenta y el documento users/{uid}).
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.auth

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mirinconliterario.R
import com.example.mirinconliterario.ui.components.ErrorText
import com.example.mirinconliterario.util.UiState

@Composable
fun RegisterScreen(onRegistered: () -> Unit, onBack: () -> Unit, vm: AuthViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var username by rememberSaveable { mutableStateOf("") }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var repeat by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(state) { if (state is UiState.Success) { vm.reset(); onRegistered() } }

    AuthLayout(stringResource(R.string.register_title)) {
        OutlinedTextField(username, { username = it }, label = { Text(stringResource(R.string.username)) },
            supportingText = { Text(stringResource(R.string.username_hint)) }, singleLine = true,
            modifier = Modifier.fillMaxWidth())
        OutlinedTextField(displayName, { displayName = it }, label = { Text(stringResource(R.string.display_name)) },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(email, { email = it }, label = { Text(stringResource(R.string.email)) }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(password, { password = it }, label = { Text(stringResource(R.string.password)) },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(repeat, { repeat = it }, label = { Text(stringResource(R.string.password_repeat)) },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
        ErrorText(state)
        Button(onClick = { vm.register(email, password, repeat, username, displayName) },
            enabled = state !is UiState.Loading, modifier = Modifier.fillMaxWidth()) {
            if (state is UiState.Loading) CircularProgressIndicator(Modifier.padding(2.dp), strokeWidth = 2.dp)
            else Text(stringResource(R.string.register_action))
        }
        TextButton(onClick = { vm.reset(); onBack() }) { Text(stringResource(R.string.go_login)) }
    }
}
