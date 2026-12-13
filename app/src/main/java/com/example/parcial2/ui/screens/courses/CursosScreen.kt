package com.example.parcial2.ui.screens.courses

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.parcial2.domain.model.Curso
import com.example.parcial2.ui.components.BotonPrincipal
import com.example.parcial2.ui.components.CampoTexto
import com.example.parcial2.ui.components.DialogConfirmacion
import com.example.parcial2.ui.components.VistaError
import com.example.parcial2.ui.theme.Parcial2Theme

// Versión "conectada" al ViewModel
@Composable
fun CursosScreen(
    viewModel: CursosViewModel,
    onCursoClick: (Int) -> Unit,
    esAdmin: Boolean = false,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var mostrarCrear by remember { mutableStateOf(false) }
    var cursoAEditar by remember { mutableStateOf<Curso?>(null) }
    var cursoAEliminar by remember { mutableStateOf<Curso?>(null) }

    LaunchedEffect(uiState.mensaje) {
        uiState.mensaje?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.mensajeConsumido()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        CursosContent(
            uiState = uiState,
            onCursoClick = onCursoClick,
            onReintentar = viewModel::cargarCursos,
            esAdmin = esAdmin,
            onCrearClick = { mostrarCrear = true },
            onEditarClick = { cursoAEditar = it },
            onEliminarClick = { cursoAEliminar = it }
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (esAdmin) 76.dp else 16.dp, start = 12.dp, end = 12.dp)
        )
    }

    if (esAdmin && mostrarCrear) {
        DialogoCurso(
            titulo = "Nuevo curso",
            textoBoton = "Crear curso",
            cargando = uiState.guardando,
            onConfirmar = { nombre, descripcion ->
                viewModel.crearCurso(nombre, descripcion) {
                    mostrarCrear = false
                }
            },
            onCancelar = { mostrarCrear = false }
        )
    }

    if (esAdmin) {
        cursoAEditar?.let { curso ->
            DialogoCurso(
                titulo = "Editar curso",
                textoBoton = "Guardar cambios",
                nombreInicial = curso.nombre,
                descripcionInicial = curso.descripcion,
                cargando = uiState.guardando,
                onConfirmar = { nombre, descripcion ->
                    viewModel.actualizarCurso(curso.id, nombre, descripcion) {
                        cursoAEditar = null
                    }
                },
                onCancelar = { cursoAEditar = null }
            )
        }
    }

    if (esAdmin) {
        cursoAEliminar?.let { curso ->
            DialogConfirmacion(
                titulo = "Eliminar curso",
                mensaje = "¿Seguro que deseas eliminar el curso \"${curso.nombre}\"?",
                textoConfirmar = "Eliminar",
                onConfirmar = {
                    viewModel.eliminarCurso(curso.id)
                    cursoAEliminar = null
                },
                onCancelar = { cursoAEliminar = null }
            )
        }
    }
}

// Versión "pura": solo dibuja
@Composable
fun CursosContent(
    uiState: CursosUiState,
    onCursoClick: (Int) -> Unit,
    onReintentar: () -> Unit = {},
    esAdmin: Boolean = false,
    onCrearClick: () -> Unit = {},
    onEditarClick: (Curso) -> Unit = {},
    onEliminarClick: (Curso) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        when {
            uiState.cargando -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            uiState.error != null -> {
                VistaError(
                    mensaje = uiState.error,
                    onReintentar = onReintentar
                )
            }

            uiState.cursos.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (esAdmin) "No hay cursos disponibles. Usa + para crear uno." else "No hay cursos disponibles",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = if (esAdmin) "Selecciona un curso para comenzar o gestiona el catálogo" else "Selecciona un curso para comenzar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = if (esAdmin) 80.dp else 16.dp)
                    ) {
                        items(uiState.cursos, key = { it.id }) { curso ->
                            TarjetaCurso(
                                curso = curso,
                                esAdmin = esAdmin,
                                onClick = { onCursoClick(curso.id) },
                                onEditar = { onEditarClick(curso) },
                                onEliminar = { onEliminarClick(curso) }
                            )
                        }
                    }
                }
            }
        }

        if (esAdmin) {
            FloatingActionButton(
                onClick = onCrearClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Nuevo curso")
            }
        }
    }
}

@Composable
private fun TarjetaCurso(
    curso: Curso,
    esAdmin: Boolean,
    onClick: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = curso.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = curso.descripcion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (esAdmin) {
                IconButton(onClick = onEditar) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Editar curso",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onEliminar) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar curso",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogoCurso(
    titulo: String,
    textoBoton: String,
    nombreInicial: String = "",
    descripcionInicial: String = "",
    cargando: Boolean = false,
    onConfirmar: (String, String) -> Unit,
    onCancelar: () -> Unit
) {
    var nombre by remember { mutableStateOf(nombreInicial) }
    var descripcion by remember { mutableStateOf(descripcionInicial) }
    var errorNombre by remember { mutableStateOf<String?>(null) }
    var errorDescripcion by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!cargando) onCancelar() },
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CampoTexto(
                    value = nombre,
                    onValueChange = {
                        nombre = it
                        errorNombre = null
                    },
                    label = "Nombre del curso",
                    icono = Icons.Default.School,
                    error = errorNombre
                )
                CampoTexto(
                    value = descripcion,
                    onValueChange = {
                        descripcion = it
                        errorDescripcion = null
                    },
                    label = "Descripción",
                    icono = Icons.Default.Description,
                    error = errorDescripcion
                )
            }
        },
        confirmButton = {
            BotonPrincipal(
                texto = textoBoton,
                cargando = cargando,
                onClick = {
                    val errN = if (nombre.trim().length < 3) "Mínimo 3 caracteres" else null
                    val errD = if (descripcion.trim().length < 5) "Mínimo 5 caracteres" else null
                    if (errN != null || errD != null) {
                        errorNombre = errN
                        errorDescripcion = errD
                    } else {
                        onConfirmar(nombre.trim(), descripcion.trim())
                    }
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onCancelar, enabled = !cargando) {
                Text("Cancelar")
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun CursosContentPreview() {
    Parcial2Theme {
        CursosContent(
            uiState = CursosUiState(
                cursos = listOf(
                    Curso(1, "Fundamentos Jurídicos de la Función Policial", "Marco constitucional y procedimiento de detención.")
                ),
                cargando = false
            ),
            onCursoClick = {}
        )
    }
}
