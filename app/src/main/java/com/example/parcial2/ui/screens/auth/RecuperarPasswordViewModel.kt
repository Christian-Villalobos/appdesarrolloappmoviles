package com.example.parcial2.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parcial2.data.repository.UserRepository
import com.example.parcial2.data.repository.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PasoRecuperacion {
    FORMULARIO,
    COMPLETADO
}

data class RecuperarPasswordUiState(
    val paso: PasoRecuperacion = PasoRecuperacion.FORMULARIO,
    val email: String = "",
    val nuevaPassword: String = "",
    val confirmacion: String = "",
    val errorEmail: String? = null,
    val errorNuevaPassword: String? = null,
    val errorConfirmacion: String? = null,
    val errorGeneral: String? = null,
    val mensajeExito: String? = null,
    val cargando: Boolean = false
) {
    val puedeEnviar: Boolean
        get() = email.isNotBlank() &&
                nuevaPassword.isNotBlank() &&
                confirmacion.isNotBlank() &&
                errorEmail == null &&
                errorNuevaPassword == null &&
                errorConfirmacion == null &&
                !cargando
}

/**
 * ViewModel para el flujo de recuperación de contraseña conectado a POST /api/auth/reset-password.
 */
class RecuperarPasswordViewModel(
    private val repository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecuperarPasswordUiState())
    val uiState: StateFlow<RecuperarPasswordUiState> = _uiState.asStateFlow()

    fun onEmailChange(valor: String) {
        _uiState.update { it.copy(email = valor, errorEmail = null, errorGeneral = null) }
    }

    fun onNuevaPasswordChange(valor: String) {
        _uiState.update { it.copy(nuevaPassword = valor, errorNuevaPassword = null, errorGeneral = null) }
    }

    fun onConfirmacionChange(valor: String) {
        _uiState.update { it.copy(confirmacion = valor, errorConfirmacion = null, errorGeneral = null) }
    }

    fun restablecerPassword() {
        val estado = _uiState.value
        val emailLimpio = estado.email.trim().lowercase()

        val errorEmail = Validaciones.validarEmail(emailLimpio)
        val errorNuevaPassword = Validaciones.validarPassword(estado.nuevaPassword)
        val errorConfirmacion = Validaciones.validarConfirmacion(estado.nuevaPassword, estado.confirmacion)

        if (errorEmail != null || errorNuevaPassword != null || errorConfirmacion != null) {
            _uiState.update {
                it.copy(
                    errorEmail = errorEmail,
                    errorNuevaPassword = errorNuevaPassword,
                    errorConfirmacion = errorConfirmacion
                )
            }
            return
        }

        _uiState.update { it.copy(cargando = true, errorGeneral = null) }

        viewModelScope.launch {
            val resultado = repository.restablecerPassword(
                email = emailLimpio,
                nuevaPassword = estado.nuevaPassword,
                confirmacion = estado.confirmacion
            )

            resultado.fold(
                onSuccess = { mensaje ->
                    _uiState.update {
                        it.copy(
                            email = emailLimpio,
                            paso = PasoRecuperacion.COMPLETADO,
                            cargando = false,
                            errorGeneral = null,
                            mensajeExito = mensaje
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            errorGeneral = error.message ?: "No se pudo restablecer la contraseña"
                        )
                    }
                }
            )
        }
    }
}
