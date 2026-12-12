package com.example.parcial2.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Gestiona el almacenamiento interno privado de la foto de perfil por usuario
 * en context.filesDir/avatares/avatar_<usuarioId>.jpg.
 */
class AvatarStorage(private val context: Context) {

    companion object {
        private const val MAX_LADO_PX = 512
        private const val CALIDAD_JPEG = 85
    }

    private val carpetaAvatares: File by lazy {
        File(context.filesDir, "avatares").apply {
            if (!exists()) mkdirs()
        }
    }

    private fun archivoDe(usuarioId: Int): File =
        File(carpetaAvatares, "avatar_$usuarioId.jpg")

    suspend fun cargar(usuarioId: Int): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val archivo = archivoDe(usuarioId)
            if (!archivo.exists()) return@withContext null
            BitmapFactory.decodeFile(archivo.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun guardarBitmap(usuarioId: Int, bitmap: Bitmap): Result<Bitmap> =
        withContext(Dispatchers.IO) {
            try {
                val escalado = redimensionarSiEsNecesario(bitmap)
                val destino = archivoDe(usuarioId)
                FileOutputStream(destino).use { salida ->
                    escalado.compress(Bitmap.CompressFormat.JPEG, CALIDAD_JPEG, salida)
                }
                Result.success(escalado)
            } catch (e: Exception) {
                Result.failure(Exception("No se pudo guardar la foto de perfil: ${e.message}"))
            }
        }

    suspend fun guardarDesdeUri(usuarioId: Int, uri: Uri): Result<Bitmap> =
        withContext(Dispatchers.IO) {
            try {
                val bitmap = context.contentResolver.openInputStream(uri)?.use { entrada ->
                    BitmapFactory.decodeStream(entrada)
                } ?: return@withContext Result.failure(
                    Exception("No se pudo leer la imagen seleccionada.")
                )
                guardarBitmap(usuarioId, bitmap)
            } catch (e: Exception) {
                Result.failure(Exception("Error al procesar la imagen: ${e.message}"))
            }
        }

    suspend fun eliminar(usuarioId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val archivo = archivoDe(usuarioId)
            if (archivo.exists()) {
                archivo.delete()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("No se pudo eliminar la foto: ${e.message}"))
        }
    }

    private fun redimensionarSiEsNecesario(bitmap: Bitmap): Bitmap {
        val ladoMayor = max(bitmap.width, bitmap.height)
        if (ladoMayor <= MAX_LADO_PX) return bitmap
        val escala = MAX_LADO_PX.toFloat() / ladoMayor.toFloat()
        val nuevoAncho = (bitmap.width * escala).toInt().coerceAtLeast(1)
        val nuevoAlto = (bitmap.height * escala).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, nuevoAncho, nuevoAlto, true)
    }
}
