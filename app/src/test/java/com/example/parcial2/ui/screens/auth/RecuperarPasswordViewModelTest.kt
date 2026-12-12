package com.example.parcial2.ui.screens.auth

import com.example.parcial2.data.remote.dto.ResetPasswordResponseDto
import com.example.parcial2.data.repository.UserRepository
import com.example.parcial2.fakes.FakeBackendApi
import com.example.parcial2.fakes.crearErrorHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class RecuperarPasswordViewModelTest {

    private lateinit var api: FakeBackendApi
    private lateinit var viewModel: RecuperarPasswordViewModel

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        api = FakeBackendApi()
        viewModel = RecuperarPasswordViewModel(UserRepository(api))
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `al inicio esta en formulario y el boton esta bloqueado`() {
        val estado = viewModel.uiState.value
        assertEquals(PasoRecuperacion.FORMULARIO, estado.paso)
        assertFalse(estado.puedeEnviar)
    }

    @Test
    fun `campos invalidos muestran errores locales y no llaman al servidor`() {
        viewModel.onEmailChange("usuario@gmail.com")
        viewModel.onNuevaPasswordChange("debil")
        viewModel.onConfirmacionChange("distinta")

        viewModel.restablecerPassword()

        val estado = viewModel.uiState.value
        assertEquals(PasoRecuperacion.FORMULARIO, estado.paso)
        assertNotNull(estado.errorEmail)
        assertNotNull(estado.errorNuevaPassword)
        assertNotNull(estado.errorConfirmacion)
        assertFalse(estado.puedeEnviar)
        assertEquals(0, api.llamadasResetPassword)
    }

    @Test
    fun `restablecer exitoso envia email normalizado y pasa a estado completado`() = runTest {
        var emailEnviado = ""
        var passwordEnviada = ""
        api.onResetPassword = { req ->
            emailEnviado = req.email
            passwordEnviada = req.newPassword
            ResetPasswordResponseDto("Contraseña actualizada correctamente")
        }

        viewModel.onEmailChange("  Juan.Perez@carabineros.cl  ")
        viewModel.onNuevaPasswordChange("NuevaClave1")
        viewModel.onConfirmacionChange("NuevaClave1")
        assertTrue(viewModel.uiState.value.puedeEnviar)

        viewModel.restablecerPassword()

        val estadoFinal = viewModel.uiState.first { !it.cargando }
        assertEquals("juan.perez@carabineros.cl", emailEnviado)
        assertEquals("NuevaClave1", passwordEnviada)
        assertEquals(1, api.llamadasResetPassword)
        assertEquals(PasoRecuperacion.COMPLETADO, estadoFinal.paso)
        assertEquals("Contraseña actualizada correctamente", estadoFinal.mensajeExito)
        assertNull(estadoFinal.errorGeneral)
    }

    @Test
    fun `error 404 del backend muestra mensaje de usuario no encontrado`() = runTest {
        api.onResetPassword = {
            throw crearErrorHttp(
                404,
                """{"error":"No existe un usuario registrado con ese correo electrónico"}"""
            )
        }

        viewModel.onEmailChange("noexiste@carabineros.cl")
        viewModel.onNuevaPasswordChange("NuevaClave1")
        viewModel.onConfirmacionChange("NuevaClave1")

        viewModel.restablecerPassword()

        val estadoFinal = viewModel.uiState.first { !it.cargando }
        assertEquals(PasoRecuperacion.FORMULARIO, estadoFinal.paso)
        assertEquals(
            "No existe un usuario registrado con ese correo electrónico",
            estadoFinal.errorGeneral
        )
    }

    @Test
    fun `error de red muestra mensaje amigable y no completa`() = runTest {
        api.onResetPassword = { throw IOException("timeout") }

        viewModel.onEmailChange("juan.perez@carabineros.cl")
        viewModel.onNuevaPasswordChange("NuevaClave1")
        viewModel.onConfirmacionChange("NuevaClave1")

        viewModel.restablecerPassword()

        val estadoFinal = viewModel.uiState.first { !it.cargando }
        assertEquals(PasoRecuperacion.FORMULARIO, estadoFinal.paso)
        assertTrue(estadoFinal.errorGeneral?.contains("Sin conexión") == true)
    }

    @Test
    fun `sin internet no llama a la API y muestra mensaje claro`() = runTest {
        val vmOffline = RecuperarPasswordViewModel(
            UserRepository(api = api, hayInternet = { false })
        )

        vmOffline.onEmailChange("juan.perez@carabineros.cl")
        vmOffline.onNuevaPasswordChange("NuevaClave1")
        vmOffline.onConfirmacionChange("NuevaClave1")

        vmOffline.restablecerPassword()

        val estadoFinal = vmOffline.uiState.first { !it.cargando }
        assertEquals(0, api.llamadasResetPassword)
        assertEquals(PasoRecuperacion.FORMULARIO, estadoFinal.paso)
        assertTrue(estadoFinal.errorGeneral?.contains("conexión a internet") == true)
    }
}
