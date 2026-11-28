package com.example.parcial2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.parcial2.data.local.EncryptedRegistroPendienteStore
import com.example.parcial2.data.local.SessionManager
import com.example.parcial2.data.local.dao.ArchivoDao
import com.example.parcial2.data.local.dao.StudyDao
import com.example.parcial2.data.local.db.DbHelper
import com.example.parcial2.data.remote.MonitorConectividad
import com.example.parcial2.data.repository.ArchivoRepository
import com.example.parcial2.data.repository.StudyRepository
import com.example.parcial2.data.repository.UserRepository
import com.example.parcial2.ui.navigation.AppNavGraph
import com.example.parcial2.ui.theme.Parcial2Theme

class MainActivity : ComponentActivity() {

    private lateinit var monitorConectividad: MonitorConectividad

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Restauramos la sesión guardada ANTES de dibujar la interfaz
        SessionManager.inicializar(applicationContext)
        monitorConectividad = MonitorConectividad(applicationContext)

        // Armamos las capas de datos: Helper -> DAO -> Repositorio
        val dbHelper = DbHelper.obtener(applicationContext)
        val registroPendienteStore = EncryptedRegistroPendienteStore(applicationContext)
        val userRepository = UserRepository(
            registroPendienteStore = registroPendienteStore,
            hayInternet = { monitorConectividad.estaConectado.value }
        )
        val studyRepository = StudyRepository(
            studyDao = StudyDao(dbHelper),
            hayInternet = { monitorConectividad.estaConectado.value }
        )
        val archivoRepository = ArchivoRepository(applicationContext, ArchivoDao(dbHelper))

        setContent {
            Parcial2Theme {
                AppNavGraph(
                    userRepository = userRepository,
                    studyRepository = studyRepository,
                    archivoRepository = archivoRepository,
                    estaConectado = monitorConectividad.estaConectado
                )
            }
        }
    }

    override fun onDestroy() {
        if (::monitorConectividad.isInitialized) {
            monitorConectividad.detener()
        }
        super.onDestroy()
    }
}