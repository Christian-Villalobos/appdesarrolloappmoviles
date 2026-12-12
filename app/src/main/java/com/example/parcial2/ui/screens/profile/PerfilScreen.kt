package com.example.parcial2.ui.screens.profile

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.parcial2.data.local.AvatarStorage
import com.example.parcial2.data.local.SessionManager
import com.example.parcial2.data.repository.Validaciones
import com.example.parcial2.domain.model.HistorialItem
import com.example.parcial2.domain.model.ResultadoQuiz
import com.example.parcial2.domain.model.Usuario
import com.example.parcial2.ui.components.BotonPrincipal
import com.example.parcial2.ui.components.CampoPassword
import com.example.parcial2.ui.components.CampoTexto
import com.example.parcial2.ui.components.DialogConfirmacion
import com.example.parcial2.ui.theme.Parcial2Theme
import com.example.parcial2.ui.theme.VerdeExito
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Versión "conectada": viene del ViewModel y del SessionManager
@Composable
fun PerfilScreen(
    viewModel: PerfilViewModel,
    onCerrarSesion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val usuario by SessionManager.usuarioActual.collectAsStateWithLifecycle()
    val esSesionOffline by SessionManager.esSesionOffline.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val avatarStorage = remember(context) { AvatarStorage(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var mostrarSelectorFoto by remember { mutableStateOf(false) }
    var mostrarEditarPerfil by remember { mutableStateOf(false) }
    var mostrarEliminarCuenta by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.mensaje) {
        uiState.mensaje?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.mensajeConsumido()
        }
    }

    // Recarga historial y avatar al entrar o si el perfil provisional se sincroniza con una cuenta real
    LaunchedEffect(usuario?.id, esSesionOffline) {
        viewModel.cargar()
        val id = usuario?.id
        avatarBitmap = if (id != null) avatarStorage.cargar(id) else null
    }

    // Recurso nativo 1: Cámara (captura de foto)
    val launcherCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        val id = usuario?.id ?: return@rememberLauncherForActivityResult
        if (bitmap != null) {
            scope.launch {
                avatarStorage.guardarBitmap(id, bitmap).fold(
                    onSuccess = { guardada ->
                        avatarBitmap = guardada
                        snackbarHostState.showSnackbar("Foto de perfil actualizada con la cámara.")
                    },
                    onFailure = { e ->
                        snackbarHostState.showSnackbar(e.message ?: "Error al guardar la foto.")
                    }
                )
            }
        }
    }

    // Gestión de permiso en tiempo de ejecución para CAMERA
    val launcherPermisoCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            launcherCamara.launch(null)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    "Permiso de cámara denegado. Puedes elegir una foto desde la galería."
                )
            }
        }
    }

    // Recurso nativo 2: Galería / Photo Picker (selección de imagen del dispositivo)
    val launcherGaleria = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val id = usuario?.id ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                avatarStorage.guardarDesdeUri(id, uri).fold(
                    onSuccess = { guardada ->
                        avatarBitmap = guardada
                        snackbarHostState.showSnackbar("Foto de perfil actualizada desde la galería.")
                    },
                    onFailure = { e ->
                        snackbarHostState.showSnackbar(e.message ?: "Error al cargar la imagen.")
                    }
                )
            }
        }
    }

    val abrirCamara: () -> Unit = {
        val tienePermiso = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (tienePermiso) {
            launcherCamara.launch(null)
        } else {
            launcherPermisoCamara.launch(Manifest.permission.CAMERA)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        PerfilContent(
            usuario = usuario,
            uiState = uiState,
            esSesionOffline = esSesionOffline,
            avatarBitmap = avatarBitmap,
            onCambiarFotoClick = { mostrarSelectorFoto = true },
            onEditarPerfilClick = { mostrarEditarPerfil = true },
            onEliminarCuentaClick = { mostrarEliminarCuenta = true },
            onCerrarSesion = onCerrarSesion,
            onReintentar = viewModel::cargar
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
        )
    }

    if (mostrarSelectorFoto) {
        AlertDialog(
            onDismissRequest = { mostrarSelectorFoto = false },
            title = { Text("Foto de perfil") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Elige cómo deseas actualizar tu foto de perfil:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = {
                            mostrarSelectorFoto = false
                            abrirCamara()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Default.PhotoCamera, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tomar foto (Cámara)")
                    }
                    OutlinedButton(
                        onClick = {
                            mostrarSelectorFoto = false
                            launcherGaleria.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Default.PhotoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Elegir de galería")
                    }
                    if (avatarBitmap != null) {
                        TextButton(
                            onClick = {
                                mostrarSelectorFoto = false
                                val id = usuario?.id ?: return@TextButton
                                scope.launch {
                                    avatarStorage.eliminar(id).onSuccess {
                                        avatarBitmap = null
                                        snackbarHostState.showSnackbar("Foto de perfil eliminada.")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Quitar foto", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { mostrarSelectorFoto = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (mostrarEditarPerfil && usuario != null) {
        DialogoEditarPerfil(
            usuario = usuario!!,
            cargando = uiState.guardandoPerfil,
            onGuardar = { nombres, apellidos, email, nuevaPassword ->
                viewModel.actualizarPerfil(nombres, apellidos, email, nuevaPassword) {
                    mostrarEditarPerfil = false
                }
            },
            onCancelar = { mostrarEditarPerfil = false }
        )
    }

    if (mostrarEliminarCuenta) {
        DialogConfirmacion(
            titulo = "Eliminar cuenta",
            mensaje = "¿Seguro que deseas eliminar tu cuenta y todo tu historial en el servidor? Esta acción no se puede deshacer.",
            textoConfirmar = "Eliminar cuenta",
            onConfirmar = {
                mostrarEliminarCuenta = false
                viewModel.eliminarCuenta()
            },
            onCancelar = { mostrarEliminarCuenta = false }
        )
    }
}

@Composable
private fun DialogoEditarPerfil(
    usuario: Usuario,
    cargando: Boolean,
    onGuardar: (String, String, String, String?) -> Unit,
    onCancelar: () -> Unit
) {
    var nombres by remember { mutableStateOf(usuario.nombres) }
    var apellidos by remember { mutableStateOf(usuario.apellidos) }
    var email by remember { mutableStateOf(usuario.email) }
    var nuevaPassword by remember { mutableStateOf("") }
    var errorNombres by remember { mutableStateOf<String?>(null) }
    var errorApellidos by remember { mutableStateOf<String?>(null) }
    var errorEmail by remember { mutableStateOf<String?>(null) }
    var errorPassword by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!cargando) onCancelar() },
        title = { Text("Editar perfil") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoTexto(
                    value = nombres,
                    onValueChange = { nombres = it; errorNombres = null },
                    label = "Nombres",
                    icono = Icons.Default.Person,
                    error = errorNombres
                )
                CampoTexto(
                    value = apellidos,
                    onValueChange = { apellidos = it; errorApellidos = null },
                    label = "Apellidos",
                    icono = Icons.Default.Person,
                    error = errorApellidos
                )
                CampoTexto(
                    value = email,
                    onValueChange = { email = it; errorEmail = null },
                    label = "Correo institucional",
                    icono = Icons.Default.Email,
                    tipoTeclado = KeyboardType.Email,
                    error = errorEmail
                )
                CampoPassword(
                    value = nuevaPassword,
                    onValueChange = { nuevaPassword = it; errorPassword = null },
                    label = "Nueva contraseña (opcional)",
                    error = errorPassword
                )
            }
        },
        confirmButton = {
            BotonPrincipal(
                texto = "Guardar cambios",
                cargando = cargando,
                onClick = {
                    val errN = Validaciones.validarNombre(nombres, "Nombres")
                    val errA = Validaciones.validarNombre(apellidos, "Apellidos")
                    val errE = Validaciones.validarEmail(email)
                    val errP = if (nuevaPassword.isNotBlank()) {
                        Validaciones.validarPassword(nuevaPassword)
                    } else null
                    if (errN != null || errA != null || errE != null || errP != null) {
                        errorNombres = errN
                        errorApellidos = errA
                        errorEmail = errE
                        errorPassword = errP
                    } else {
                        onGuardar(
                            nombres.trim(),
                            apellidos.trim(),
                            email.trim().lowercase(),
                            nuevaPassword.takeIf { it.isNotBlank() }
                        )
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

// Versión "pura": solo dibuja
@Composable
fun PerfilContent(
    usuario: Usuario?,
    uiState: PerfilUiState,
    onCerrarSesion: () -> Unit,
    onReintentar: () -> Unit = {},
    esSesionOffline: Boolean = false,
    avatarBitmap: Bitmap? = null,
    onCambiarFotoClick: () -> Unit = {},
    onEditarPerfilClick: () -> Unit = {},
    onEliminarCuentaClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Datos del usuario
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clickable(onClick = onCambiarFotoClick),
                    contentAlignment = Alignment.Center
                ) {
                    if (avatarBitmap != null) {
                        Image(
                            bitmap = avatarBitmap.asImageBitmap(),
                            contentDescription = "Foto de perfil",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Foto de perfil por defecto",
                            modifier = Modifier.size(96.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = "Cambiar foto de perfil",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                TextButton(onClick = onCambiarFotoClick) {
                    Text(if (avatarBitmap != null) "Cambiar foto" else "Agregar foto de perfil")
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${usuario?.nombres.orEmpty()} ${usuario?.apellidos.orEmpty()}",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = usuario?.email.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!esSesionOffline && usuario != null && usuario.id > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(onClick = onEditarPerfilClick) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Editar perfil")
                    }
                }
                if (esSesionOffline) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudQueue,
                                contentDescription = "Perfil provisional offline",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Modo pseudo-seguro offline: tus resultados se guardan en este perfil y se vincularán a tu cuenta al recuperar conexión.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        if (uiState.cargando) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (uiState.error != null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = uiState.error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(onClick = onReintentar) {
                        Text("Reintentar")
                    }
                }
            }
        } else {
            // Estadísticas
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TarjetaEstadistica(
                        valor = uiState.totalIntentos.toString(),
                        etiqueta = "Quizzes realizados",
                        modifier = Modifier.weight(1f)
                    )
                    TarjetaEstadistica(
                        valor = "${uiState.promedio}%",
                        etiqueta = "Promedio",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Historial
            item {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Text(
                        text = "Historial de resultados",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider()
                }
            }

            if (uiState.historial.isEmpty()) {
                item {
                    Text(
                        text = "Aún no has realizado ningún quiz. Entra a Cursos para comenzar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(uiState.historial, key = { it.resultado.id }) { item ->
                FilaHistorial(item = item)
            }
        }

        // Cerrar sesión
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onCerrarSesion,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Text(text = "Cerrar sesión", style = MaterialTheme.typography.titleMedium)
            }
            if (!esSesionOffline && usuario != null && usuario.id > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = onEliminarCuentaClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Eliminar cuenta", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun TarjetaEstadistica(
    valor: String,
    etiqueta: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = valor,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun FilaHistorial(item: HistorialItem) {
    val resultado = item.resultado

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.tituloQuiz,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = formatearFecha(resultado.fecha),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${resultado.porcentaje}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (resultado.porcentaje >= 60) VerdeExito else MaterialTheme.colorScheme.error
                )
                Text(
                    text = "${resultado.aciertos}/${resultado.totalPreguntas}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Convierte los milisegundos guardados en la base a un texto como "26/10/2026 15:30"
private fun formatearFecha(milisegundos: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("es-CL")).format(Date(milisegundos))

@Preview(showBackground = true)
@Composable
fun PerfilContentPreview() {
    Parcial2Theme {
        PerfilContent(
            usuario = Usuario(1, "Juan", "Pérez", "juan.perez@carabineros.cl"),
            uiState = PerfilUiState(
                historial = listOf(
                    HistorialItem(
                        ResultadoQuiz(1, 1, 1, aciertos = 2, totalPreguntas = 3, fecha = 1_790_000_000_000L),
                        "Quiz: Constitución y Carabineros"
                    ),
                    HistorialItem(
                        ResultadoQuiz(2, 1, 2, aciertos = 1, totalPreguntas = 3, fecha = 1_790_100_000_000L),
                        "Quiz: Detención en flagrancia"
                    )
                ),
                cargando = false
            ),
            onCerrarSesion = {}
        )
    }
}