package com.example.satelliteviewer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat

class AlarmService: Service()  {

    private var mediaPlayer: MediaPlayer? = null
    private val NOTIFICATION_ID = 123
    private val CHANNEL_ID = "AlarmChannel"

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        Log.e("satelite alarma", "llega para parar la alarma")

        if (intent?.action == "STOP_ALARM") {
            stopAlarm()
            return START_NOT_STICKY
            Log.e("satelite alarma", "se devuelve porque es STOP")
        }

        Log.e("satelite alarma", "SIGUE NO ES STOP")

        val satelliteName = intent?.getStringExtra("EXTRA_SATELLITE_NAME") ?: "Satélite_nombre"
        val alarmType = intent?.getStringExtra("EXTRA_ALARM_TYPE") ?: "default"
        val songId = intent?.getIntExtra("EXTRA_SONG_ID", R.raw.stop_vader) ?: R.raw.stop_vader


        Log.d("AlarmService", "Servicio de alarma iniciado para $satelliteName")

        //para llamar a la Activity AlarmActivity
        val activityIntent = Intent(this, AlarmActivity::class.java).apply {

            putExtra("EXTRA_SATELLITE_NAME", satelliteName)
            putExtra("EXTRA_ALARM_TYPE", alarmType)

            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(activityIntent)

        // crear el canal de notificación
        createNotificationChannel()

        // crear un intent para detener el servicio desde la notificación
        val stopIntent = Intent(this, AlarmService::class.java).apply {
            action = "STOP_ALARM"
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // para la notificación
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("¡Alarma de Pase de Satélite!")
            .setContentText("El satélite '$satelliteName' está pasando ahora.")
            .setSmallIcon(R.drawable.satelite)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(R.drawable.ic_stop_alarm, "Detener Alarma", stopPendingIntent)
            .build()


        startForeground(NOTIFICATION_ID, notification)

        startAlarmSound(alarmType)

        return START_NOT_STICKY
    }

    var checkCantina = R.raw.check_cantina
    var checkJulio = R.raw.check_julio
    var checkLenteja = R.raw.check_lenteja
    var checkRocky = R.raw.check_rocky
    var checkShake = R.raw.check_shake
    var checkWoodkid = R.raw.check_woodkid


    var startJulio = R.raw.start_julio
    var startJurasic = R.raw.start_jurassic
    var startLenteja = R.raw.start_lenteja
    var startSun = R.raw.start_sun
    var startTrompetillas = R.raw.start_trompetillas

    var aosInterestellar = R.raw.start_julio
    var aosJulio = R.raw.aos_julio
    var aosOdisea = R.raw.aos_odisea
    var aosStarwars = R.raw.aos_starwars
    var aosUtopia = R.raw.aos_utopia


    var stopInterestellar = R.raw.stop_interstellar
    var stopLenteja = R.raw.stop_lenteja
    var stopMatrix = R.raw.stop_matrix
    var stopResident = R.raw.stop_resident
    var stopVader = R.raw.stop_vader


    private fun startAlarmSound(alarmType: String) {

        Log.e("satelite alarma", "LLEGA AL MÉTODO")

        if (mediaPlayer == null) {

            val songToPlay = when (alarmType){

                "_check" -> {
                    Log.e("salite suena Check", "Satélite detectado. Usando canción de Check")
                    listOf(checkCantina, checkJulio, checkLenteja, checkRocky, checkShake, checkWoodkid).random()
                }
                "_start" -> {
                    Log.e("salite suena Start", "Satélite detectado. Usando canción de Start")
                    listOf(startJulio, startJurasic, startLenteja, startSun, startTrompetillas).random()
                }
                "_aos" -> {
                    Log.e("salite suena AOS", "Satélite detectado. Usando canción de AOS")
                    listOf(aosInterestellar, aosJulio, aosOdisea, aosStarwars, aosUtopia).random()
                }
                "_stop" -> {
                    Log.e("salite suena STOP", "Satélite detectado. Usando canción de Stop")
                    listOf(stopInterestellar, stopLenteja, stopMatrix, stopResident, stopVader).random()
                }
                else -> {
                    Log.e("salite suena ELSE", "No hay canción específica. Usando una al azar de la lista completa.")
                    listOf(stopVader).random() // Elige una canción al azar de la lista completa
                }

            }

            mediaPlayer = MediaPlayer.create(this, songToPlay)
            mediaPlayer?.isLooping = false
            mediaPlayer?.start()
            Log.d("satelite", "Música iniciada")
        }
    }

    private fun stopAlarm() {
        Log.d("satelite", "Deteniendo la alarma...")
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        stopForeground(true)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Canal de Alarmas de Satélite"
            val descriptionText = "Notificaciones para los pases de satélite"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAlarm() // se asegura de que el servicio se detiene si es destruido
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}