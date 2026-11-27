package com.example.aquapetiot

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.aquapetiot.iot.WaterRepository

class WaterMonitorService : Service() {

    private val channelMonitorId = "aquapet_monitor_channel"
    private val channelAlertId = "aquapet_alert_channel"
    private lateinit var repository: WaterRepository

    override fun onCreate() {
        super.onCreate()
        repository = WaterRepository(this)
        crearCanales()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val monitorNotification = NotificationCompat.Builder(this, channelMonitorId)
            .setContentTitle("AquaPet IoT (Modo Simulación)")
            .setContentText("Monitoreando nivel de agua: ${repository.nivelAgua}%")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .build()

        startForeground(1, monitorNotification)

        if (repository.nivelAgua <= repository.umbralAlerta && !repository.alertaNotificada) {
            mostrarAlertaCritica(repository.nivelAgua)
            repository.alertaNotificada = true
        }

        return START_STICKY
    }

    private fun mostrarAlertaCritica(nivel: Int) {
        val alertNotification = NotificationCompat.Builder(this, channelAlertId)
            .setContentTitle("🚨 ¡Nivel de agua crítico!")
            .setContentText("El tanque bajó a $nivel%. Rellena la fuente de tu mascota.")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(2, alertNotification)
    }

    private fun crearCanales() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val monitorChannel = NotificationChannel(
                channelMonitorId,
                "Monitoreo AquaPet",
                NotificationManager.IMPORTANCE_LOW
            )
            val alertChannel = NotificationChannel(
                channelAlertId,
                "Alertas Críticas AquaPet",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(monitorChannel)
            manager.createNotificationChannel(alertChannel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}