/**
 * Mi Rincón Literario
 * Fichero: LoginScreen.kt
 * Funcionalidad: Pantallas de inicio de sesión y Splash, más el contenedor común de los formularios de acceso.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.screens.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mirinconliterario.R
import com.example.mirinconliterario.ui.components.ErrorText
import com.example.mirinconliterario.util.UiState
import kotlinx.coroutines.delay

/**
 * Pantalla de bienvenida: muestra el logotipo, espera un instante y decide si hay sesión.
 * El logotipo ya incluye el nombre y el lema, así que no se repiten como texto;
 * la descripción (contentDescription) los lee TalkBack para las personas con discapacidad visual.
 */
@Composable
fun SplashScreen(hasSession: Boolean, onDone: (Boolean) -> Unit) {
    LaunchedEffect(Unit) { delay(1200); onDone(hasSession) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.logo_mi_rincon),
            contentDescription = stringResource(R.string.logo_description),
            modifier = Modifier.size(260.dp)
        )
    }
}

/** Contenedor común de las pantallas de acceso. */
@Composable
fun AuthLayout(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 32.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
        content()
    }
}

@Composable
fun LoginScreen(onLoggedIn: () -> Unit, onRegister: () -> Unit, onForgot: () -> Unit, vm: AuthViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(state) { if (state is UiState.Success) { vm.reset(); onLoggedIn() } }

    AuthLayout(stringResource(R.string.login_title)) {
        OutlinedTextField(email, { email = it }, label = { Text(stringResource(R.string.email)) },
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth())
        OutlinedTextField(password, { password = it }, label = { Text(stringResource(R.string.password)) },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
        ErrorText(state)
        Button(onClick = { vm.login(email, password) }, enabled = state !is UiState.Loading,
            modifier = Modifier.fillMaxWidth()) {
            if (state is UiState.Loading) CircularProgressIndicator(Modifier.padding(2.dp), strokeWidth = 2.dp)
            else Text(stringResource(R.string.login_action))
        }
        TextButton(onClick = onForgot) { Text(stringResource(R.string.forgot_password)) }
        TextButton(onClick = { vm.reset(); onRegister() }) { Text(stringResource(R.string.go_register)) }
    }
}
