/**
 * Mi Rincón Literario
 * Fichero: AuthViewModelTest.kt
 * Funcionalidad: Tests unitarios del AuthViewModel con un repositorio falso (sin Firebase).
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario

import com.example.mirinconliterario.data.repository.AuthApi
import com.example.mirinconliterario.ui.screens.auth.AuthViewModel
import com.example.mirinconliterario.util.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private class FakeAuth(var fail: Boolean = false) : AuthApi {
        var logins = 0
        override suspend fun login(email: String, password: String) { logins++; if (fail) error("fallo") }
        override suspend fun register(email: String, password: String, username: String, displayName: String) {}
        override suspend fun sendPasswordReset(email: String) {}
    }

    @Before fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun login_withInvalidEmail_showsErrorAndDoesNotCallRepository() {
        val fake = FakeAuth()
        val vm = AuthViewModel(fake)
        vm.login("no-es-correo", "123456")
        assertEquals(UiState.Error(R.string.err_email_invalid), vm.state.value)
        assertEquals(0, fake.logins)
    }

    @Test
    fun login_withValidData_succeeds() {
        val fake = FakeAuth()
        val vm = AuthViewModel(fake)
        vm.login("marta@correo.es", "123456")
        assertTrue(vm.state.value is UiState.Success)
        assertEquals(1, fake.logins)
    }

    @Test
    fun login_whenRepositoryFails_showsGenericError() {
        val vm = AuthViewModel(FakeAuth(fail = true))
        vm.login("marta@correo.es", "123456")
        assertEquals(UiState.Error(R.string.err_generic), vm.state.value)
    }

    @Test
    fun register_validatesPasswordsAndUsername() {
        val vm = AuthViewModel(FakeAuth())
        vm.register("marta@correo.es", "123456", "654321", "marta", "Marta")
        assertEquals(UiState.Error(R.string.err_passwords_differ), vm.state.value)
        vm.register("marta@correo.es", "123456", "123456", "M", "Marta")
        assertEquals(UiState.Error(R.string.err_username_invalid), vm.state.value)
        vm.register("marta@correo.es", "123456", "123456", "marta", "Marta")
        assertTrue(vm.state.value is UiState.Success)
    }
}
