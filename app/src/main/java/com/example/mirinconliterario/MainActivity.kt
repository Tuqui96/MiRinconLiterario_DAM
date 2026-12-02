/**
 * Mi Rincón Literario
 * Fichero: MainActivity.kt
 * Funcionalidad: Actividad única de la app (Compose). Carga el tema y el grafo de navegación.
 *                Si Firebase no está configurado (falta google-services.json) muestra un aviso en vez de cerrarse.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.mirinconliterario.ui.navigation.AppNavGraph
import com.example.mirinconliterario.ui.theme.MiRinconLiterarioTheme
import com.google.firebase.FirebaseApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Firebase se inicializa solo si existe google-services.json
        val firebaseReady = FirebaseApp.getApps(this).isNotEmpty() || FirebaseApp.initializeApp(this) != null
        setContent {
            MiRinconLiterarioTheme {
                Surface(Modifier.fillMaxSize()) {
                    if (firebaseReady) AppNavGraph()
                    else Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.firebase_missing))
                    }
                }
            }
        }
    }
}
