package com.example.parcial2.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

data class RegistroPendiente(
    val nombres: String,
    val apellidos: String,
    val email: String,
    val password: String
)

interface RegistroPendienteStore {
    fun guardar(registro: RegistroPendiente)
    fun obtener(): RegistroPendiente?
    fun limpiar()
}

/**
 * Almacena cifrado en disco un registro realizado sin conexión para enviarlo al servidor
 * apenas vuelva internet.
 */
class EncryptedRegistroPendienteStore(context: Context) : RegistroPendienteStore {

    private val prefs: SharedPreferences by lazy {
        val appContext = context.applicationContext
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        EncryptedSharedPreferences.create(
            PREFS_NAME,
            masterKeyAlias,
            appContext,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    override fun guardar(registro: RegistroPendiente) {
        prefs.edit()
            .putString(KEY_NOMBRES, registro.nombres)
            .putString(KEY_APELLIDOS, registro.apellidos)
            .putString(KEY_EMAIL, registro.email)
            .putString(KEY_PASSWORD, registro.password)
            .apply()
    }

    override fun obtener(): RegistroPendiente? {
        val email = prefs.getString(KEY_EMAIL, null) ?: return null
        val password = prefs.getString(KEY_PASSWORD, null) ?: return null
        val nombres = prefs.getString(KEY_NOMBRES, "").orEmpty()
        val apellidos = prefs.getString(KEY_APELLIDOS, "").orEmpty()
        return RegistroPendiente(
            nombres = nombres,
            apellidos = apellidos,
            email = email,
            password = password
        )
    }

    override fun limpiar() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREFS_NAME = "quiz_carabineros_registro_pendiente"
        const val KEY_NOMBRES = "nombres"
        const val KEY_APELLIDOS = "apellidos"
        const val KEY_EMAIL = "email"
        const val KEY_PASSWORD = "password"
    }
}
