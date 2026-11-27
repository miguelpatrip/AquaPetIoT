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
import com.example.aquapetiot.iot.IoTMockService
import com.example.aquapetiot.iot.IoTProtocol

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
        webView.addJavascriptInterface(WebAppInterface(), "AndroidBridge")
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
            if (comando.startsWith(IoTProtocol.CMD_CONSUME_WATER) || comando == IoTProtocol.CMD_CONSUME_SMALL) {
                val nivel = iotService.repository.nivelAgua
                if (nivel <= iotService.repository.umbralAlerta && !iotService.repository.alertaNotificada) {
                    iniciarServicioSegundoPlano()
                }
            }
            return res
        }

        @JavascriptInterface
        fun notificarAlertaBaja(nivel: Int) {
            iniciarServicioSegundoPlano()
        }

        @JavascriptInterface
        fun guardarUmbral(umbral: Int) {
            if (umbral in IoTProtocol.MIN_THRESHOLD..IoTProtocol.MAX_THRESHOLD) {
                iotService.repository.umbralAlerta = umbral
            }
        }

        @JavascriptInterface
        fun setAutoConsumo(activo: Boolean) {
            iotService.repository.autoConsumoActivo = activo
        }
    }
}