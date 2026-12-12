package com.example.parcial2.ui.screens.courses

import com.example.parcial2.data.repository.StudyRepository
import com.example.parcial2.domain.model.Curso
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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

@OptIn(ExperimentalCoroutinesApi::class)
class CursosViewModelTest {

    private lateinit var repository: StudyRepository

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = mockk()
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `al iniciar carga los cursos exitosamente`() = runTest {
        val lista = listOf(Curso(1, "Derecho Penal", "Conceptos básicos"))
        coEvery { repository.obtenerCursos() } returns Result.success(lista)

        val vm = CursosViewModel(repository)

        val estado = vm.uiState.value
        assertFalse(estado.cargando)
        assertNull(estado.error)
        assertEquals(lista, estado.cursos)
    }

    @Test
    fun `si falla la carga muestra error y permite reintentar`() = runTest {
        coEvery { repository.obtenerCursos() } returnsMany listOf(
            Result.failure(Exception("Error de red")),
            Result.success(listOf(Curso(2, "Procedimiento Policial", "Detalle")))
        )

        val vm = CursosViewModel(repository)
        assertEquals("Error de red", vm.uiState.value.error)

        vm.cargarCursos()

        assertNull(vm.uiState.value.error)
        assertEquals(1, vm.uiState.value.cursos.size)
        assertEquals(2, vm.uiState.value.cursos.first().id)
    }

    @Test
    fun `recarga cursos automaticamente cuando se recupera internet`() = runTest {
        val conectado = MutableStateFlow(false)
        coEvery { repository.obtenerCursos() } returnsMany listOf(
            Result.success(listOf(Curso(1, "Local", "SQLite"))),
            Result.success(listOf(Curso(1, "Local", "SQLite"), Curso(2, "Remoto", "Render")))
        )

        val vm = CursosViewModel(repository, estaConectado = conectado)
        assertEquals(1, vm.uiState.value.cursos.size)

        conectado.value = true

        assertEquals(2, vm.uiState.value.cursos.size)
        coVerify(exactly = 2) { repository.obtenerCursos() }
    }

    @Test
    fun `crearCurso agrega el curso a la lista y muestra mensaje`() = runTest {
        val inicial = Curso(1, "Derecho Penal", "Base")
        val nuevo = Curso(2, "Tránsito", "Normativa vial")
        coEvery { repository.obtenerCursos() } returns Result.success(listOf(inicial))
        coEvery { repository.crearCurso("Tránsito", "Normativa vial") } returns Result.success(nuevo)

        val vm = CursosViewModel(repository)
        var callbackEjecutado = false
        vm.crearCurso("Tránsito", "Normativa vial") { callbackEjecutado = true }

        assertEquals(2, vm.uiState.value.cursos.size)
        assertEquals(true, callbackEjecutado)
        assertEquals("Curso \"Tránsito\" creado correctamente.", vm.uiState.value.mensaje)
    }

    @Test
    fun `actualizarCurso reemplaza el curso en la lista`() = runTest {
        val original = Curso(1, "Original", "Desc")
        val editado = Curso(1, "Editado", "Desc nueva")
        coEvery { repository.obtenerCursos() } returns Result.success(listOf(original))
        coEvery { repository.actualizarCurso(1, "Editado", "Desc nueva") } returns Result.success(editado)

        val vm = CursosViewModel(repository)
        vm.actualizarCurso(1, "Editado", "Desc nueva")

        assertEquals("Editado", vm.uiState.value.cursos.first().nombre)
        assertEquals("Curso actualizado correctamente.", vm.uiState.value.mensaje)
    }

    @Test
    fun `eliminarCurso quita el curso o muestra error 409`() = runTest {
        val c1 = Curso(1, "Con unidades", "Desc")
        val c2 = Curso(2, "Vacío", "Desc")
        coEvery { repository.obtenerCursos() } returns Result.success(listOf(c1, c2))
        coEvery { repository.eliminarCurso(2) } returns Result.success(Unit)
        coEvery { repository.eliminarCurso(1) } returns Result.failure(
            Exception("No se puede eliminar un curso que tiene unidades asociadas.")
        )

        val vm = CursosViewModel(repository)

        vm.eliminarCurso(2)
        assertEquals(1, vm.uiState.value.cursos.size)
        assertEquals("Curso eliminado correctamente.", vm.uiState.value.mensaje)

        vm.mensajeConsumido()
        assertNull(vm.uiState.value.mensaje)

        vm.eliminarCurso(1)
        assertEquals(1, vm.uiState.value.cursos.size)
        assertEquals("No se puede eliminar un curso que tiene unidades asociadas.", vm.uiState.value.mensaje)
    }
}
