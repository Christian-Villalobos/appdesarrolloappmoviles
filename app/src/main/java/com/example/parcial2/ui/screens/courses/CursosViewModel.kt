package com.example.parcial2.ui.screens.courses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parcial2.data.repository.StudyRepository
import com.example.parcial2.domain.model.Curso
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CursosUiState(
    val cursos: List<Curso> = emptyList(),
    val cargando: Boolean = true,
    val guardando: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null
)

class CursosViewModel(
    private val repository: StudyRepository,
    private val estaConectado: StateFlow<Boolean>? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(CursosUiState())
    val uiState: StateFlow<CursosUiState> = _uiState.asStateFlow()

    // El bloque init se ejecuta apenas se crea el ViewModel: cargamos los cursos solos
    init {
        cargarCursos()
        observarReconexion()
    }

    private fun observarReconexion() {
        val flujoRed = estaConectado ?: return
        viewModelScope.launch {
            var estabaConectado = flujoRed.value
            flujoRed.collect { conectadoAhora ->
                val reconectado = !estabaConectado && conectadoAhora
                estabaConectado = conectadoAhora
                if (reconectado) {
                    cargarCursos()
                }
            }
        }
    }

    fun cargarCursos() {
        _uiState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            repository.obtenerCursos().fold(
                onSuccess = { cursos ->
                    _uiState.update { it.copy(cursos = cursos, cargando = false, error = null) }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(cargando = false, error = e.message) }
                }
            )
        }
    }

    fun crearCurso(nombre: String, descripcion: String, onExito: () -> Unit = {}) {
        _uiState.update { it.copy(guardando = true, mensaje = null) }
        viewModelScope.launch {
            repository.crearCurso(nombre, descripcion).fold(
                onSuccess = { nuevo ->
                    _uiState.update {
                        it.copy(
                            cursos = it.cursos + nuevo,
                            guardando = false,
                            mensaje = "Curso \"${nuevo.nombre}\" creado correctamente."
                        )
                    }
                    onExito()
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(guardando = false, mensaje = e.message ?: "No se pudo crear el curso.")
                    }
                }
            )
        }
    }

    fun actualizarCurso(cursoId: Int, nombre: String, descripcion: String, onExito: () -> Unit = {}) {
        _uiState.update { it.copy(guardando = true, mensaje = null) }
        viewModelScope.launch {
            repository.actualizarCurso(cursoId, nombre, descripcion).fold(
                onSuccess = { actualizado ->
                    _uiState.update { estado ->
                        estado.copy(
                            cursos = estado.cursos.map { if (it.id == cursoId) actualizado else it },
                            guardando = false,
                            mensaje = "Curso actualizado correctamente."
                        )
                    }
                    onExito()
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(guardando = false, mensaje = e.message ?: "No se pudo actualizar el curso.")
                    }
                }
            )
        }
    }

    fun eliminarCurso(cursoId: Int) {
        _uiState.update { it.copy(guardando = true, mensaje = null) }
        viewModelScope.launch {
            repository.eliminarCurso(cursoId).fold(
                onSuccess = {
                    _uiState.update { estado ->
                        estado.copy(
                            cursos = estado.cursos.filterNot { it.id == cursoId },
                            guardando = false,
                            mensaje = "Curso eliminado correctamente."
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(guardando = false, mensaje = e.message ?: "No se pudo eliminar el curso.")
                    }
                }
            )
        }
    }

    fun mensajeConsumido() {
        _uiState.update { it.copy(mensaje = null) }
    }
}
