/**
 * Mi Rincón Literario
 * Fichero: ForgotPasswordScreen.kt
 * Funcionalidad: Pantalla para recuperar la contraseña mediante correo de Firebase Auth.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.auth

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mirinconliterario.R
import com.example.mirinconliterario.ui.components.ErrorText
import com.example.mirinconliterario.util.UiState

@Composable
fun ForgotPasswordScreen(onBack: () -> Unit, vm: AuthViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var email by rememberSaveable { mutableStateOf("") }

    AuthLayout(stringResource(R.string.forgot_title)) {
        Text(stringResource(R.string.forgot_info))
        OutlinedTextField(email, { email = it }, label = { Text(stringResource(R.string.email)) }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
        ErrorText(state)
        if (state is UiState.Success) {
            Text(stringResource(R.string.forgot_sent), color = MaterialTheme.colorScheme.tertiary)
        }
        Button(onClick = { vm.sendReset(email) }, enabled = state !is UiState.Loading,
            modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.forgot_action)) }
        TextButton(onClick = { vm.reset(); onBack() }) { Text(stringResource(R.string.go_login)) }
    }
}
