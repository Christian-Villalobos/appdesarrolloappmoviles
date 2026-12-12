package com.example.parcial2.data.repository

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import com.example.parcial2.data.local.dao.ArchivoDao
import com.example.parcial2.domain.model.Archivo
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

class ArchivoRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var resolver: ContentResolver
    private lateinit var archivoDao: ArchivoDao
    private lateinit var repository: ArchivoRepository

    @Before
    fun preparar() {
        context = mockk()
        resolver = mockk()
        archivoDao = mockk()
        every { context.filesDir } returns tempFolder.root
        every { context.contentResolver } returns resolver
        repository = ArchivoRepository(context, archivoDao)
    }

    @Test
    fun `listarPorUnidad delega en archivoDao`() = runTest {
        val esperado = listOf(Archivo(1, 2, "ley.pdf", "/tmp/ley.pdf", 100L, 1000L))
        every { archivoDao.listarPorUnidad(2) } returns esperado

        val resultado = repository.listarPorUnidad(2)

        assertEquals(esperado, resultado)
    }

    @Test
    fun `subir rechaza archivos mayores a 10 MB`() = runTest {
        val uri = mockk<Uri>()
        val resultado = repository.subir(
            unidadId = 1,
            uriOrigen = uri,
            nombreOriginal = "pesado.pdf",
            tamanoBytes = ArchivoRepository.MAX_BYTES + 1
        )

        assertTrue(resultado.isFailure)
        assertTrue(resultado.exceptionOrNull()?.message?.contains("10 MB") == true)
    }

    @Test
    fun `subir copia bytes a filesDir y registra en archivoDao`() = runTest {
        val uri = mockk<Uri>()
        val contenido = "contenido de prueba".toByteArray()
        every { resolver.openInputStream(uri) } returns ByteArrayInputStream(contenido)
        every { archivoDao.insertar(any()) } returns 42L

        val resultado = repository.subir(1, uri, "resumen.txt", contenido.size.toLong())

        assertTrue(resultado.isSuccess)
        val archivo = resultado.getOrThrow()
        assertEquals(42, archivo.id)
        assertEquals("resumen.txt", archivo.nombre)
        assertTrue(File(archivo.rutaInterna).exists())
    }

    @Test
    fun `subir borra archivo fisico si falla la insercion en BD`() = runTest {
        val uri = mockk<Uri>()
        val contenido = "datos".toByteArray()
        every { resolver.openInputStream(uri) } returns ByteArrayInputStream(contenido)
        every { archivoDao.insertar(any()) } returns -1L

        val resultado = repository.subir(1, uri, "fallo.txt", contenido.size.toLong())

        assertTrue(resultado.isFailure)
        val carpeta = File(tempFolder.root, "materiales")
        assertEquals(0, carpeta.listFiles()?.size ?: 0)
    }

    @Test
    fun `bajar exporta el contenido del archivo interno al destino`() = runTest {
        val archivoFisico = File(tempFolder.root, "origen.txt").apply { writeText("hola mundo") }
        val archivo = Archivo(1, 1, "origen.txt", archivoFisico.absolutePath, 10L, 1000L)
        val uriDestino = mockk<Uri>()
        val salida = ByteArrayOutputStream()
        every { resolver.openOutputStream(uriDestino) } returns salida

        val resultado = repository.bajar(archivo, uriDestino)

        assertTrue(resultado.isSuccess)
        assertEquals("hola mundo", salida.toString())
    }

    @Test
    fun `bajar falla si el archivo fisico no existe`() = runTest {
        val archivo = Archivo(1, 1, "noexiste.txt", File(tempFolder.root, "noexiste.txt").absolutePath, 10L, 1000L)
        val resultado = repository.bajar(archivo, mockk())

        assertTrue(resultado.isFailure)
    }

    @Test
    fun `borrar elimina archivo fisico y registro en BD`() = runTest {
        val archivoFisico = File(tempFolder.root, "borrar.txt").apply { writeText("bye") }
        val archivo = Archivo(9, 1, "borrar.txt", archivoFisico.absolutePath, 3L, 1000L)
        every { archivoDao.eliminar(9) } returns true

        val resultado = repository.borrar(archivo)

        assertTrue(resultado.isSuccess)
        assertFalse(archivoFisico.exists())
        verify(exactly = 1) { archivoDao.eliminar(9) }
    }
}
