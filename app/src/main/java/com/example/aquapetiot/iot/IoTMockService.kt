package com.example.aquapetiot.iot

import android.content.Context
import org.json.JSONObject
import java.util.Timer
import java.util.TimerTask

class IoTMockService(
    context: Context,
    private val alertManager: AlertManager = AlertManager()
) {
    val repository = WaterRepository(context)

    private val capacidadTotalMl = 2000
    private var bombaDetenidaPorSeguridad = false
    private var timerRestanteSeg = 0
    private var pumpTimer: Timer? = null

    fun ejecutarComando(rawCommand: String): String {
        val comando = rawCommand.trim()
        val partes = comando.split(":")
        val accion = partes[0].uppercase()
        val parametro = if (partes.size > 1) partes[1].trim() else ""

        return when (accion) {
            IoTProtocol.CMD_GET_STATUS, IoTProtocol.CMD_GET_WATER_LEVEL ->
                construirRespuesta("OK", IoTProtocol.OK_STATUS, "Estado consultado (modo simulación).")

            IoTProtocol.CMD_PUMP_ON -> activarBomba()

            IoTProtocol.CMD_PUMP_OFF -> {
                detenerBomba(porSeguridad = false)
                construirRespuesta("OK", IoTProtocol.OK_PUMP_OFF, "Bomba detenida manualmente.")
            }

            IoTProtocol.CMD_TOGGLE_PUMP -> {
                if (repository.bombaActiva) {
                    detenerBomba(porSeguridad = false)
                    construirRespuesta("OK", IoTProtocol.OK_PUMP_OFF, "Bomba detenida manualmente.")
                } else {
                    activarBomba()
                }
            }

            IoTProtocol.CMD_PUMP_TIMER -> iniciarTemporizadorBomba(parametro)

            IoTProtocol.CMD_CONSUME_WATER -> {
                val pct = if (parametro.isEmpty()) "15" else parametro
                procesarConsumo(pct)
            }

            IoTProtocol.CMD_CONSUME_SMALL -> procesarConsumo("5")

            IoTProtocol.CMD_LOG_WATER_CHANGE, IoTProtocol.CMD_REFILL_TANK -> {
                repository.nivelAgua = 100
                repository.diasDesdeRecambio = 0
                repository.alertaNotificada = false
                bombaDetenidaPorSeguridad = false
                construirRespuesta(
                    "OK",
                    IoTProtocol.OK_WATER_CHANGED,
                    "Recambio de agua registrado. Nivel al 100% y recordatorio reiniciado."
                )
            }

            IoTProtocol.CMD_SET_CONFIG -> actualizarConfiguracion(parametro)

            else -> construirError(IoTProtocol.ERR_UNKNOWN_CMD, "Comando no reconocido: $comando")
        }
    }

    private fun activarBomba(): String {
        if (repository.nivelAgua <= repository.umbralAlerta) {
            detenerBomba(porSeguridad = true)
            return construirError(
                IoTProtocol.ERR_LOW_WATER,
                "Bloqueo de seguridad: no se puede activar la bomba con nivel en ${repository.nivelAgua}% (mínimo requerido > ${repository.umbralAlerta}%)."
            )
        }
        repository.bombaActiva = true
        bombaDetenidaPorSeguridad = false
        return construirRespuesta("OK", IoTProtocol.OK_PUMP_ON, "Bomba activada correctamente.")
    }

    private fun iniciarTemporizadorBomba(param: String): String {
        val segundos = param.toIntOrNull()
        if (segundos == null || segundos !in IoTProtocol.MIN_TIMER_SEC..IoTProtocol.MAX_TIMER_SEC) {
            return construirError(
                IoTProtocol.ERR_INVALID_PARAM,
                "Temporizador inválido. Debe estar entre ${IoTProtocol.MIN_TIMER_SEC} y ${IoTProtocol.MAX_TIMER_SEC} segundos."
            )
        }
        if (repository.nivelAgua <= repository.umbralAlerta) {
            detenerBomba(porSeguridad = true)
            return construirError(
                IoTProtocol.ERR_LOW_WATER,
                "Bloqueo de seguridad: nivel insuficiente (${repository.nivelAgua}%) para iniciar temporizador."
            )
        }

        cancelarTimer()
        repository.bombaActiva = true
        bombaDetenidaPorSeguridad = false
        timerRestanteSeg = segundos

        pumpTimer = Timer().apply {
            scheduleAtFixedRate(object : TimerTask() {
                override fun run() {
                    if (timerRestanteSeg > 1 && repository.nivelAgua > repository.umbralAlerta && repository.bombaActiva) {
                        timerRestanteSeg--
                    } else {
                        detenerBomba(porSeguridad = repository.nivelAgua <= repository.umbralAlerta)
                    }
                }
            }, 1000L, 1000L)
        }

        return construirRespuesta(
            "OK",
            IoTProtocol.OK_TIMER_STARTED,
            "Bomba activada por $segundos segundos."
        )
    }

    private fun procesarConsumo(param: String): String {
        val porcentaje = param.toIntOrNull()
        if (porcentaje == null || porcentaje !in 1..100) {
            return construirError(
                IoTProtocol.ERR_INVALID_PARAM,
                "Valor de consumo inválido. Debe ser un entero entre 1 y 100."
            )
        }

        repository.nivelAgua = (repository.nivelAgua - porcentaje).coerceAtLeast(0)
        var mensaje = "Consumo de $porcentaje% registrado."

        if (repository.nivelAgua <= repository.umbralAlerta && repository.bombaActiva) {
            detenerBomba(porSeguridad = true)
            mensaje = "Nivel crítico alcanzado (${repository.nivelAgua}%): bomba detenida automáticamente por seguridad."
        }

        return construirRespuesta("OK", IoTProtocol.OK_CONSUMED, mensaje)
    }

    private fun actualizarConfiguracion(param: String): String {
        val valores = param.split(",")
        if (valores.size != 2) {
            return construirError(
                IoTProtocol.ERR_INVALID_PARAM,
                "Formato inválido. Use SET_CONFIG:<umbral>,<dias>."
            )
        }

        val nuevoUmbral = valores[0].trim().toIntOrNull()
        val nuevosDias = valores[1].trim().toIntOrNull()

        if (nuevoUmbral == null || nuevoUmbral !in IoTProtocol.MIN_THRESHOLD..IoTProtocol.MAX_THRESHOLD) {
            return construirError(
                IoTProtocol.ERR_INVALID_PARAM,
                "Umbral fuera de rango (${IoTProtocol.MIN_THRESHOLD}% a ${IoTProtocol.MAX_THRESHOLD}%)."
            )
        }
        if (nuevosDias == null || nuevosDias !in IoTProtocol.MIN_MAINTENANCE_DAYS..IoTProtocol.MAX_MAINTENANCE_DAYS) {
            return construirError(
                IoTProtocol.ERR_INVALID_PARAM,
                "Días de mantenimiento fuera de rango (${IoTProtocol.MIN_MAINTENANCE_DAYS} a ${IoTProtocol.MAX_MAINTENANCE_DAYS} días)."
            )
        }

        repository.umbralAlerta = nuevoUmbral
        repository.diasMantenimiento = nuevosDias

        if (repository.nivelAgua <= repository.umbralAlerta && repository.bombaActiva) {
            detenerBomba(porSeguridad = true)
        }

        return construirRespuesta(
            "OK",
            IoTProtocol.OK_CONFIG_SAVED,
            "Configuración guardada: umbral ${repository.umbralAlerta}%, mantenimiento cada ${repository.diasMantenimiento} días."
        )
    }

    private fun detenerBomba(porSeguridad: Boolean) {
        repository.bombaActiva = false
        bombaDetenidaPorSeguridad = porSeguridad
        cancelarTimer()
    }

    private fun cancelarTimer() {
        pumpTimer?.cancel()
        pumpTimer = null
        timerRestanteSeg = 0
    }

    private fun construirRespuesta(status: String, code: String, message: String): String {
        val alertas = alertManager.evaluarAlertas(
            repository.nivelAgua,
            repository.umbralAlerta,
            repository.diasDesdeRecambio,
            repository.diasMantenimiento,
            bombaDetenidaPorSeguridad
        )
        val mlActuales = (capacidadTotalMl * repository.nivelAgua) / 100

        val data = JSONObject().apply {
            put("level", repository.nivelAgua)
            put("ml", mlActuales)
            put("pump", repository.bombaActiva)
            put("pumpActive", repository.bombaActiva)
            put("timerRemainingSec", timerRestanteSeg)
            put("criticalThreshold", repository.umbralAlerta)
            put("maintenanceDays", repository.diasMantenimiento)
            put("daysSinceWaterChange", repository.diasDesdeRecambio)
            put("maintenanceDue", alertas.maintenanceDue)
            put("criticalAlert", alertas.criticalAlert)
            put("pumpSafetyStopped", bombaDetenidaPorSeguridad)
            put("alertMessage", alertas.alertMessage ?: JSONObject.NULL)
        }

        return JSONObject().apply {
            put("status", status)
            put("code", code)
            put("message", message)
            put("simulated", true)
            put("data", data)
        }.toString()
    }

    private fun construirError(code: String, message: String): String {
        return construirRespuesta("ERROR", code, message)
    }
}