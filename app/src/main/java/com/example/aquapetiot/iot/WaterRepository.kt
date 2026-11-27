package com.example.aquapetiot.iot

import android.content.Context
import android.content.SharedPreferences

class WaterRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("aquapet_prefs", Context.MODE_PRIVATE)

    var nivelAgua: Int
        get() = prefs.getInt("nivel_agua", 85)
        set(value) = prefs.edit().putInt("nivel_agua", value.coerceIn(0, 100)).apply()

    var bombaActiva: Boolean
        get() = prefs.getBoolean("bomba_activa", false)
        set(value) = prefs.edit().putBoolean("bomba_activa", value).apply()

    var umbralAlerta: Int
        get() = prefs.getInt("umbral_alerta", 20)
        set(value) {
            if (value in IoTProtocol.MIN_THRESHOLD..IoTProtocol.MAX_THRESHOLD) {
                prefs.edit().putInt("umbral_alerta", value).apply()
            }
        }

    var diasMantenimiento: Int
        get() = prefs.getInt("dias_mantenimiento", 7)
        set(value) {
            if (value in IoTProtocol.MIN_MAINTENANCE_DAYS..IoTProtocol.MAX_MAINTENANCE_DAYS) {
                prefs.edit().putInt("dias_mantenimiento", value).apply()
            }
        }

    var diasDesdeRecambio: Int
        get() = prefs.getInt("dias_desde_recambio", 0)
        set(value) = prefs.edit().putInt("dias_desde_recambio", value.coerceAtLeast(0)).apply()

    var alertaNotificada: Boolean
        get() = prefs.getBoolean("alerta_notificada", false)
        set(value) = prefs.edit().putBoolean("alerta_notificada", value).apply()

    var autoConsumoActivo: Boolean
        get() = prefs.getBoolean("auto_consumo_activo", false)
        set(value) = prefs.edit().putBoolean("auto_consumo_activo", value).apply()
}