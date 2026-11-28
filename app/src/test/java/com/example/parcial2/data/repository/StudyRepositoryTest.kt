package com.example.parcial2.data.repository

import com.example.parcial2.data.local.dao.StudyDao
import com.example.parcial2.data.remote.BackendApiService
import com.example.parcial2.domain.model.Curso
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
