package com.example.parcial2.ui.screens.profile

import com.example.parcial2.data.local.SessionManager
import com.example.parcial2.data.remote.dto.UsuarioDto
import com.example.parcial2.data.repository.StudyRepository
import com.example.parcial2.data.repository.UserRepository
import com.example.parcial2.domain.model.HistorialItem
import com.example.parcial2.domain.model.ResultadoQuiz
import com.example.parcial2.domain.model.Usuario
import com.example.parcial2.fakes.FakeBackendApi
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class PerfilViewModelTest {

    private lateinit var repository: StudyRepository

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = mockk()
        SessionManager.cerrarSesion()
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
        SessionManager.cerrarSesion()
    }

    @Test
    fun `cargar sin usuario en sesion no consulta repositorio`() = runTest {
        val vm = PerfilViewModel(repository)

        vm.cargar()

        coVerify(exactly = 0) { repository.obtenerHistorial(any()) }
    }

    @Test
    fun `cargar con usuario activo actualiza historial y estadisticas`() = runTest {
        SessionManager.iniciarSesion(
            Usuario(5, "Juan", "Perez", "juan.perez@carabineros.cl"),
            "token-5"
        )
        val historial = listOf(
            HistorialItem(ResultadoQuiz(1, 5, 1, 3, 4, 1000L), "Quiz 1"),
            HistorialItem(ResultadoQuiz(2, 5, 2, 4, 4, 2000L), "Quiz 2")
        )
        coEvery { repository.obtenerHistorial(5) } returns Result.success(historial)

        val vm = PerfilViewModel(repository)
        vm.cargar()

        val estado = vm.uiState.value
        assertFalse(estado.cargando)
        assertNull(estado.error)
        assertEquals(2, estado.totalIntentos)
        assertEquals(87, estado.promedio)
    }

    @Test
    fun `cargar con error del repositorio muestra el mensaje de error`() = runTest {
        SessionManager.iniciarSesion(
            Usuario(5, "Juan", "Perez", "juan.perez@carabineros.cl"),
            "token-5"
        )
        coEvery { repository.obtenerHistorial(5) } returns Result.failure(Exception("Fallo SQLite"))

        val vm = PerfilViewModel(repository)
        vm.cargar()

        assertFalse(vm.uiState.value.cargando)
        assertEquals("Fallo SQLite", vm.uiState.value.error)
    }

    @Test
    fun `actualizarPerfil exitoso actualiza SessionManager y muestra mensaje`() = runTest {
        SessionManager.iniciarSesion(
            Usuario(5, "Juan", "Perez", "juan.perez@carabineros.cl"),
            "token-5"
        )
        val fakeApi = FakeBackendApi()
        fakeApi.onActualizarUsuario = { id, req ->
            UsuarioDto(id, req.nombres, req.apellidos, req.email)
        }
        val vm = PerfilViewModel(repository, UserRepository(fakeApi))

        vm.actualizarPerfil("Juan Carlos", "Perez Soto", "juan.perez@carabineros.cl")

        val estado = vm.uiState.first { !it.guardandoPerfil }
        assertEquals("Juan Carlos", SessionManager.usuarioActual.value?.nombres)
        assertEquals("Perfil actualizado correctamente.", estado.mensaje)
    }

    @Test
    fun `eliminarCuenta exitoso cierra la sesion`() = runTest {
        SessionManager.iniciarSesion(
            Usuario(5, "Juan", "Perez", "juan.perez@carabineros.cl"),
            "token-5"
        )
        val fakeApi = FakeBackendApi()
        fakeApi.onEliminarUsuario = { Response.success(Unit) }
        val vm = PerfilViewModel(repository, UserRepository(fakeApi))

        vm.eliminarCuenta()

        vm.uiState.first { !it.guardandoPerfil }
        assertNull(SessionManager.usuarioActual.value)
    }
}
