package com.example.parcial2.data.repository

import com.example.parcial2.data.local.SessionManager
import com.example.parcial2.data.local.dao.StudyDao
import com.example.parcial2.data.remote.BackendApiService
import com.example.parcial2.data.remote.dto.CursoRequestDto
import com.example.parcial2.data.remote.dto.GuardarResultadoRequestDto
import com.example.parcial2.domain.model.Curso
import com.example.parcial2.domain.model.HistorialItem
import com.example.parcial2.domain.model.Pregunta
import com.example.parcial2.domain.model.Quiz
import com.example.parcial2.domain.model.ResultadoQuiz
import com.example.parcial2.domain.model.UnidadConQuizzes
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

class StudyRepository(
    private val studyDao: StudyDao,
    private val api: BackendApiService = BackendApiService.instancia,
    private val hayInternet: () -> Boolean = { true },
    private val tieneSesionRemota: () -> Boolean = {
        !SessionManager.esSesionOffline.value && !SessionManager.token.isNullOrBlank()
    }
) {

    private val mutexSyncResultados = Mutex()

    suspend fun obtenerCursos(): Result<List<Curso>> = ejecutarConRespaldo(
        remoto = { api.obtenerCursos().map { it.toDomain() } },
        local = { studyDao.obtenerCursos().takeIf { it.isNotEmpty() } }
    )

    suspend fun crearCurso(nombre: String, descripcion: String): Result<Curso> =
        withContext(Dispatchers.IO) {
            val nombreLimpio = nombre.trim()
            val descripcionLimpia = descripcion.trim()
            if (nombreLimpio.length < 3) {
                return@withContext Result.failure(Exception("El nombre del curso debe tener al menos 3 caracteres."))
            }
            if (descripcionLimpia.length < 5) {
                return@withContext Result.failure(Exception("La descripción debe tener al menos 5 caracteres."))
            }
            if (!hayInternet() || !tieneSesionRemota()) {
                return@withContext Result.failure(Exception("Necesitas conexión y sesión iniciada para crear cursos."))
            }
            try {
                Result.success(api.crearCurso(CursoRequestDto(nombreLimpio, descripcionLimpia)).toDomain())
            } catch (e: HttpException) {
                Result.failure(Exception(mensajeDeErrorHttp(e)))
            } catch (_: IOException) {
                Result.failure(Exception("Sin conexión con el servidor al crear el curso."))
            } catch (e: Exception) {
                Result.failure(Exception(e.message ?: "No se pudo crear el curso."))
            }
        }

    suspend fun actualizarCurso(cursoId: Int, nombre: String, descripcion: String): Result<Curso> =
        withContext(Dispatchers.IO) {
            val nombreLimpio = nombre.trim()
            val descripcionLimpia = descripcion.trim()
            if (nombreLimpio.length < 3) {
                return@withContext Result.failure(Exception("El nombre del curso debe tener al menos 3 caracteres."))
            }
            if (descripcionLimpia.length < 5) {
                return@withContext Result.failure(Exception("La descripción debe tener al menos 5 caracteres."))
            }
            if (!hayInternet() || !tieneSesionRemota()) {
                return@withContext Result.failure(Exception("Necesitas conexión y sesión iniciada para editar cursos."))
            }
            try {
                Result.success(
                    api.actualizarCurso(cursoId, CursoRequestDto(nombreLimpio, descripcionLimpia)).toDomain()
                )
            } catch (e: HttpException) {
                Result.failure(Exception(mensajeDeErrorHttp(e)))
            } catch (_: IOException) {
                Result.failure(Exception("Sin conexión con el servidor al actualizar el curso."))
            } catch (e: Exception) {
                Result.failure(Exception(e.message ?: "No se pudo actualizar el curso."))
            }
        }

    suspend fun eliminarCurso(cursoId: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!hayInternet() || !tieneSesionRemota()) {
                return@withContext Result.failure(Exception("Necesitas conexión y sesión iniciada para eliminar cursos."))
            }
            try {
                val respuesta = api.eliminarCurso(cursoId)
                if (respuesta.isSuccessful) {
                    Result.success(Unit)
                } else {
                    val cuerpo = respuesta.errorBody()?.string()
                    val msg = extraerMensajeJson(cuerpo) ?: when (respuesta.code()) {
                        404 -> "Curso no encontrado."
                        409 -> "No se puede eliminar un curso que tiene unidades asociadas."
                        else -> "No se pudo eliminar el curso (${respuesta.code()})."
                    }
                    Result.failure(Exception(msg))
                }
            } catch (e: HttpException) {
                Result.failure(Exception(mensajeDeErrorHttp(e)))
            } catch (_: IOException) {
                Result.failure(Exception("Sin conexión con el servidor al eliminar el curso."))
            } catch (e: Exception) {
                Result.failure(Exception(e.message ?: "No se pudo eliminar el curso."))
            }
        }

    private fun extraerMensajeJson(body: String?): String? {
        if (body.isNullOrBlank()) return null
        return try {
            val json = JsonParser.parseString(body).asJsonObject
            json.get("error")?.asString ?: json.get("message")?.asString
        } catch (_: Exception) {
            null
        }
    }

    private fun mensajeDeErrorHttp(e: HttpException): String {
        val body = e.response()?.errorBody()?.string()
        return extraerMensajeJson(body) ?: "Error del servidor (${e.code()})."
    }

    suspend fun obtenerDetalleCurso(cursoId: Int): Result<Pair<Curso, List<UnidadConQuizzes>>> =
        ejecutarConRespaldo(
            remoto = {
                val resp = api.obtenerCursoDetalle(cursoId)
                resp.curso.toDomain() to resp.unidades.map { it.toDomain() }
            },
            local = {
                val curso = studyDao.obtenerCurso(cursoId) ?: return@ejecutarConRespaldo null
                val unidades = studyDao.obtenerUnidades(cursoId).map { unidad ->
                    UnidadConQuizzes(unidad, studyDao.obtenerQuizzes(unidad.id))
                }
                curso to unidades
            }
        )

    suspend fun obtenerQuizConPreguntas(quizId: Int): Result<Pair<Quiz, List<Pregunta>>> =
        ejecutarConRespaldo(
            remoto = {
                val resp = api.obtenerQuizPreguntas(quizId)
                resp.quiz.toDomain() to resp.preguntas.map { it.toDomain() }
            },
            local = {
                val quiz = studyDao.obtenerQuiz(quizId) ?: return@ejecutarConRespaldo null
                quiz to studyDao.obtenerPreguntas(quizId)
            }
        )

    suspend fun guardarResultado(
        usuarioId: Int,
        quizId: Int,
        aciertos: Int,
        totalPreguntas: Int,
        tituloQuiz: String = ""
    ): Result<ResultadoQuiz> = withContext(Dispatchers.IO) {
        try {
            val fecha = System.currentTimeMillis()
            val id = studyDao.insertarResultado(
                usuarioId = usuarioId,
                quizId = quizId,
                aciertos = aciertos,
                totalPreguntas = totalPreguntas,
                fecha = fecha,
                tituloQuiz = tituloQuiz,
                sincronizado = false
            )
            if (id == -1L) {
                return@withContext Result.failure(Exception("No se pudo guardar el resultado en el dispositivo."))
            }

            // Si hay conexión y sesión autenticada en el servidor, intentamos subirlo de inmediato.
            // Si falla la red, queda guardado en SQLite como pendiente (sincronizado = 0) para reintentar luego.
            if (hayInternet() && tieneSesionRemota() && usuarioId > 0) {
                try {
                    api.guardarResultado(
                        GuardarResultadoRequestDto(
                            quizId = quizId,
                            aciertos = aciertos,
                            totalPreguntas = totalPreguntas,
                            fecha = fecha
                        )
                    )
                    studyDao.marcarResultadoSincronizado(id.toInt())
                } catch (_: Exception) {
                    // Queda pendiente en SQLite para sincronización automática al reconectar
                }
            }

            Result.success(ResultadoQuiz(id.toInt(), usuarioId, quizId, aciertos, totalPreguntas, fecha))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Error al guardar el resultado."))
        }
    }

    /**
     * Sube al backend todos los resultados locales pendientes (sincronizado = 0) del usuario indicado.
     * Devuelve la cantidad de resultados sincronizados exitosamente.
     */
    suspend fun sincronizarResultadosPendientes(usuarioId: Int): Int = mutexSyncResultados.withLock {
        withContext(Dispatchers.IO) {
            if (!hayInternet() || !tieneSesionRemota() || usuarioId <= 0) {
                return@withContext 0
            }

            val pendientes = try {
                studyDao.obtenerResultadosPendientes(usuarioId)
            } catch (_: Exception) {
                return@withContext 0
            }

            var sincronizados = 0
            for (resultado in pendientes) {
                try {
                    api.guardarResultado(
                        GuardarResultadoRequestDto(
                            quizId = resultado.quizId,
                            aciertos = resultado.aciertos,
                            totalPreguntas = resultado.totalPreguntas,
                            fecha = resultado.fecha
                        )
                    )
                    studyDao.marcarResultadoSincronizado(resultado.id)
                    sincronizados++
                } catch (_: IOException) {
                    // Se perdió la conexión en medio de la sincronización; los demás quedan pendientes
                    break
                } catch (e: HttpException) {
                    if (e.code() == 401) break
                    // Otros errores 4xx (ej. quiz borrado en servidor) se omiten para no bloquear el resto
                } catch (_: Exception) {
                    break
                }
            }
            sincronizados
        }
    }

    suspend fun obtenerHistorial(usuarioId: Int): Result<List<HistorialItem>> =
        withContext(Dispatchers.IO) {
            if (hayInternet() && tieneSesionRemota() && usuarioId > 0) {
                sincronizarResultadosPendientes(usuarioId)
                try {
                    val remoto = api.obtenerResultados().map { it.toHistorialItem() }
                    return@withContext Result.success(remoto)
                } catch (_: Exception) {
                    // Si falla la red o el servidor no responde, usamos el respaldo local de SQLite
                }
            }

            try {
                Result.success(studyDao.obtenerHistorial(usuarioId))
            } catch (e: Exception) {
                Result.failure(Exception(e.message ?: "Error al cargar el historial."))
            }
        }

    suspend fun migrarResultadosOffline(
        origenUsuarioId: Int,
        destinoUsuarioId: Int
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            Result.success(studyDao.reasignarResultados(origenUsuarioId, destinoUsuarioId))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Error al vincular resultados offline."))
        }
    }

    private suspend fun <T> ejecutarConRespaldo(
        remoto: suspend () -> T,
        local: () -> T?
    ): Result<T> = withContext(Dispatchers.IO) {
        if (!hayInternet()) {
            val respaldo = try { local() } catch (_: Exception) { null }
            return@withContext if (respaldo != null) {
                Result.success(respaldo)
            } else {
                Result.failure(Exception("Sin conexión a internet y sin respaldo local disponible."))
            }
        }

        try {
            Result.success(remoto())
        } catch (e: HttpException) {
            Result.failure(Exception(mensajeDeHttp(e)))
        } catch (_: IOException) {
            val respaldo = try { local() } catch (_: Exception) { null }
            if (respaldo != null) {
                Result.success(respaldo)
            } else {
                Result.failure(Exception("Sin conexión con el servidor. Verifica tu red o que Spring Boot esté activo."))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Error inesperado al cargar los datos."))
        }
    }

    private fun mensajeDeHttp(e: HttpException): String {
        val body = e.response()?.errorBody()?.string()
        if (!body.isNullOrBlank()) {
            try {
                val json = JsonParser.parseString(body).asJsonObject
                val msg = json.get("error")?.asString ?: json.get("message")?.asString
                if (!msg.isNullOrBlank()) return msg
            } catch (_: Exception) {
                // Si el cuerpo no es JSON válido, usamos el respaldo por código HTTP
            }
        }

        return when (e.code()) {
            401 -> "Tu sesión expiró. Inicia sesión nuevamente."
            404 -> "Contenido no encontrado en el servidor."
            in 500..599 -> "Error interno en el servidor (${e.code()})."
            else -> "Error del servidor (${e.code()})."
        }
    }
}
