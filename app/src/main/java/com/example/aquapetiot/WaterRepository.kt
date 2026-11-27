package com.example.aquapetiot

import android.content.Context
import android.content.SharedPreferences

class WaterRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("aquapet_prefs", Context.MODE_PRIVATE)

    var nivelAgua: Int
        get() = prefs.getInt("KEY_NIVEL_AGUA", 85)
        set(value) {
            prefs.edit().putInt("KEY_NIVEL_AGUA", value.coerceIn(0, 100)).apply()
        }

    var bombaActiva: Boolean
        get() = prefs.getBoolean("KEY_BOMBA_ACTIVA", true)
        set(value) {
            prefs.edit().putBoolean("KEY_BOMBA_ACTIVA", value).apply()
        }

    var umbralAlerta: Int
        get() = prefs.getInt("KEY_UMBRAL_ALERTA", 25)
        set(value) {
            prefs.edit().putInt("KEY_UMBRAL_ALERTA", value).apply()
        }

    var autoConsumoActivo: Boolean
        get() = prefs.getBoolean("KEY_AUTO_CONSUMO", false)
        set(value) {
            prefs.edit().putBoolean("KEY_AUTO_CONSUMO", value).apply()
        }

    var alertaNotificada: Boolean
        get() = prefs.getBoolean("KEY_ALERTA_NOTIFICADA", false)
        set(value) {
            prefs.edit().putBoolean("KEY_ALERTA_NOTIFICADA", value).apply()
        }

    val capacidadTotalMl = 2000

    fun consumirAgua(porcentaje: Int) {
        val nuevoNivel = (nivelAgua - porcentaje).coerceAtLeast(0)
        nivelAgua = nuevoNivel
        if (nuevoNivel <= 5) {
            bombaActiva = false
        }
    }

    fun rellenarTanque() {
        nivelAgua = 100
        bombaActiva = true
        alertaNotificada = false
    }

    fun toggleBomba() {
        if (nivelAgua > 5) {
            bombaActiva = !bombaActiva
        }
    }

    fun getEstadoJson(): String {
        val mlActuales = (capacidadTotalMl * nivelAgua) / 100
        return """{"status":"OK","level":$nivelAgua,"ml":$mlActuales,"pump":$bombaActiva,"mock":true}"""
    }
}