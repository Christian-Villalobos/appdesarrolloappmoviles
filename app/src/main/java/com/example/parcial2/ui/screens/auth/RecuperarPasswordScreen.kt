package com.example.parcial2.ui.screens.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.parcial2.ui.components.BotonPrincipal
import com.example.parcial2.ui.components.CampoPassword
import com.example.parcial2.ui.components.CampoTexto
import com.example.parcial2.ui.theme.Parcial2Theme
import com.example.parcial2.ui.theme.VerdeExito

// Versión "conectada" al ViewModel
@Composable
fun RecuperarPasswordScreen(
    viewModel: RecuperarPasswordViewModel,
    onVolverALogin: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    RecuperarPasswordContent(
        uiState = uiState,
        onEmailChange = viewModel::onEmailChange,
        onNuevaPasswordChange = viewModel::onNuevaPasswordChange,
        onConfirmacionChange = viewModel::onConfirmacionChange,
        onRestablecerPassword = viewModel::restablecerPassword,
        onVolverALogin = onVolverALogin
    )
}

// Versión "pura": solo dibuja el estado recibido
@Composable
fun RecuperarPasswordContent(
    uiState: RecuperarPasswordUiState,
    onEmailChange: (String) -> Unit,
    onNuevaPasswordChange: (String) -> Unit,
    onConfirmacionChange: (String) -> Unit,
    onRestablecerPassword: () -> Unit,
    onVolverALogin: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedContent(
                targetState = uiState.paso,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "transicion_recuperar_password"
            ) { paso ->
                when (paso) {
                    PasoRecuperacion.FORMULARIO -> {
                        FormularioRecuperarPassword(
                            uiState = uiState,
                            onEmailChange = onEmailChange,
                            onNuevaPasswordChange = onNuevaPasswordChange,
                            onConfirmacionChange = onConfirmacionChange,
                            onRestablecerPassword = onRestablecerPassword,
                            onVolverALogin = onVolverALogin
                        )
                    }

                    PasoRecuperacion.COMPLETADO -> {
                        PasoCompletado(
                            email = uiState.email,
                            mensaje = uiState.mensajeExito ?: "Contraseña actualizada correctamente",
                            onVolverALogin = onVolverALogin
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormularioRecuperarPassword(
    uiState: RecuperarPasswordUiState,
    onEmailChange: (String) -> Unit,
    onNuevaPasswordChange: (String) -> Unit,
    onConfirmacionChange: (String) -> Unit,
    onRestablecerPassword: () -> Unit,
    onVolverALogin: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.LockReset,
            contentDescription = "Recuperar contraseña",
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Recuperar Contraseña",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Ingresa tu correo institucional @carabineros.cl y define tu nueva contraseña (mínimo 6 caracteres, una mayúscula y un número).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        CampoTexto(
            value = uiState.email,
            onValueChange = onEmailChange,
            label = "Correo Institucional",
            icono = Icons.Default.Email,
            tipoTeclado = KeyboardType.Email,
            error = uiState.errorEmail
        )

        Spacer(modifier = Modifier.height(12.dp))

        CampoPassword(
            value = uiState.nuevaPassword,
            onValueChange = onNuevaPasswordChange,
            label = "Nueva Contraseña",
            error = uiState.errorNuevaPassword
        )

        Spacer(modifier = Modifier.height(12.dp))

        CampoPassword(
            value = uiState.confirmacion,
            onValueChange = onConfirmacionChange,
            label = "Confirmar Nueva Contraseña",
            error = uiState.errorConfirmacion
        )

        if (uiState.errorGeneral != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = uiState.errorGeneral,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.Start)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        BotonPrincipal(
            texto = "Actualizar Contraseña",
            onClick = onRestablecerPassword,
            cargando = uiState.cargando,
            habilitado = uiState.puedeEnviar
        )

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(onClick = onVolverALogin) {
            Text("Volver a Iniciar Sesión")
        }
    }
}

@Composable
private fun PasoCompletado(
    email: String,
    mensaje: String,
    onVolverALogin: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = "Contraseña actualizada",
            modifier = Modifier.size(80.dp),
            tint = VerdeExito
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "¡Contraseña Actualizada!",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "$mensaje. Ya puedes iniciar sesión con $email usando tu nueva contraseña.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        BotonPrincipal(
            texto = "Ir a Iniciar Sesión",
            onClick = onVolverALogin
        )
    }
}

@Preview(showBackground = true)
@Composable
fun RecuperarPasswordFormularioPreview() {
    Parcial2Theme {
        RecuperarPasswordContent(
            uiState = RecuperarPasswordUiState(email = "juan.perez@carabineros.cl"),
            onEmailChange = {},
            onNuevaPasswordChange = {},
            onConfirmacionChange = {},
            onRestablecerPassword = {},
            onVolverALogin = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun RecuperarPasswordCompletadoPreview() {
    Parcial2Theme {
        RecuperarPasswordContent(
            uiState = RecuperarPasswordUiState(
                paso = PasoRecuperacion.COMPLETADO,
                email = "juan.perez@carabineros.cl",
                mensajeExito = "Contraseña actualizada correctamente"
            ),
            onEmailChange = {},
            onNuevaPasswordChange = {},
            onConfirmacionChange = {},
            onRestablecerPassword = {},
            onVolverALogin = {}
        )
    }
}
