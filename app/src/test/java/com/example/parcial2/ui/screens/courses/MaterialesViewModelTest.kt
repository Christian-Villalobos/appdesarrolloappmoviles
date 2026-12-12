package com.example.parcial2.ui.screens.courses

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import com.example.parcial2.data.repository.ArchivoRepository
import com.example.parcial2.domain.model.Archivo
import io.mockk.coEvery
import io.mockk.every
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
class MaterialesViewModelTest {

    private lateinit var repository: ArchivoRepository
    private val archivoEjemplo = Archivo(1, 10, "guia.pdf", "/tmp/guia.pdf", 2048L, 1000L)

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
    fun `al iniciar carga la lista de archivos de la unidad`() = runTest {
        coEvery { repository.listarPorUnidad(10) } returns listOf(archivoEjemplo)

        val vm = MaterialesViewModel(unidadId = 10, archivoRepository = repository)

        assertFalse(vm.uiState.value.cargando)
        assertEquals(1, vm.uiState.value.archivos.size)
        assertEquals("guia.pdf", vm.uiState.value.archivos.first().nombre)
    }

    @Test
    fun `subirArchivo exitoso actualiza lista y muestra mensaje`() = runTest {
        coEvery { repository.listarPorUnidad(10) } returnsMany listOf(
            emptyList(),
            listOf(archivoEjemplo)
        )
        val uri = mockk<Uri>()
        val cursor = mockk<Cursor>(relaxed = true)
        every { cursor.moveToFirst() } returns true
        every { cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME) } returns 0
        every { cursor.getColumnIndex(OpenableColumns.SIZE) } returns 1
        every { cursor.getString(0) } returns "guia.pdf"
        every { cursor.getLong(1) } returns 2048L

        val resolver = mockk<ContentResolver>()
        every { resolver.query(uri, null, null, null, null) } returns cursor
        val context = mockk<Context>()
        every { context.contentResolver } returns resolver

        coEvery { repository.subir(10, uri, "guia.pdf", 2048L) } returns Result.success(archivoEjemplo)

        val vm = MaterialesViewModel(10, repository)
        vm.subirArchivo(context, uri)

        assertFalse(vm.uiState.value.cargando)
        assertEquals(1, vm.uiState.value.archivos.size)
        assertEquals("Archivo subido correctamente", vm.uiState.value.mensaje)
    }

    @Test
    fun `descargarArchivo exitoso y fallido actualizan mensaje`() = runTest {
        coEvery { repository.listarPorUnidad(10) } returns listOf(archivoEjemplo)
        val uriDestino = mockk<Uri>()
        coEvery { repository.bajar(archivoEjemplo, uriDestino) } returnsMany listOf(
            Result.success(Unit),
            Result.failure(Exception("Sin espacio"))
        )

        val vm = MaterialesViewModel(10, repository)

        vm.descargarArchivo(archivoEjemplo, uriDestino)
        assertEquals("Archivo guardado exitosamente", vm.uiState.value.mensaje)

        vm.mensajeConsumido()
        assertNull(vm.uiState.value.mensaje)

        vm.descargarArchivo(archivoEjemplo, uriDestino)
        assertEquals("Sin espacio", vm.uiState.value.mensaje)
    }

    @Test
    fun `borrarArchivo exitoso recarga lista y muestra confirmacion`() = runTest {
        coEvery { repository.listarPorUnidad(10) } returnsMany listOf(
            listOf(archivoEjemplo),
            emptyList()
        )
        coEvery { repository.borrar(archivoEjemplo) } returns Result.success(Unit)

        val vm = MaterialesViewModel(10, repository)
        vm.borrarArchivo(archivoEjemplo)

        assertFalse(vm.uiState.value.cargando)
        assertEquals(0, vm.uiState.value.archivos.size)
        assertEquals("Archivo eliminado", vm.uiState.value.mensaje)
    }

    @Test
    fun `borrarArchivo fallido muestra error`() = runTest {
        coEvery { repository.listarPorUnidad(10) } returns listOf(archivoEjemplo)
        coEvery { repository.borrar(archivoEjemplo) } returns Result.failure(Exception("No se pudo eliminar"))

        val vm = MaterialesViewModel(10, repository)
        vm.borrarArchivo(archivoEjemplo)

        assertEquals("No se pudo eliminar", vm.uiState.value.mensaje)
    }
}
