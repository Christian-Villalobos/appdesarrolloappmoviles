package com.example.parcial2.ui.screens.auth

import com.example.parcial2.data.local.RegistroPendiente
import com.example.parcial2.data.local.RegistroPendienteStore
import com.example.parcial2.data.local.SessionManager
import com.example.parcial2.data.remote.dto.AuthResponseDto
import com.example.parcial2.data.remote.dto.UsuarioDto
import com.example.parcial2.data.repository.UserRepository
import com.example.parcial2.fakes.FakeBackendApi
import com.example.parcial2.fakes.crearErrorHttp
import kotlinx.coroutines.CompletableDeferred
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

@OptIn(ExperimentalCoroutinesApi::class)
class RegistroViewModelTest {

    private lateinit var api: FakeBackendApi
    private lateinit var viewModel: RegistroViewModel

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        api = FakeBackendApi()
        viewModel = RegistroViewModel(UserRepository(api))
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
        SessionManager.cerrarSesion()
    }

    @Test
    fun `al inicio el boton de registro esta bloqueado`() {
        assertFalse(viewModel.uiState.value.puedeEnviar)
    }

    @Test
    fun `campos invalidos muestran errores por campo y no llaman al servidor`() {
        viewModel.onNombresChange("A")
        viewModel.onApellidosChange("123")
        viewModel.onEmailChange("correo@gmail.com")
        viewModel.onPasswordChange("abc")
        viewModel.onConfirmacionChange("xyz")
        var exito = false

        viewModel.registrar { exito = true }

        val estado = viewModel.uiState.value
        assertNotNull(estado.errorNombres)
        assertNotNull(estado.errorApellidos)
        assertNotNull(estado.errorEmail)
        assertNotNull(estado.errorPassword)
        assertNotNull(estado.errorConfirmacion)
        assertFalse(estado.puedeEnviar)
        assertFalse(exito)
        assertEquals(0, api.llamadasRegister)
    }

    @Test
    fun `escribir en cada campo limpia su error y habilita el boton`() {
        viewModel.registrar { }
        assertNotNull(viewModel.uiState.value.errorNombres)

        viewModel.onNombresChange("Juan")
        viewModel.onApellidosChange("Perez")
        viewModel.onEmailChange("juan.perez@carabineros.cl")
        viewModel.onPasswordChange("Carabinero1")
        viewModel.onConfirmacionChange("Carabinero1")

        val estado = viewModel.uiState.value
        assertNull(estado.errorNombres)
        assertNull(estado.errorApellidos)
        assertNull(estado.errorEmail)
        assertNull(estado.errorPassword)
        assertNull(estado.errorConfirmacion)
        assertTrue(estado.puedeEnviar)
    }

    @Test
    fun `registro exitoso online guarda sesion y llama onExito`() = runTest {
        api.onRegister = {
            AuthResponseDto("jwt-reg", UsuarioDto(7, "Juan", "Perez", "juan.perez@carabineros.cl"))
        }
        llenarFormularioValido(viewModel)

        val completado = CompletableDeferred<Unit>()
        viewModel.registrar { completado.complete(Unit) }
        completado.await()

        assertEquals(7, SessionManager.usuarioActual.value?.id)
        assertEquals("jwt-reg", SessionManager.token)
        assertFalse(viewModel.uiState.value.cargando)
    }

    @Test
    fun `registro sin internet guarda pendiente e inicia sesion offline`() = runTest {
        val storeMemoria = object : RegistroPendienteStore {
            var guardado: RegistroPendiente? = null
            override fun guardar(registro: RegistroPendiente) { guardado = registro }
            override fun obtener(): RegistroPendiente? = guardado
            override fun limpiar() { guardado = null }
        }
        val vmOffline = RegistroViewModel(
            UserRepository(api = api, registroPendienteStore = storeMemoria, hayInternet = { false })
        )
        llenarFormularioValido(vmOffline)

        val completado = CompletableDeferred<Unit>()
        vmOffline.registrar { completado.complete(Unit) }
        completado.await()

        assertTrue(SessionManager.esSesionOffline.value)
        assertEquals(SessionManager.ID_USUARIO_OFFLINE, SessionManager.usuarioActual.value?.id)
        assertNotNull(vmOffline.uiState.value.mensajePendiente)
        assertEquals(0, api.llamadasRegister)
    }

    @Test
    fun `error 409 del backend muestra error general y no inicia sesion`() = runTest {
        api.onRegister = { throw crearErrorHttp(409, """{"error":"Correo ya registrado"}""") }
        llenarFormularioValido(viewModel)

        viewModel.registrar { }

        val estadoFinal = viewModel.uiState.first { !it.cargando }
        assertEquals("Correo ya registrado", estadoFinal.errorGeneral)
        assertNull(SessionManager.usuarioActual.value)
    }

    private fun llenarFormularioValido(vm: RegistroViewModel) {
        vm.onNombresChange("Juan")
        vm.onApellidosChange("Perez")
        vm.onEmailChange("juan.perez@carabineros.cl")
        vm.onPasswordChange("Carabinero1")
        vm.onConfirmacionChange("Carabinero1")
    }
}
