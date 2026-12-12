package com.example.parcial2.ui.screens.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RecuperarPasswordViewModelTest {

    private lateinit var viewModel: RecuperarPasswordViewModel

    @Before
    fun preparar() {
        viewModel = RecuperarPasswordViewModel()
    }

    @Test
    fun `al inicio esta en paso solicitar codigo y el boton esta bloqueado`() {
        val estado = viewModel.uiState.value
        assertEquals(PasoRecuperacion.SOLICITAR_CODIGO, estado.paso)
        assertFalse(estado.puedeSolicitarCodigo)
    }

    @Test
    fun `correo invalido muestra error y no avanza de paso`() {
        viewModel.onEmailChange("usuario@gmail.com")
        viewModel.solicitarCodigo()

        val estado = viewModel.uiState.value
        assertEquals(PasoRecuperacion.SOLICITAR_CODIGO, estado.paso)
        assertEquals("Ingresa un correo válido que termine en @carabineros.cl", estado.errorEmail)
        assertFalse(estado.puedeSolicitarCodigo)
    }

    @Test
    fun `correo institucional valido avanza al paso de restablecer contrasena`() {
        viewModel.onEmailChange("  Juan.Perez@carabineros.cl  ")
        viewModel.solicitarCodigo()

        val estado = viewModel.uiState.value
        assertEquals(PasoRecuperacion.RESTABLECER_PASSWORD, estado.paso)
        assertEquals("juan.perez@carabineros.cl", estado.email)
        assertNull(estado.errorEmail)
        assertNotNull(estado.mensajeInfo)
    }

    @Test
    fun `codigo filtra caracteres no numericos y limita a 6 digitos`() {
        viewModel.onCodigoChange("12ab345678")

        assertEquals("123456", viewModel.uiState.value.codigo)
    }

    @Test
    fun `restablecer con campos invalidos muestra errores y no completa`() {
        viewModel.onEmailChange("juan.perez@carabineros.cl")
        viewModel.solicitarCodigo()

        viewModel.onCodigoChange("123")
        viewModel.onNuevaPasswordChange("debil")
        viewModel.onConfirmacionChange("otra")
        viewModel.restablecerPassword()

        val estado = viewModel.uiState.value
        assertEquals(PasoRecuperacion.RESTABLECER_PASSWORD, estado.paso)
        assertNotNull(estado.errorCodigo)
        assertNotNull(estado.errorNuevaPassword)
        assertNotNull(estado.errorConfirmacion)
        assertFalse(estado.puedeRestablecer)
    }

    @Test
    fun `restablecer con datos validos pasa a estado completado`() {
        viewModel.onEmailChange("juan.perez@carabineros.cl")
        viewModel.solicitarCodigo()

        viewModel.onCodigoChange("654321")
        viewModel.onNuevaPasswordChange("NuevaClave1")
        viewModel.onConfirmacionChange("NuevaClave1")
        assertTrue(viewModel.uiState.value.puedeRestablecer)

        viewModel.restablecerPassword()

        assertEquals(PasoRecuperacion.COMPLETADO, viewModel.uiState.value.paso)
    }

    @Test
    fun `volverAlPasoCorreo limpia codigo y contrasenas`() {
        viewModel.onEmailChange("juan.perez@carabineros.cl")
        viewModel.solicitarCodigo()
        viewModel.onCodigoChange("123456")
        viewModel.onNuevaPasswordChange("NuevaClave1")
        viewModel.onConfirmacionChange("NuevaClave1")

        viewModel.volverAlPasoCorreo()

        val estado = viewModel.uiState.value
        assertEquals(PasoRecuperacion.SOLICITAR_CODIGO, estado.paso)
        assertEquals("juan.perez@carabineros.cl", estado.email)
        assertEquals("", estado.codigo)
        assertEquals("", estado.nuevaPassword)
        assertEquals("", estado.confirmacion)
        assertNull(estado.mensajeInfo)
    }
}
