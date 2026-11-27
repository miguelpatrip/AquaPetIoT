package com.example.aquapetiot.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AquaPetDbHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "aquapet_iot.db"
        private const val DATABASE_VERSION = 1

        // Tabla 1: Configuración
        private const val TABLE_CONFIG = "configuracion"
        // Tabla 2: Historial de eventos y recambios
        private const val TABLE_EVENTS = "historial_eventos"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_CONFIG (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                nombre_mascota TEXT NOT NULL,
                umbral_critico INTEGER NOT NULL,
                dias_mantenimiento INTEGER NOT NULL,
                ultimo_recambio_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_EVENTS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                fecha_hora TEXT NOT NULL,
                comando TEXT NOT NULL,
                nivel_agua INTEGER NOT NULL,
                estado TEXT NOT NULL,
                detalle TEXT NOT NULL
            )
            """.trimIndent()
        )

        // Valores iniciales por defecto
        val valoresIniciales = ContentValues().apply {
            put("id", 1)
            put("nombre_mascota", "Max")
            put("umbral_critico", 20)
            put("dias_mantenimiento", 7)
            put("ultimo_recambio_ms", System.currentTimeMillis())
        }
        db.insert(TABLE_CONFIG, null, valoresIniciales)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CONFIG")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_EVENTS")
        onCreate(db)
    }

    // Guardar configuración con validación de seguridad en backend
    fun guardarConfiguracion(nombre: String, umbral: Int, diasMantenimiento: Int): String {
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.isEmpty()) {
            return """{"status":"ERROR","code":"ERR_INVALID_PARAM","message":"El nombre de la mascota no puede estar vacío."}"""
        }
        if (umbral !in 10..50) {
            return """{"status":"ERROR","code":"ERR_INVALID_PARAM","message":"El umbral crítico debe estar entre 10% y 50%."}"""
        }
        if (diasMantenimiento !in 1..30) {
            return """{"status":"ERROR","code":"ERR_INVALID_PARAM","message":"Los días de mantenimiento deben estar entre 1 y 30."}"""
        }

        val db = writableDatabase
        val values = ContentValues().apply {
            put("nombre_mascota", nombreLimpio)
            put("umbral_critico", umbral)
            put("dias_mantenimiento", diasMantenimiento)
        }
        db.update(TABLE_CONFIG, values, "id = 1", null)

        return """{"status":"OK","code":"OK_CONFIG_SAVED","message":"Configuración guardada en SQLite."}"""
    }

    // Actualizar fecha del último recambio de agua
    fun registrarRecambioAgua(): String {
        val ahora = System.currentTimeMillis()
        val db = writableDatabase
        val values = ContentValues().apply {
            put("ultimo_recambio_ms", ahora)
        }
        db.update(TABLE_CONFIG, values, "id = 1", null)
        insertarEvento("LOG_WATER_CHANGE", 100, "OK", "Recambio de agua registrado manualmente")
        return """{"status":"OK","code":"OK_WATER_CHANGED","ultimoRecambioMs":$ahora}"""
    }

    // Leer configuración guardada en formato JSON
    fun obtenerConfiguracionJson(): String {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_CONFIG WHERE id = 1", null)
        val json = JSONObject()
        if (cursor.moveToFirst()) {
            val ultimoRecambio = cursor.getLong(cursor.getColumnIndexOrThrow("ultimo_recambio_ms"))
            val diasMantenimiento = cursor.getInt(cursor.getColumnIndexOrThrow("dias_mantenimiento"))
            val diasTranscurridos = ((System.currentTimeMillis() - ultimoRecambio) / (1000 * 60 * 60 * 24)).toInt()

            json.put("nombreMascota", cursor.getString(cursor.getColumnIndexOrThrow("nombre_mascota")))
            json.put("umbralCritico", cursor.getInt(cursor.getColumnIndexOrThrow("umbral_critico")))
            json.put("diasMantenimiento", diasMantenimiento)
            json.put("diasTranscurridos", diasTranscurridos)
            json.put("mantenimientoPendiente", diasTranscurridos >= diasMantenimiento)
        }
        cursor.close()
        return json.toString()
    }

    // Insertar un evento en el historial persistente
    fun insertarEvento(comando: String, nivelAgua: Int, estado: String, detalle: String) {
        val db = writableDatabase
        val fechaHora = SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault()).format(Date())
        val values = ContentValues().apply {
            put("fecha_hora", fechaHora)
            put("comando", comando)
            put("nivel_agua", nivelAgua)
            put("estado", estado)
            put("detalle", detalle)
        }
        db.insert(TABLE_EVENTS, null, values)
    }

    // Leer los últimos 50 eventos en formato JSON
    fun obtenerHistorialJson(): String {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_EVENTS ORDER BY id DESC LIMIT 50", null)
        val array = JSONArray()
        while (cursor.moveToNext()) {
            val item = JSONObject().apply {
                put("fechaHora", cursor.getString(cursor.getColumnIndexOrThrow("fecha_hora")))
                put("comando", cursor.getString(cursor.getColumnIndexOrThrow("comando")))
                put("nivelAgua", cursor.getInt(cursor.getColumnIndexOrThrow("nivel_agua")))
                put("estado", cursor.getString(cursor.getColumnIndexOrThrow("estado")))
                put("detalle", cursor.getString(cursor.getColumnIndexOrThrow("detalle")))
            }
            array.put(item)
        }
        cursor.close()
        return array.toString()
    }

    fun limpiarHistorial() {
        writableDatabase.delete(TABLE_EVENTS, null, null)
    }
}
