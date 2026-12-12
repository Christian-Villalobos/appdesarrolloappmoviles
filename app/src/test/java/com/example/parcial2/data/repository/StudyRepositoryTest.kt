package com.example.parcial2.data.repository

import com.example.parcial2.data.local.dao.StudyDao
import com.example.parcial2.data.remote.BackendApiService
import com.example.parcial2.data.remote.dto.GuardarResultadoRequestDto
import com.example.parcial2.data.remote.dto.ResultadoQuizDto
import com.example.parcial2.domain.model.Curso
import com.example.parcial2.domain.model.HistorialItem
import com.example.parcial2.domain.model.ResultadoQuiz
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class StudyRepositoryTest {

    private val studyDao: StudyDao = mockk()
    private val api: BackendApiService = mockk()

    @Test
    fun `obtenerCursos en modo offline lee desde SQLite sin llamar a la API`() = runTest {
        val cursosLocales = listOf(Curso(1, "Derecho Penal", "Descripción local"))
        every { studyDao.obtenerCursos() } returns cursosLocales

        val repository = StudyRepository(
            studyDao = studyDao,
            api = api,
            hayInternet = { false }
        )

        val resultado = repository.obtenerCursos()

        assertTrue(resultado.isSuccess)
        assertEquals(cursosLocales, resultado.getOrNull())
        coVerify(exactly = 0) { api.obtenerCursos() }
    }

    @Test
    fun `obtenerCursos en modo offline falla si tampoco hay datos en SQLite`() = runTest {
        every { studyDao.obtenerCursos() } returns emptyList()

        val repository = StudyRepository(
            studyDao = studyDao,
            api = api,
            hayInternet = { false }
        )

        val resultado = repository.obtenerCursos()

        assertTrue(resultado.isFailure)
        coVerify(exactly = 0) { api.obtenerCursos() }
    }

    @Test
    fun `migrarResultadosOffline reasigna los intentos del perfil provisional al usuario real`() = runTest {
        every { studyDao.reasignarResultados(-2, 15) } returns 3

        val repository = StudyRepository(
            studyDao = studyDao,
            api = api,
            hayInternet = { true }
        )

        val resultado = repository.migrarResultadosOffline(-2, 15)

        assertTrue(resultado.isSuccess)
        assertEquals(3, resultado.getOrNull())
        verify(exactly = 1) { studyDao.reasignarResultados(-2, 15) }
    }

    @Test
    fun `guardarResultado sin internet guarda en SQLite sin llamar a la API`() = runTest {
        every {
            studyDao.insertarResultado(10, 1, 3, 4, any(), "Quiz 1", false)
        } returns 7L

        val repository = StudyRepository(
            studyDao = studyDao,
            api = api,
            hayInternet = { false },
            tieneSesionRemota = { true }
        )

        val resultado = repository.guardarResultado(10, 1, 3, 4, "Quiz 1")

        assertTrue(resultado.isSuccess)
        assertEquals(7, resultado.getOrNull()?.id)
        coVerify(exactly = 0) { api.guardarResultado(any()) }
        verify(exactly = 0) { studyDao.marcarResultadoSincronizado(any()) }
    }

    @Test
    fun `guardarResultado con internet sube al backend y marca sincronizado en SQLite`() = runTest {
        every {
            studyDao.insertarResultado(10, 1, 3, 4, any(), "Quiz 1", false)
        } returns 9L
        coEvery { api.guardarResultado(any()) } returns ResultadoQuizDto(
            id = 100,
            usuarioId = 10,
            quizId = 1,
            tituloQuiz = "Quiz 1",
            aciertos = 3,
            totalPreguntas = 4,
            porcentaje = 75,
            fecha = 1700000000000L
        )
        every { studyDao.marcarResultadoSincronizado(9) } returns 1

        val repository = StudyRepository(
            studyDao = studyDao,
            api = api,
            hayInternet = { true },
            tieneSesionRemota = { true }
        )

        val resultado = repository.guardarResultado(10, 1, 3, 4, "Quiz 1")

        assertTrue(resultado.isSuccess)
        coVerify(exactly = 1) { api.guardarResultado(match { it.quizId == 1 && it.aciertos == 3 && it.totalPreguntas == 4 }) }
        verify(exactly = 1) { studyDao.marcarResultadoSincronizado(9) }
    }

    @Test
    fun `sincronizarResultadosPendientes sube pendientes con su fecha original y se detiene si falla red`() = runTest {
        val pendientes = listOf(
            ResultadoQuiz(1, 10, 1, 2, 4, 1700000001000L),
            ResultadoQuiz(2, 10, 2, 4, 4, 1700000002000L)
        )
        every { studyDao.obtenerResultadosPendientes(10) } returns pendientes
        coEvery {
            api.guardarResultado(GuardarResultadoRequestDto(1, 2, 4, 1700000001000L))
        } returns ResultadoQuizDto(50, 10, 1, "Quiz 1", 2, 4, 50, 1700000001000L)
        coEvery {
            api.guardarResultado(GuardarResultadoRequestDto(2, 4, 4, 1700000002000L))
        } throws IOException("Sin red")
        every { studyDao.marcarResultadoSincronizado(1) } returns 1

        val repository = StudyRepository(
            studyDao = studyDao,
            api = api,
            hayInternet = { true },
            tieneSesionRemota = { true }
        )

        val subidos = repository.sincronizarResultadosPendientes(10)

        assertEquals(1, subidos)
        verify(exactly = 1) { studyDao.marcarResultadoSincronizado(1) }
        verify(exactly = 0) { studyDao.marcarResultadoSincronizado(2) }
    }

    @Test
    fun `obtenerHistorial online sincroniza pendientes y retorna historial remoto`() = runTest {
        every { studyDao.obtenerResultadosPendientes(10) } returns emptyList()
        coEvery { api.obtenerResultados() } returns listOf(
            ResultadoQuizDto(50, 10, 1, "Derecho Penal", 4, 4, 100, 1700000005000L)
        )

        val repository = StudyRepository(
            studyDao = studyDao,
            api = api,
            hayInternet = { true },
            tieneSesionRemota = { true }
        )

        val resultado = repository.obtenerHistorial(10)

        assertTrue(resultado.isSuccess)
        assertEquals(1, resultado.getOrNull()?.size)
        assertEquals("Derecho Penal", resultado.getOrNull()?.first()?.tituloQuiz)
        verify(exactly = 0) { studyDao.obtenerHistorial(any()) }
    }

    @Test
    fun `obtenerHistorial sin internet lee el respaldo local de SQLite`() = runTest {
        val local = listOf(
            HistorialItem(ResultadoQuiz(1, 10, 1, 3, 4, 1700000001000L), "Quiz local")
        )
        every { studyDao.obtenerHistorial(10) } returns local

        val repository = StudyRepository(
            studyDao = studyDao,
            api = api,
            hayInternet = { false },
            tieneSesionRemota = { true }
        )

        val resultado = repository.obtenerHistorial(10)

        assertTrue(resultado.isSuccess)
        assertEquals(local, resultado.getOrNull())
        coVerify(exactly = 0) { api.obtenerResultados() }
    }
}
