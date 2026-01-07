package com.example.satelliteviewer

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat.getSystemService
import com.example.satelliteviewer.AlarmReceiver
import java.time.ZonedDateTime

class AlarmSetter(private val context: Context) {


    private val alarmManager: AlarmManager by lazy {
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    }

    fun setAlamar(alarmTime: ZonedDateTime, satelliteName: String, alarmType: String, passId: Long){


        val intent = Intent(context, AlarmReceiver::class.java).apply {
            // Añadimos datos extra que el receptor necesitará para crear la notificación.
            putExtra("EXTRA_SATELLITE_NAME", alarmTime)
            putExtra("EXTRA_ALARM_TYPE", alarmType)
            putExtra("EXTRA_PASS_ID", passId.toInt())
        }

        // crea un PendingIntent. Es un token que le das al sistema operativo
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            passId.toInt(),
            intent,
            // Flag para indicar que si el PendingIntent ya existe, se actualice con el nuevo Intent.
            // Importante si el usuario reprograma una alarma.
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Comprosión que tiene permiso de alarmas (Android +12)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            Log.e("AlarmSetter", "No se tiene permiso para programar alarmas exactas.")
            // Por ahora, solo registramos el error.
            return
        }

        //acá progama la alarma
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,              // tipo de reloj: Hora UTC y despertar el móvil.
            alarmTime.toInstant().toEpochMilli(), // la hora de la alarma en milisegundos.
            pendingIntent                         // operación a ejecutar.
        )

        Log.i("AlarmSetter", "Alarma programada para '$satelliteName' a las $alarmTime con ID $passId")
    }

    fun cancelAlarm(passId: Long) {
        // Crea el mismo Intent y PendingIntent que usaste para crear la alarma.
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            passId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Cancela cualquier alarma asociada con este PendingIntent.
        alarmManager.cancel(pendingIntent)
        Log.i("AlarmSetter", "Alarma con ID $passId cancelada.")
    }



}