package com.example.parcial2.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.parcial2.ui.components.BotonPrincipal
import com.example.parcial2.ui.components.CampoPassword
import com.example.parcial2.ui.components.CampoTexto
import com.example.parcial2.ui.theme.Parcial2Theme
import androidx.compose.material3.TextButton

// Versión "conectada": obtiene el estado del ViewModel y se lo pasa a LoginContent
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onLoginSuccess: () -> Unit,
    onIrARegistro: () -> Unit,
    onIrARecuperarPassword: () -> Unit = {},
    estaConectado: Boolean = true,
    onEntrarOffline: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LoginContent(
        uiState = uiState,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onIngresar = { viewModel.iniciarSesion(onLoginSuccess) },
        onIrARegistro = onIrARegistro,
        onIrARecuperarPassword = onIrARecuperarPassword,
        estaConectado = estaConectado,
        onEntrarOffline = onEntrarOffline
    )
}

// Versión "pura": solo dibuja lo que recibe, no conoce al ViewModel
@Composable
fun LoginContent(
    uiState: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onIngresar: () -> Unit,
    onIrARegistro: () -> Unit,
    onIrARecuperarPassword: () -> Unit = {},
    estaConectado: Boolean = true,
    onEntrarOffline: () -> Unit = {}
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Iniciar Sesión",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Bienvenido a la aplicacion de estudio autónomo",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(32.dp))

            CampoTexto(
                value = uiState.email,
                onValueChange = onEmailChange,
                label = "Correo Electrónico",
                icono = Icons.Default.Email,
                tipoTeclado = KeyboardType.Email,
                error = uiState.errorEmail
            )

            Spacer(modifier = Modifier.height(16.dp))

            CampoPassword(
                value = uiState.password,
                onValueChange = onPasswordChange,
                label = "Contraseña",
                error = uiState.errorPassword
            )

            if (uiState.error != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = uiState.error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.Start)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            BotonPrincipal(
                texto = "Ingresar",
                onClick = onIngresar,
                cargando = uiState.cargando,
                habilitado = uiState.puedeEnviar
            )

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(onClick = onIrARecuperarPassword) {
                Text("¿Olvidaste tu contraseña?")
            }

            TextButton(onClick = onIrARegistro) {
                Text("¿No tienes cuenta? Regístrate")
            }

            if (!estaConectado) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onEntrarOffline,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.WifiOff,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Entrar en modo offline (cursos y quizzes)")
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LoginContentPreview() {
    Parcial2Theme {
        LoginContent(
            uiState = LoginUiState(error = "Correo o contraseña incorrectos"),
            onEmailChange = {},
            onPasswordChange = {},
            onIngresar = {},
            onIrARegistro = {}
        )
    }
}