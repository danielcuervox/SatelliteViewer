package com.example.satelliteviewer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

class AlarmReceiver : BroadcastReceiver()  {

    override fun onReceive(context: Context, intent: Intent) {

        val satelliteName = intent.getStringExtra("EXTRA_SATELLITE_NAME") ?: "Satélite cercano"
        Log.d("AlarmReceiver", "Alarma recibida! Iniciando servicio para: $satelliteName")

        val alarmType = intent.getStringExtra("EXTRA_ALARM_TYPE") ?: "default"

        val serviceIntent = Intent(context, AlarmService::class.java).apply {
            putExtra("EXTRA_SATELLITE_NAME", satelliteName)
            putExtra("EXTRA_ALARM_TYPE", alarmType)
        }

        // Inicia el servicio en primer plano (foreground)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }
}