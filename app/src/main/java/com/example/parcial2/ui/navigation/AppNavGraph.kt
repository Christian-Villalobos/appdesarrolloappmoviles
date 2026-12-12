package com.example.parcial2.ui.navigation

import android.app.Activity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.parcial2.data.local.SessionManager
import com.example.parcial2.data.repository.ArchivoRepository
import com.example.parcial2.data.repository.ResultadoSyncRegistro
import com.example.parcial2.data.repository.StudyRepository
import com.example.parcial2.data.repository.UserRepository
import com.example.parcial2.ui.components.AppBottomBar
import com.example.parcial2.ui.components.AppTopBar
import com.example.parcial2.ui.components.BannerOffline
import com.example.parcial2.ui.components.DialogConfirmacion
import com.example.parcial2.ui.components.ItemBarra
import com.example.parcial2.ui.screens.auth.LoginScreen
import com.example.parcial2.ui.screens.auth.LoginViewModel
import com.example.parcial2.ui.screens.auth.RecuperarPasswordScreen
import com.example.parcial2.ui.screens.auth.RecuperarPasswordViewModel
import com.example.parcial2.ui.screens.auth.RegistroScreen
import com.example.parcial2.ui.screens.auth.RegistroViewModel
import com.example.parcial2.ui.screens.courses.CursoDetalleScreen
import com.example.parcial2.ui.screens.courses.CursoDetalleViewModel
import com.example.parcial2.ui.screens.courses.CursosScreen
import com.example.parcial2.ui.screens.courses.CursosViewModel
import com.example.parcial2.ui.screens.courses.MaterialesScreen
import com.example.parcial2.ui.screens.courses.MaterialesViewModel
import com.example.parcial2.ui.screens.home.HomeScreen
import com.example.parcial2.ui.screens.home.HomeViewModel
import com.example.parcial2.ui.screens.profile.PerfilScreen
import com.example.parcial2.ui.screens.profile.PerfilViewModel
import com.example.parcial2.ui.screens.quiz.QuizScreen
import com.example.parcial2.ui.screens.quiz.QuizViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

// Botones de la barra inferior
private val itemsBarra = listOf(
    ItemBarra(NavRoutes.Home.ruta, "Inicio", Icons.Default.Home),
    ItemBarra(NavRoutes.Cursos.ruta, "Cursos", Icons.Default.School),
    ItemBarra(NavRoutes.Perfil.ruta, "Perfil", Icons.Default.Person)
)

// Pantallas con barra inferior (las tres secciones principales)
private val rutasPrincipales = itemsBarra.map { it.ruta }

// Pantallas que requieren sesión iniciada (llevan barra superior)
private val rutasProtegidas = rutasPrincipales + NavRoutes.CursoDetalle.ruta + NavRoutes.Quiz.ruta + NavRoutes.Materiales.ruta

private fun tituloDe(ruta: String?): String = when {
    ruta == NavRoutes.Home.ruta -> "Inicio"
    ruta == NavRoutes.Cursos.ruta -> "Cursos"
    ruta == NavRoutes.Perfil.ruta -> "Perfil"
    ruta == NavRoutes.CursoDetalle.ruta -> "Curso"
    ruta == NavRoutes.Quiz.ruta -> "Quiz"
    ruta?.startsWith("materiales/") == true -> "Material de Estudio"
    else -> ""
}

@Composable
fun AppNavGraph(
    userRepository: UserRepository,
    studyRepository: StudyRepository,
    archivoRepository: ArchivoRepository,
    estaConectado: StateFlow<Boolean> = remember { MutableStateFlow(true) }
) {
    val navController = rememberNavController()
    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route
    val mostrarBarraInferior = rutaActual in rutasPrincipales
    val mostrarBarraSuperior = rutaActual in rutasProtegidas

    val usuario by SessionManager.usuarioActual.collectAsStateWithLifecycle()
    val esSesionOffline by SessionManager.esSesionOffline.collectAsStateWithLifecycle()
    val destinoInicial = remember {
        if (SessionManager.usuarioActual.value != null) NavRoutes.Home.ruta else NavRoutes.Login.ruta
    }
    var mostrarDialogoCierre by rememberSaveable { mutableStateOf(false) }

    val conectado by estaConectado.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var estadoRedPrevio by remember { mutableStateOf<Boolean?>(null) }

    // Después de autenticarse (login o registro) vamos al Home y borramos Login/Registro de la pila
    val irAlHome: () -> Unit = {
        navController.navigate(NavRoutes.Home.ruta) {
            popUpTo(0) { inclusive = true }
        }
    }

    LaunchedEffect(conectado) {
        val previo = estadoRedPrevio
        estadoRedPrevio = conectado

        if (!conectado) {
            snackbarHostState.currentSnackbarData?.dismiss()
            val mensaje = if (previo == null) {
                "Sin conexión a internet. Trabajando en modo offline."
            } else {
                "Se perdió la conexión. Trabajando en modo offline."
            }
            snackbarHostState.showSnackbar(
                message = mensaje,
                duration = SnackbarDuration.Short
            )
            return@LaunchedEffect
        }

        val resultadoSync = userRepository.sincronizarRegistroPendiente()
        when (resultadoSync) {
            is ResultadoSyncRegistro.Sincronizado -> {
                studyRepository.migrarResultadosOffline(
                    origenUsuarioId = SessionManager.ID_USUARIO_OFFLINE,
                    destinoUsuarioId = resultadoSync.usuario.id
                )
                if (SessionManager.usuarioActual.value == null || SessionManager.esSesionOffline.value) {
                    SessionManager.iniciarSesion(resultadoSync.usuario, resultadoSync.token)
                    val ruta = navController.currentDestination?.route
                    if (ruta == NavRoutes.Login.ruta || ruta == NavRoutes.Registro.ruta) {
                        irAlHome()
                    }
                }
                studyRepository.sincronizarResultadosPendientes(resultadoSync.usuario.id)
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = "Cuenta ${resultadoSync.usuario.email} sincronizada y quizzes vinculados.",
                    duration = SnackbarDuration.Long
                )
            }
            is ResultadoSyncRegistro.Descartado -> {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = "No se pudo completar el registro pendiente: ${resultadoSync.mensaje}",
                    duration = SnackbarDuration.Long
                )
            }
            ResultadoSyncRegistro.NadaPendiente,
            ResultadoSyncRegistro.SiguePendiente -> {
                val uActual = SessionManager.usuarioActual.value
                val resultadosSubidos = if (
                    uActual != null &&
                    !SessionManager.esSesionOffline.value &&
                    uActual.id != SessionManager.ID_USUARIO_OFFLINE
                ) {
                    studyRepository.sincronizarResultadosPendientes(uActual.id)
                } else {
                    0
                }

                if (resultadosSubidos > 0) {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val texto = if (resultadosSubidos == 1) {
                        "1 puntaje pendiente sincronizado con el servidor."
                    } else {
                        "$resultadosSubidos puntajes pendientes sincronizados con el servidor."
                    }
                    snackbarHostState.showSnackbar(
                        message = texto,
                        duration = SnackbarDuration.Short
                    )
                } else if (previo == false) {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = "Conexión a internet restablecida.",
                        duration = SnackbarDuration.Short
                    )
                }
            }
        }
    }

    // Si entra a una sesión real (no offline), migra resultados guardados en el perfil provisional y los sincroniza
    LaunchedEffect(usuario?.id, esSesionOffline) {
        val u = usuario
        if (u != null && !esSesionOffline && u.id != SessionManager.ID_USUARIO_OFFLINE) {
            studyRepository.migrarResultadosOffline(
                origenUsuarioId = SessionManager.ID_USUARIO_OFFLINE,
                destinoUsuarioId = u.id
            )
            if (conectado) {
                studyRepository.sincronizarResultadosPendientes(u.id)
            }
        }
    }

    // Si no hay sesión y estamos en una pantalla que la requiere, volvemos al Login
    LaunchedEffect(usuario, rutaActual) {
        if (usuario == null && rutaActual in rutasProtegidas) {
            navController.navigate(NavRoutes.Login.ruta) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    // Íconos de la barra de estado y de navegación: claros sobre verde, oscuros sobre fondo claro
    val vista = LocalView.current
    SideEffect {
        val ventana = (vista.context as Activity).window
        val controlador = WindowCompat.getInsetsController(ventana, vista)
        controlador.isAppearanceLightStatusBars = !mostrarBarraSuperior
        controlador.isAppearanceLightNavigationBars = !mostrarBarraInferior
    }

    val volverAtras: () -> Unit = { navController.popBackStack() }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (mostrarBarraSuperior) {
                AppTopBar(
                    titulo = tituloDe(rutaActual),
                    onCerrarSesion = { mostrarDialogoCierre = true },
                    // La flecha de volver solo aparece fuera de las secciones principales
                    onVolver = if (mostrarBarraInferior) null else volverAtras
                )
            }
        },
        bottomBar = {
            if (mostrarBarraInferior) {
                AppBottomBar(
                    items = itemsBarra,
                    rutaActual = rutaActual,
                    onNavegar = { ruta ->
                        navController.navigate(ruta) {
                            popUpTo(NavRoutes.Home.ruta) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { relleno ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno)
                .consumeWindowInsets(relleno)
        ) {
            BannerOffline(visible = !conectado)

            NavHost(
                navController = navController,
                startDestination = destinoInicial,
                modifier = Modifier.weight(1f)
            ) {
            composable(NavRoutes.Login.ruta) {
                val viewModel: LoginViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { LoginViewModel(userRepository) }
                    }
                )
                LoginScreen(
                    viewModel = viewModel,
                    onLoginSuccess = irAlHome,
                    onIrARegistro = { navController.navigate(NavRoutes.Registro.ruta) },
                    onIrARecuperarPassword = { navController.navigate(NavRoutes.RecuperarPassword.ruta) },
                    estaConectado = conectado,
                    onEntrarOffline = { viewModel.entrarModoOffline(irAlHome) }
                )
            }

            composable(NavRoutes.RecuperarPassword.ruta) {
                val viewModel: RecuperarPasswordViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { RecuperarPasswordViewModel(userRepository) }
                    }
                )
                RecuperarPasswordScreen(
                    viewModel = viewModel,
                    onVolverALogin = volverAtras
                )
            }

            composable(NavRoutes.Registro.ruta) {
                val viewModel: RegistroViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { RegistroViewModel(userRepository) }
                    }
                )
                RegistroScreen(
                    viewModel = viewModel,
                    onRegistroExitoso = irAlHome,
                    onVolver = volverAtras
                )
            }

            composable(NavRoutes.Home.ruta) {
                val viewModel: HomeViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { HomeViewModel(estaConectado = estaConectado) }
                    }
                )
                HomeScreen(
                    viewModel = viewModel
                )
            }

            composable(NavRoutes.Cursos.ruta) {
                val viewModel: CursosViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { CursosViewModel(studyRepository, estaConectado) }
                    }
                )
                CursosScreen(
                    viewModel = viewModel,
                    onCursoClick = { cursoId ->
                        navController.navigate(NavRoutes.CursoDetalle.crearRuta(cursoId))
                    }
                )
            }

            composable(
                route = NavRoutes.CursoDetalle.ruta,
                arguments = listOf(
                    navArgument(NavRoutes.CursoDetalle.ARG_CURSO_ID) { type = NavType.IntType }
                )
            ) { entrada ->
                val cursoId = entrada.arguments?.getInt(NavRoutes.CursoDetalle.ARG_CURSO_ID) ?: 0
                val viewModel: CursoDetalleViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { CursoDetalleViewModel(studyRepository, cursoId) }
                    }
                )
                CursoDetalleScreen(
                    viewModel = viewModel,
                    onQuizClick = { quizId ->
                        navController.navigate(NavRoutes.Quiz.crearRuta(quizId))
                    },
                    onMaterialesClick = { unidadId, tituloUnidad ->
                        navController.navigate(NavRoutes.Materiales.crearRuta(unidadId, tituloUnidad))
                    }
                )
            }

            composable(
                route = NavRoutes.Materiales.ruta,
                arguments = listOf(
                    navArgument(NavRoutes.Materiales.ARG_UNIDAD_ID) { type = NavType.IntType },
                    navArgument(NavRoutes.Materiales.ARG_TITULO) {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { entrada ->
                val unidadId = entrada.arguments?.getInt(NavRoutes.Materiales.ARG_UNIDAD_ID) ?: 0
                val tituloCodificado = entrada.arguments?.getString(NavRoutes.Materiales.ARG_TITULO).orEmpty()
                val tituloUnidad = try {
                    URLDecoder.decode(tituloCodificado, StandardCharsets.UTF_8.toString())
                } catch (_: Exception) {
                    tituloCodificado
                }

                val viewModel: MaterialesViewModel = viewModel(
                    key = "MaterialesViewModel_$unidadId",
                    factory = viewModelFactory {
                        initializer { MaterialesViewModel(unidadId, archivoRepository) }
                    }
                )

                MaterialesScreen(
                    tituloUnidad = tituloUnidad,
                    viewModel = viewModel
                )
            }

            composable(
                route = NavRoutes.Quiz.ruta,
                arguments = listOf(
                    navArgument(NavRoutes.Quiz.ARG_QUIZ_ID) { type = NavType.IntType }
                )
            ) { entrada ->
                val quizId = entrada.arguments?.getInt(NavRoutes.Quiz.ARG_QUIZ_ID) ?: 0
                val viewModel: QuizViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { QuizViewModel(studyRepository, quizId) }
                    }
                )
                QuizScreen(
                    viewModel = viewModel,
                    onVolver = volverAtras
                )
            }

            composable(NavRoutes.Perfil.ruta) {
                val viewModel: PerfilViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { PerfilViewModel(studyRepository, userRepository) }
                    }
                )
                PerfilScreen(
                    viewModel = viewModel,
                    onCerrarSesion = { mostrarDialogoCierre = true }
                )
            }
        }
        }
    }

    // Diálogo de confirmación: se muestra SIEMPRE antes de destruir la sesión
    if (mostrarDialogoCierre) {
        DialogConfirmacion(
            titulo = "Cerrar sesión",
            mensaje = "¿Seguro que deseas cerrar sesión?",
            textoConfirmar = "Cerrar sesión",
            onConfirmar = {
                mostrarDialogoCierre = false
                SessionManager.cerrarSesion()   // el LaunchedEffect nos lleva al Login
            },
            onCancelar = { mostrarDialogoCierre = false }
        )
    }
}
