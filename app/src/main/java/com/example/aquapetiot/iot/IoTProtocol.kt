package com.example.aquapetiot.iot

object IoTProtocol {
    // Comandos aceptados
    const val CMD_GET_STATUS = "GET_STATUS"
    const val CMD_GET_WATER_LEVEL = "GET_WATER_LEVEL"
    const val CMD_PUMP_ON = "PUMP_ON"
    const val CMD_PUMP_OFF = "PUMP_OFF"
    const val CMD_TOGGLE_PUMP = "TOGGLE_PUMP"
    const val CMD_PUMP_TIMER = "PUMP_TIMER"
    const val CMD_CONSUME_WATER = "CONSUME_WATER"
    const val CMD_CONSUME_SMALL = "CONSUME_SMALL"
    const val CMD_LOG_WATER_CHANGE = "LOG_WATER_CHANGE"
    const val CMD_REFILL_TANK = "REFILL_TANK"
    const val CMD_SET_CONFIG = "SET_CONFIG"

    // Códigos de éxito
    const val OK_STATUS = "OK_STATUS"
    const val OK_PUMP_ON = "OK_PUMP_ON"
    const val OK_PUMP_OFF = "OK_PUMP_OFF"
    const val OK_TIMER_STARTED = "OK_TIMER_STARTED"
    const val OK_CONSUMED = "OK_CONSUMED"
    const val OK_WATER_CHANGED = "OK_WATER_CHANGED"
    const val OK_CONFIG_SAVED = "OK_CONFIG_SAVED"

    // Códigos de error
    const val ERR_LOW_WATER = "ERR_LOW_WATER"
    const val ERR_INVALID_PARAM = "ERR_INVALID_PARAM"
    const val ERR_UNKNOWN_CMD = "ERR_UNKNOWN_CMD"

    // Rangos de validación
    const val MIN_THRESHOLD = 10
    const val MAX_THRESHOLD = 50
    const val MIN_MAINTENANCE_DAYS = 1
    const val MAX_MAINTENANCE_DAYS = 30
    const val MIN_TIMER_SEC = 5
    const val MAX_TIMER_SEC = 300
}