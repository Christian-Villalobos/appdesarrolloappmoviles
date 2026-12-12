package com.example.parcial2.data.repository

import com.example.parcial2.data.local.RegistroPendiente
import com.example.parcial2.data.local.RegistroPendienteStore
import com.example.parcial2.data.local.SessionManager
import com.example.parcial2.data.remote.BackendApiService
import com.example.parcial2.data.remote.dto.LoginRequestDto
import com.example.parcial2.data.remote.dto.RegisterRequestDto
import com.example.parcial2.data.remote.dto.ResetPasswordRequestDto
import com.example.parcial2.data.remote.dto.UpdateUsuarioRequestDto
import com.example.parcial2.domain.model.Usuario
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

class UserRepository(
    private val api: BackendApiService = BackendApiService.instancia,
    private val registroPendienteStore: RegistroPendienteStore? = null,
    private val hayInternet: () -> Boolean = { true }
) {

    private val syncMutex = Mutex()

    suspend fun registrar(
        nombres: String,
        apellidos: String,
        email: String,
        password: String,
        confirmacion: String
    ): ResultadoAuth = withContext(Dispatchers.IO) {
        val error = Validaciones.validarNombre(nombres, "Nombres")
            ?: Validaciones.validarNombre(apellidos, "Apellidos")
            ?: Validaciones.validarEmail(email)
            ?: Validaciones.validarPassword(password)
            ?: Validaciones.validarConfirmacion(password, confirmacion)

        if (error != null) return@withContext ResultadoAuth.Error(error)

        val nombresLimpios = nombres.trim()
        val apellidosLimpios = apellidos.trim()
        val emailLimpio = email.trim().lowercase()

        if (!hayInternet() && registroPendienteStore != null) {
            return@withContext guardarPendiente(nombresLimpios, apellidosLimpios, emailLimpio, password)
        }

        try {
            val respuesta = api.register(
                RegisterRequestDto(
                    nombres = nombresLimpios,
                    apellidos = apellidosLimpios,
                    email = emailLimpio,
                    password = password
                )
            )
            registroPendienteStore?.limpiar()
            ResultadoAuth.Exito(
                usuario = respuesta.usuario.toDomain(),
                token = respuesta.token
            )
        } catch (e: HttpException) {
            ResultadoAuth.Error(mensajeDeHttp(e))
        } catch (_: IOException) {
            if (registroPendienteStore != null) {
                guardarPendiente(nombresLimpios, apellidosLimpios, emailLimpio, password)
            } else {
                ResultadoAuth.Error("Sin conexión con el servidor. Verifica tu red o que Spring Boot esté activo.")
            }
        } catch (e: Exception) {
            ResultadoAuth.Error(e.message ?: "No se pudo crear la cuenta")
        }
    }

    suspend fun iniciarSesion(
        email: String,
        password: String
    ): ResultadoAuth = withContext(Dispatchers.IO) {
        if (email.isBlank() || password.isBlank()) {
            return@withContext ResultadoAuth.Error("Completa todos los campos")
        }

        val emailLimpio = email.trim().lowercase()

        if (!hayInternet()) {
            return@withContext autenticarOfflineSiAplica(emailLimpio, password)
        }

        try {
            val respuesta = api.login(
                LoginRequestDto(
                    email = emailLimpio,
                    password = password
                )
            )
            ResultadoAuth.Exito(
                usuario = respuesta.usuario.toDomain(),
                token = respuesta.token
            )
        } catch (e: HttpException) {
            ResultadoAuth.Error(mensajeDeHttp(e))
        } catch (_: IOException) {
            autenticarOfflineSiAplica(emailLimpio, password)
        } catch (e: Exception) {
            ResultadoAuth.Error(e.message ?: "Error al iniciar sesión")
        }
    }

    suspend fun restablecerPassword(
        email: String,
        nuevaPassword: String,
        confirmacion: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val error = Validaciones.validarEmail(email)
            ?: Validaciones.validarPassword(nuevaPassword)
            ?: Validaciones.validarConfirmacion(nuevaPassword, confirmacion)

        if (error != null) return@withContext Result.failure(Exception(error))

        if (!hayInternet()) {
            return@withContext Result.failure(
                Exception("Necesitas conexión a internet para restablecer tu contraseña.")
            )
        }

        val emailLimpio = email.trim().lowercase()

        try {
            val respuesta = api.resetPassword(
                ResetPasswordRequestDto(
                    email = emailLimpio,
                    newPassword = nuevaPassword
                )
            )
            Result.success(respuesta.message.ifBlank { "Contraseña actualizada correctamente" })
        } catch (e: HttpException) {
            Result.failure(Exception(mensajeDeHttp(e)))
        } catch (_: IOException) {
            Result.failure(
                Exception("Sin conexión con el servidor. Verifica tu red e intenta nuevamente.")
            )
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "No se pudo restablecer la contraseña"))
        }
    }

    suspend fun actualizarPerfil(
        usuarioId: Int,
        nombres: String,
        apellidos: String,
        email: String,
        nuevaPassword: String? = null
    ): Result<Usuario> = withContext(Dispatchers.IO) {
        val passwordLimpia = nuevaPassword?.takeIf { it.isNotBlank() }
        val error = Validaciones.validarNombre(nombres, "Nombres")
            ?: Validaciones.validarNombre(apellidos, "Apellidos")
            ?: Validaciones.validarEmail(email)
            ?: passwordLimpia?.let { Validaciones.validarPassword(it) }

        if (error != null) return@withContext Result.failure(Exception(error))

        if (!hayInternet()) {
            return@withContext Result.failure(
                Exception("Necesitas conexión a internet para modificar tu perfil.")
            )
        }

        try {
            val actualizado = api.actualizarUsuario(
                usuarioId = usuarioId,
                request = UpdateUsuarioRequestDto(
                    nombres = nombres.trim(),
                    apellidos = apellidos.trim(),
                    email = email.trim().lowercase(),
                    password = passwordLimpia
                )
            )
            Result.success(actualizado.toDomain())
        } catch (e: HttpException) {
            Result.failure(Exception(mensajeDeHttp(e)))
        } catch (_: IOException) {
            Result.failure(Exception("Sin conexión con el servidor. Verifica tu red e intenta nuevamente."))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "No se pudo actualizar el perfil"))
        }
    }

    suspend fun eliminarCuenta(usuarioId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        if (!hayInternet()) {
            return@withContext Result.failure(
                Exception("Necesitas conexión a internet para eliminar tu cuenta.")
            )
        }

        try {
            val respuesta = api.eliminarUsuario(usuarioId)
            if (respuesta.isSuccessful) {
                Result.success(Unit)
            } else {
                val msg = respuesta.errorBody()?.string()?.let { cuerpo ->
                    try {
                        val json = JsonParser.parseString(cuerpo).asJsonObject
                        json.get("error")?.asString ?: json.get("message")?.asString
                    } catch (_: Exception) {
                        null
                    }
                } ?: "No se pudo eliminar la cuenta (${respuesta.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: HttpException) {
            Result.failure(Exception(mensajeDeHttp(e)))
        } catch (_: IOException) {
            Result.failure(Exception("Sin conexión con el servidor. Verifica tu red e intenta nuevamente."))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "No se pudo eliminar la cuenta"))
        }
    }

    fun obtenerRegistroPendiente(): RegistroPendiente? = registroPendienteStore?.obtener()

    /**
     * Si hay un registro guardado en modo offline, intenta enviarlo al backend.
     * Solo descarta el registro si el servidor responde éxito o un error 4xx definitivo.
     */
    suspend fun sincronizarRegistroPendiente(): ResultadoSyncRegistro = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val pendiente = registroPendienteStore?.obtener()
                ?: return@withLock ResultadoSyncRegistro.NadaPendiente

            if (!hayInternet()) {
                return@withLock ResultadoSyncRegistro.SiguePendiente
            }

            try {
                val respuesta = api.register(
                    RegisterRequestDto(
                        nombres = pendiente.nombres,
                        apellidos = pendiente.apellidos,
                        email = pendiente.email,
                        password = pendiente.password
                    )
                )
                registroPendienteStore.limpiar()
                ResultadoSyncRegistro.Sincronizado(
                    usuario = respuesta.usuario.toDomain(),
                    token = respuesta.token
                )
            } catch (e: HttpException) {
                if (e.code() in 400..499) {
                    registroPendienteStore.limpiar()
                    ResultadoSyncRegistro.Descartado(mensajeDeHttp(e))
                } else {
                    ResultadoSyncRegistro.SiguePendiente
                }
            } catch (_: IOException) {
                ResultadoSyncRegistro.SiguePendiente
            } catch (_: Exception) {
                ResultadoSyncRegistro.SiguePendiente
            }
        }
    }

    private fun guardarPendiente(
        nombres: String,
        apellidos: String,
        email: String,
        password: String
    ): ResultadoAuth.PendienteSync {
        registroPendienteStore?.guardar(
            RegistroPendiente(
                nombres = nombres,
                apellidos = apellidos,
                email = email,
                password = password
            )
        )
        return ResultadoAuth.PendienteSync(
            usuarioProvisional = Usuario(
                id = SessionManager.ID_USUARIO_OFFLINE,
                nombres = nombres,
                apellidos = apellidos,
                email = email
            ),
            mensaje = "Modo offline activo: tu cuenta ($email) quedó guardada y se registrará al volver internet."
        )
    }

    private fun autenticarOfflineSiAplica(emailLimpio: String, password: String): ResultadoAuth {
        val pendiente = registroPendienteStore?.obtener()
        if (pendiente != null && pendiente.email == emailLimpio && pendiente.password == password) {
            return ResultadoAuth.PendienteSync(
                usuarioProvisional = Usuario(
                    id = SessionManager.ID_USUARIO_OFFLINE,
                    nombres = pendiente.nombres,
                    apellidos = pendiente.apellidos,
                    email = pendiente.email
                ),
                mensaje = "Modo offline activo con tu perfil pendiente ($emailLimpio)."
            )
        }
        return ResultadoAuth.Error(mensajeSinConexionLogin(emailLimpio))
    }

    private fun mensajeSinConexionLogin(emailLimpio: String): String {
        val pendiente = registroPendienteStore?.obtener()
        return if (pendiente != null && pendiente.email == emailLimpio) {
            "Tu cuenta ($emailLimpio) está guardada pendiente de registro. Se activará automáticamente cuando vuelva internet."
        } else {
            "Sin conexión con el servidor. Verifica tu red o que Spring Boot esté activo."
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
                // Si el cuerpo no es JSON, usamos el mapeo por código HTTP
            }
        }

        return when (e.code()) {
            400 -> "Datos inválidos"
            401 -> "Correo o contraseña incorrectos"
            404 -> "No existe un usuario registrado con ese correo electrónico"
            409 -> "Ya existe una cuenta con ese correo"
            in 500..599 -> "Error interno en el servidor (${e.code()})"
            else -> "Error del servidor (${e.code()})"
        }
    }
}
