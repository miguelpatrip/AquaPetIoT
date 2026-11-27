package com.example.aquapetiot

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class WaterMonitorService : Service() {

    private lateinit var repository: WaterRepository
    private val handler = Handler(Looper.getMainLooper())
    private val checkIntervalMs = 4000L

    private val serviceChannelId = "aquapet_service_channel"
    private val alertChannelId = "aquapet_alerts_channel"

    private val serviceNotificationId = 2001
    private val alertNotificationId = 1001

    private val monitorRunnable = object : Runnable {
        override fun run() {
            if (repository.autoConsumoActivo) {
                if (repository.nivelAgua > 0) {
                    repository.consumirAgua(5)
                    comprobarYNotificarAlerta()
                }
            }
            handler.postDelayed(this, checkIntervalMs)
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = WaterRepository(this)
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = createForegroundNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    serviceNotificationId,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(
                    serviceNotificationId,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            }
        } else {
            startForeground(serviceNotificationId, notification)
        }

        handler.removeCallbacks(monitorRunnable)
        handler.post(monitorRunnable)

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(monitorRunnable)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

            val serviceChannel = NotificationChannel(
                serviceChannelId,
                "Monitoreo en Segundo Plano",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Mantiene activo el monitoreo de la fuente AquaPet"
            }

            val alertChannel = NotificationChannel(
                alertChannelId,
                "Alertas AquaPet",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones de nivel bajo de agua en la fuente AquaPet"
            }

            manager.createNotificationChannel(serviceChannel)
            manager.createNotificationChannel(alertChannel)
        }
    }

    private fun createForegroundNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, serviceChannelId)
            .setContentTitle("🐾 AquaPet IoT Activo")
            .setContentText("Monitoreando el nivel de agua en segundo plano...")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    fun comprobarYNotificarAlerta() {
        val nivel = repository.nivelAgua
        if (nivel <= repository.umbralAlerta && !repository.alertaNotificada) {
            repository.alertaNotificada = true
            lanzarNotificacionAlerta(nivel)
        }
    }

    private fun lanzarNotificacionAlerta(nivel: Int) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, alertChannelId)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("🚨 ¡Alerta AquaPet!")
            .setContentText("El tanque de agua bajó a $nivel%. Abre la app para rellenar la fuente.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            NotificationManagerCompat.from(this).notify(alertNotificationId, builder.build())
        } catch (_: SecurityException) {
        }
    }
}