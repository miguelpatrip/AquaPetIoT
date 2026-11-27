package com.example.aquapetiot

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var iotService: IoTMockService

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            iniciarServicioSegundoPlano()
        } else {
            Toast.makeText(
                this,
                "Permiso denegado. Las alertas en segundo plano podrían no funcionar.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        iotService = IoTMockService(this)

        solicitarPermisosEIniciarServicio()

        val webView: WebView = findViewById(R.id.webView)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true

        // Conecta JavaScript con Kotlin
        webView.addJavascriptInterface(WebAppInterface(), "AndroidBridge")

        // Carga tu diseño de mascotas desde assets/index.html
        webView.loadUrl("file:///android_asset/index.html")
    }

    private fun solicitarPermisosEIniciarServicio() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                iniciarServicioSegundoPlano()
            } else {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            iniciarServicioSegundoPlano()
        }
    }

    private fun iniciarServicioSegundoPlano() {
        val serviceIntent = Intent(this, WaterMonitorService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
    }

    inner class WebAppInterface {
        @JavascriptInterface
        fun enviarComando(comando: String): String {
            val res = iotService.ejecutarComando(comando)
            if (comando == "CONSUME_WATER" || comando == "CONSUME_SMALL") {
                val nivel = iotService.repository.nivelAgua
                if (nivel <= iotService.repository.umbralAlerta && !iotService.repository.alertaNotificada) {
                    val serviceIntent = Intent(this@MainActivity, WaterMonitorService::class.java)
                    startService(serviceIntent)
                }
            }
            return res
        }

        @JavascriptInterface
        fun notificarAlertaBaja(nivel: Int) {
            // Manejado a nivel de servicio y persistencia
        }

        @JavascriptInterface
        fun guardarUmbral(umbral: Int) {
            iotService.repository.umbralAlerta = umbral
        }

        @JavascriptInterface
        fun setAutoConsumo(activo: Boolean) {
            iotService.repository.autoConsumoActivo = activo
        }
    }
}