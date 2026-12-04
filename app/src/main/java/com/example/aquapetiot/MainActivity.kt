package com.example.aquapetiot

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.aquapetiot.data.AquaPetDbHelper

class MainActivity : AppCompatActivity() {

    private val iotService = IoTMockService()
    private lateinit var dbHelper: AquaPetDbHelper

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = AquaPetDbHelper(this)

        val webView: WebView = findViewById(R.id.webView)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true

        // Conecta JavaScript con Kotlin
        webView.addJavascriptInterface(WebAppInterface(), "AndroidBridge")

        // Carga tu diseño de mascotas desde assets/index.html
        webView.loadUrl("file:///android_asset/index.html")
    }

    inner class WebAppInterface {
        @JavascriptInterface
        fun enviarComando(comando: String): String {
            return iotService.ejecutarComando(comando)
        }

        @JavascriptInterface
        fun notificarAlertaBaja(nivel: Int) {
            runOnUiThread {
                Toast.makeText(
                    this@MainActivity,
                    "¡Alerta AquaPet! El tanque bajó a $nivel%. Rellena la fuente.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        @JavascriptInterface
        fun guardarConfiguracion(nombre: String, umbral: Int, diasMantenimiento: Int): String {
            return dbHelper.guardarConfiguracion(nombre, umbral, diasMantenimiento)
        }

        @JavascriptInterface
        fun obtenerConfiguracion(): String {
            return dbHelper.obtenerConfiguracionJson()
        }

        @JavascriptInterface
        fun registrarRecambio(): String {
            return dbHelper.registrarRecambioAgua()
        }

        @JavascriptInterface
        fun guardarEvento(comando: String, nivel: Int, estado: String, detalle: String) {
            dbHelper.insertarEvento(comando, nivel, estado, detalle)
        }

        @JavascriptInterface
        fun obtenerHistorial(): String {
            return dbHelper.obtenerHistorialJson()
        }

        @JavascriptInterface
        fun limpiarHistorialDb() {
            dbHelper.limpiarHistorial()
        }
    }
}
