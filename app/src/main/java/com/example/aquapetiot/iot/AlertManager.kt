package com.example.aquapetiot.iot

data class AlertState(
    val criticalAlert: Boolean,
    val maintenanceDue: Boolean,
    val alertMessage: String?
)

class AlertManager {

    fun evaluarAlertas(
        nivelAgua: Int,
        umbralCritico: Int,
        diasDesdeRecambio: Int,
        diasMantenimiento: Int,
        bombaDetenidaPorSeguridad: Boolean
    ): AlertState {
        val esCritico = nivelAgua <= umbralCritico
        val requiereMantenimiento = diasDesdeRecambio >= diasMantenimiento

        val mensaje = when {
            bombaDetenidaPorSeguridad ->
                "ALERTA CRÍTICA: Nivel en $nivelAgua%. Bomba detenida automáticamente por seguridad."
            esCritico ->
                "ALERTA CRÍTICA: Nivel de agua bajo ($nivelAgua%). Rellena el tanque pronto."
            requiereMantenimiento ->
                "RECORDATORIO: Han pasado $diasDesdeRecambio días desde el último recambio. Se recomienda cambiar el agua y limpiar la fuente."
            else -> null
        }

        return AlertState(
            criticalAlert = esCritico,
            maintenanceDue = requiereMantenimiento,
            alertMessage = mensaje
        )
    }
}