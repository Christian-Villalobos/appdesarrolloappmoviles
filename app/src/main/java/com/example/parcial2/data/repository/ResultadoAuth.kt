package com.example.parcial2.data.repository

import com.example.parcial2.domain.model.Usuario

// Resultado de registrar o iniciar sesión: éxito, en cola offline o error
sealed class ResultadoAuth {
    data class Exito(val usuario: Usuario, val token: String? = null) : ResultadoAuth()
    data class PendienteSync(val usuarioProvisional: Usuario, val mensaje: String) : ResultadoAuth()
    data class Error(val mensaje: String) : ResultadoAuth()
}

// Resultado de intentar sincronizar un registro guardado offline cuando vuelve la red
sealed class ResultadoSyncRegistro {
    data object NadaPendiente : ResultadoSyncRegistro()
    data class Sincronizado(val usuario: Usuario, val token: String) : ResultadoSyncRegistro()
    data class Descartado(val mensaje: String) : ResultadoSyncRegistro()
    data object SiguePendiente : ResultadoSyncRegistro()
}