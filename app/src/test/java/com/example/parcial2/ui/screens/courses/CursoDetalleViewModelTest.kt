package com.example.parcial2.ui.screens.courses

import com.example.parcial2.data.repository.StudyRepository
import com.example.parcial2.domain.model.Curso
import com.example.parcial2.domain.model.Quiz
import com.example.parcial2.domain.model.Unidad
import com.example.parcial2.domain.model.UnidadConQuizzes
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class CursoDetalleViewModelTest {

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
    fun `al iniciar carga curso y sus unidades con quizzes`() = runTest {
        val curso = Curso(1, "Fundamentos", "Descripción")
        val unidades = listOf(
            UnidadConQuizzes(
                unidad = Unidad(10, 1, "Marco Legal"),
                quizzes = listOf(Quiz(100, 10, "Quiz 1"))
            )
        )
        coEvery { repository.obtenerDetalleCurso(1) } returns Result.success(curso to unidades)

        val vm = CursoDetalleViewModel(repository, cursoId = 1)

        val estado = vm.uiState.value
        assertFalse(estado.cargando)
        assertNull(estado.error)
        assertEquals(curso, estado.curso)
        assertEquals(1, estado.unidades.size)
        assertEquals("Quiz 1", estado.unidades.first().quizzes.first().titulo)
    }

    @Test
    fun `si falla la carga expone error y permite recargar`() = runTest {
        val curso = Curso(1, "Fundamentos", "Descripción")
        coEvery { repository.obtenerDetalleCurso(1) } returnsMany listOf(
            Result.failure(Exception("Curso no encontrado")),
            Result.success(curso to emptyList())
        )

        val vm = CursoDetalleViewModel(repository, cursoId = 1)
        assertEquals("Curso no encontrado", vm.uiState.value.error)

        vm.cargar()

        assertNull(vm.uiState.value.error)
        assertEquals(curso, vm.uiState.value.curso)
    }
}
