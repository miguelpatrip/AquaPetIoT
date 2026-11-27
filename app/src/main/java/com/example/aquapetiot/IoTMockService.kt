package com.example.aquapetiot

import android.content.Context

class IoTMockService(context: Context) {
    val repository = WaterRepository(context)

    fun ejecutarComando(comando: String): String {
        when (comando) {
            "CONSUME_WATER" -> repository.consumirAgua(15)
            "CONSUME_SMALL" -> repository.consumirAgua(5)
            "REFILL_TANK" -> repository.rellenarTanque()
            "TOGGLE_PUMP" -> repository.toggleBomba()
            "ENABLE_AUTO" -> repository.autoConsumoActivo = true
            "DISABLE_AUTO" -> repository.autoConsumoActivo = false
            "GET_WATER_LEVEL" -> { /* Solo consulta */ }
        }

        return repository.getEstadoJson()
    }
}