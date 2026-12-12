package com.example.parcial2.ui.screens.auth

import androidx.lifecycle.ViewModel
import com.example.parcial2.data.repository.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class PasoRecuperacion {
    SOLICITAR_CODIGO,
    RESTABLECER_PASSWORD,
    COMPLETADO
}

data class RecuperarPasswordUiState(
    val paso: PasoRecuperacion = PasoRecuperacion.SOLICITAR_CODIGO,
    val email: String = "",
    val codigo: String = "",
    val nuevaPassword: String = "",
    val confirmacion: String = "",
    val errorEmail: String? = null,
    val errorCodigo: String? = null,
    val errorNuevaPassword: String? = null,
    val errorConfirmacion: String? = null,
    val errorGeneral: String? = null,
    val mensajeInfo: String? = null,
    val cargando: Boolean = false
) {
    val puedeSolicitarCodigo: Boolean
        get() = email.isNotBlank() && errorEmail == null && !cargando

    val puedeRestablecer: Boolean
        get() = codigo.isNotBlank() &&
                nuevaPassword.isNotBlank() &&
                confirmacion.isNotBlank() &&
                errorCodigo == null &&
                errorNuevaPassword == null &&
                errorConfirmacion == null &&
                !cargando
}

/**
 * ViewModel para el flujo de recuperación de contraseña en 3 pasos:
 * 1. Solicitar código ingresando correo @carabineros.cl
 * 2. Validar código de 6 dígitos y definir nueva contraseña
 * 3. Confirmación de restablecimiento
 *
 * Listo para conectar con endpoints de backend (ej. POST /api/auth/forgot-password y
 * POST /api/auth/reset-password) sin cambiar la UI.
 */
class RecuperarPasswordViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(RecuperarPasswordUiState())
    val uiState: StateFlow<RecuperarPasswordUiState> = _uiState.asStateFlow()

    fun onEmailChange(valor: String) {
        _uiState.update { it.copy(email = valor, errorEmail = null, errorGeneral = null) }
    }

    fun onCodigoChange(valor: String) {
        val filtrado = valor.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(codigo = filtrado, errorCodigo = null, errorGeneral = null) }
    }

    fun onNuevaPasswordChange(valor: String) {
        _uiState.update { it.copy(nuevaPassword = valor, errorNuevaPassword = null, errorGeneral = null) }
    }

    fun onConfirmacionChange(valor: String) {
        _uiState.update { it.copy(confirmacion = valor, errorConfirmacion = null, errorGeneral = null) }
    }

    fun solicitarCodigo() {
        val emailLimpio = _uiState.value.email.trim().lowercase()
        val errorEmail = Validaciones.validarEmail(emailLimpio)

        if (errorEmail != null) {
            _uiState.update { it.copy(errorEmail = errorEmail) }
            return
        }

        // TODO: Cuando el backend exponga POST /api/auth/forgot-password, invocar al repositorio aquí.
        _uiState.update {
            it.copy(
                email = emailLimpio,
                paso = PasoRecuperacion.RESTABLECER_PASSWORD,
                errorEmail = null,
                errorGeneral = null,
                mensajeInfo = "Si el correo $emailLimpio está registrado, recibirás un código de 6 dígitos para restablecer tu contraseña."
            )
        }
    }

    fun restablecerPassword() {
        val estado = _uiState.value
        val errorCodigo = Validaciones.validarCodigoVerificacion(estado.codigo)
        val errorNuevaPassword = Validaciones.validarPassword(estado.nuevaPassword)
        val errorConfirmacion = Validaciones.validarConfirmacion(estado.nuevaPassword, estado.confirmacion)

        if (errorCodigo != null || errorNuevaPassword != null || errorConfirmacion != null) {
            _uiState.update {
                it.copy(
                    errorCodigo = errorCodigo,
                    errorNuevaPassword = errorNuevaPassword,
                    errorConfirmacion = errorConfirmacion
                )
            }
            return
        }

        // TODO: Cuando el backend exponga POST /api/auth/reset-password, invocar al repositorio aquí.
        _uiState.update {
            it.copy(
                paso = PasoRecuperacion.COMPLETADO,
                errorCodigo = null,
                errorNuevaPassword = null,
                errorConfirmacion = null,
                errorGeneral = null
            )
        }
    }

    fun volverAlPasoCorreo() {
        _uiState.update {
            it.copy(
                paso = PasoRecuperacion.SOLICITAR_CODIGO,
                codigo = "",
                nuevaPassword = "",
                confirmacion = "",
                errorCodigo = null,
                errorNuevaPassword = null,
                errorConfirmacion = null,
                errorGeneral = null,
                mensajeInfo = null
            )
        }
    }
}
