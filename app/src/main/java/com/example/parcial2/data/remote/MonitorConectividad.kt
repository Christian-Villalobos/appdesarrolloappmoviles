package com.example.parcial2.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Observa en tiempo real si el dispositivo cuenta con acceso a internet validado.
 */
class MonitorConectividad(context: Context) {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _estaConectado = MutableStateFlow(comprobarConexionActual())
    val estaConectado: StateFlow<Boolean> = _estaConectado.asStateFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _estaConectado.value = comprobarConexionActual()
        }

        override fun onLost(network: Network) {
            val redActiva = connectivityManager.activeNetwork
            _estaConectado.value = if (redActiva == null || redActiva == network) {
                false
            } else {
                comprobarConexionActual()
            }
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            _estaConectado.value = tieneInternet(networkCapabilities)
        }
    }

    init {
        connectivityManager.registerDefaultNetworkCallback(networkCallback)
    }

    /** Desregistra el callback para evitar fugas cuando se destruye el ciclo de vida asociado. */
    fun detener() {
        runCatching {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        }
    }

    private fun comprobarConexionActual(): Boolean {
        val redActiva = connectivityManager.activeNetwork ?: return false
        val capacidades = connectivityManager.getNetworkCapabilities(redActiva) ?: return false
        return tieneInternet(capacidades)
    }

    private fun tieneInternet(capacidades: NetworkCapabilities): Boolean =
        capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
