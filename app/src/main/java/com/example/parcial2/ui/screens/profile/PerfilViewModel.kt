package com.example.parcial2.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parcial2.data.local.SessionManager
import com.example.parcial2.data.repository.StudyRepository
import com.example.parcial2.data.repository.UserRepository
import com.example.parcial2.domain.model.HistorialItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PerfilUiState(
    val historial: List<HistorialItem> = emptyList(),
    val cargando: Boolean = true,
    val guardandoPerfil: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null
) {
    // Estadísticas calculadas a partir del historial
    val totalIntentos: Int
        get() = historial.size

    val promedio: Int
        get() = if (historial.isEmpty()) 0
        else historial.sumOf { it.resultado.porcentaje } / historial.size
}

class PerfilViewModel(
    private val repository: StudyRepository,
    private val userRepository: UserRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(PerfilUiState())
    val uiState: StateFlow<PerfilUiState> = _uiState.asStateFlow()

    // Es pública porque la pantalla la llama cada vez que se abre el Perfil
    fun cargar() {
        val usuarioId = SessionManager.usuarioActual.value?.id ?: return
        _uiState.update { it.copy(cargando = true, error = null) }

        viewModelScope.launch {
            repository.obtenerHistorial(usuarioId).fold(
                onSuccess = { historial ->
                    _uiState.update { it.copy(historial = historial, cargando = false, error = null) }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(cargando = false, error = e.message) }
                }
            )
        }
    }

    fun actualizarPerfil(
        nombres: String,
        apellidos: String,
        email: String,
        nuevaPassword: String? = null,
        onExito: () -> Unit = {}
    ) {
        val usuarioActual = SessionManager.usuarioActual.value ?: return
        val repoUsuarios = userRepository ?: return
        if (usuarioActual.id <= 0) {
            _uiState.update { it.copy(mensaje = "No puedes editar el perfil en modo offline.") }
            return
        }

        _uiState.update { it.copy(guardandoPerfil = true, mensaje = null) }

        viewModelScope.launch {
            repoUsuarios.actualizarPerfil(
                usuarioId = usuarioActual.id,
                nombres = nombres,
                apellidos = apellidos,
                email = email,
                nuevaPassword = nuevaPassword
            ).fold(
                onSuccess = { actualizado ->
                    val tokenActual = SessionManager.token
                    if (!tokenActual.isNullOrBlank()) {
                        SessionManager.iniciarSesion(actualizado, tokenActual)
                    }
                    _uiState.update {
                        it.copy(
                            guardandoPerfil = false,
                            mensaje = "Perfil actualizado correctamente."
                        )
                    }
                    onExito()
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            guardandoPerfil = false,
                            mensaje = e.message ?: "No se pudo actualizar el perfil."
                        )
                    }
                }
            )
        }
    }

    fun eliminarCuenta() {
        val usuarioActual = SessionManager.usuarioActual.value ?: return
        val repoUsuarios = userRepository ?: return
        if (usuarioActual.id <= 0) {
            _uiState.update { it.copy(mensaje = "No puedes eliminar la cuenta en modo offline.") }
            return
        }

        _uiState.update { it.copy(guardandoPerfil = true, mensaje = null) }

        viewModelScope.launch {
            repoUsuarios.eliminarCuenta(usuarioActual.id).fold(
                onSuccess = {
                    _uiState.update { it.copy(guardandoPerfil = false) }
                    SessionManager.cerrarSesion()
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            guardandoPerfil = false,
                            mensaje = e.message ?: "No se pudo eliminar la cuenta."
                        )
                    }
                }
            )
        }
    }

    fun mensajeConsumido() {
        _uiState.update { it.copy(mensaje = null) }
    }
}
