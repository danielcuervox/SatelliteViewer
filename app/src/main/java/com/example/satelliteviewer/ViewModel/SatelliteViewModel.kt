package com.example.satelliteviewer.ViewModel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.satelliteviewer.AlarmService
import com.example.satelliteviewer.AlarmSetter
import com.example.satelliteviewer.Model.ArrowsPass
import com.example.satelliteviewer.Model.ParametroConfig
import com.example.satelliteviewer.Model.PassoSatelite
import com.example.satelliteviewer.Model.parseXml
import com.example.satelliteviewer.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

class SatelliteViewModel(application: Application) : AndroidViewModel(application) {

    private val _satelliteData = MutableStateFlow<List<PassoSatelite>>(emptyList())
    //val satelliteData: StateFlow<List<PassoSatelite>> = _satelliteData.asStateFlow()

    private val _nextSatelliteTime = MutableStateFlow<String?>(null)
    val nextSatelliteTime: StateFlow<String?> = _nextSatelliteTime.asStateFlow()

    private val alarmSetter = AlarmSetter(application.applicationContext)


    val satelliteData: StateFlow<List<PassoSatelite>> = _satelliteData
        .map { rawPassList ->

            val nowInUtc = LocalDateTime.now(ZoneId.of("UTC"))

            rawPassList.filter { pass ->
                val passTime = parseUtcString(pass.startTimeAoS)
                passTime != null && passTime.isAfter(nowInUtc)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    //procesa el archivo xml
    fun processXmlFile(uri: Uri?) {
        val context = getApplication<Application>().applicationContext

        if (uri == null) {
            Toast.makeText(context, "No se seleccionó ningún archivo", Toast.LENGTH_SHORT).show()
            return
        }

        viewModelScope.launch {
            try {
                // lee el contenido del archivo XML desde el URI.
                val inputStream = context.contentResolver.openInputStream(uri)
                val xmlString = inputStream?.bufferedReader()?.use { it.readText() }

                if (xmlString != null) {
                    // parseXml ahora devuelve List<PassoSatelite>
                    val parsedData = parseXml(xmlString)

                    // actualiza el stateFlow
                    _satelliteData.value = parsedData

                    Toast.makeText(context, "XML cargado y procesado", Toast.LENGTH_SHORT).show()
                    saveFileInternally(context, uri, xmlString)

                } else {
                    // si está vacio no se puede leer
                    Toast.makeText(context, "Error al leer el archivo. Contenido vacío.", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                // Si ocurre cualquier error durante la lectura o el parseo
                Log.e("ViewModel", "Error al procesar el XML", e)
                Toast.makeText(context, "Error al procesar el XML: ${e.message}", Toast.LENGTH_LONG).show()
                e.printStackTrace()
            }
        }
    }

    //almacena el xml internamente para leerlo
    private fun saveFileInternally(context: Context, uri: Uri, content: String) {
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        val nombreArchivo = cursor?.use {
            val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            it.moveToFirst()
            it.getString(nameIndex)
        } ?: "satellite_pass_${System.currentTimeMillis()}.xml"

        val file = File(context.filesDir, nombreArchivo)
        file.writeText(content)
        Log.d("ViewModel", "Archivo guardado en: ${file.absolutePath}")
    }

    //para mostrar la hora local
    fun getCurrentLocalTime(): String {
        val outputFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
        return ZonedDateTime.now(ZoneId.systemDefault()).format(outputFormatter)
    }

    //para convertir a ZonaHoraria
    fun parseUtcString(dateTimeString: String): LocalDateTime? {

        return try {
            val format = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
            LocalDateTime.parse(dateTimeString, format)
        } catch (e: DateTimeParseException) {
            Log.e("parseUtcString", "Error parseando la fecha: $dateTimeString", e)
            null
        }

    }

    //FORMATEa el objeto loalDatetime a un string
    fun toLocalFormattedString(dateTime:LocalDateTime): String {

        return try {
            val outputFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd\nHH:mm:ss")
            dateTime.atZone(ZoneId.of("UTC"))
                .withZoneSameInstant(ZoneId.systemDefault())
                .format(outputFormatter)
        } catch (e: Exception) {
            "Invalid Date"
        }

    }

    // Pone la hora UTC en formato local de españa
    private fun String.toZonedDateTimeUtc(): ZonedDateTime? {
        return try {
            val formatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss").withZone(ZoneId.of("UTC"))
            ZonedDateTime.parse(this, formatter)
        } catch (e: Exception) {
            Log.e("toZonedDateTimeUtc", "Error al parsear la fecha UTC: $this", e)
            null
        }
    }

    //establece las alarmas de todd el turno
    fun selectSameShiftAlarms(chosenShift : String){

        var finalList = getListSelectedShift(chosenShift)


        if(!finalList.isEmpty()){

            for (sat in finalList){

                    val startTimeUtc = sat.startTimeAoS.toZonedDateTimeUtc()
                    val endTimeUtc = sat.endTimeLoS.toZonedDateTimeUtc()

                    //convierte la hora UTC en hora local
                    var spanishTime = startTimeUtc?.withZoneSameInstant(ZoneId.of("Europe/Madrid"))
                    var spanishEndTime = endTimeUtc?.withZoneSameInstant(ZoneId.of("Europe/Madrid"))
                    val nowInMadrid = ZonedDateTime.now(ZoneId.of("Europe/Madrid"))

                //formateo la fecha actual para que se muetre como si fuera el nombre
                val displayTime = spanishTime?.format(DateTimeFormatter.ofPattern("HH:mm:ss 'del' dd/MM")) ?: sat.satellite

                //que active la alarma sólo cuando sea un día mayor a la fecha actual
                if (spanishTime != null && spanishTime.isAfter(nowInMadrid)) {
                    val idBase = sat.satellite + sat.startTimeAoS

                    var uniqueIdAnteCheck =
                        (idBase + displayTime + "_check").hashCode().toLong()
                    var alarmTimeAnteCheck = spanishTime.minusMinutes(16)
                    alarmSetter.setAlamar(
                        alarmTimeAnteCheck,
                        displayTime,
                        "_check",
                        uniqueIdAnteCheck
                    )

                    val uniqueIdStart =
                        (idBase + displayTime + "_start").hashCode().toLong()
                    val alarmTimeStart = spanishTime.minusMinutes(6)
                    alarmSetter.setAlamar(alarmTimeStart, displayTime, "_start", uniqueIdStart)

                    val uniqueIdAvisoAos =
                        (idBase + displayTime + "_aos").hashCode().toLong()
                    val alarmTimeAvisoAos = spanishTime.minusMinutes(1)
                    alarmSetter.setAlamar(
                        alarmTimeAvisoAos,
                        displayTime,
                        "_aos",
                        uniqueIdAvisoAos
                    )
                }

                if (spanishEndTime != null && spanishEndTime.isAfter(nowInMadrid)) {

                    val idBase = sat.satellite + sat.startTimeAoS

                    val uniqueIdAvisoStop =
                        (idBase + displayTime + "_stop").hashCode().toLong()
                    val alarmTimeAvisoStop = spanishEndTime.minusMinutes(0)
                    alarmSetter.setAlamar(
                        alarmTimeAvisoStop,
                        displayTime,
                        "_stop",
                        uniqueIdAvisoStop
                    )

                }


            }
        }

    }

    //devuelve la lista de satélites que pasan en un turno mañana/tarde
    fun getListSelectedShift(chosenShift: String):List<PassoSatelite>{

        var listSatelliteFromXml = satelliteData.value
        var sortedList = mutableListOf<PassoSatelite>()


        for(sat in listSatelliteFromXml){

            val startTimeUtc = sat.startTimeAoS.toZonedDateTimeUtc()
            var spanishTime = startTimeUtc?.withZoneSameInstant(ZoneId.of("Europe/Madrid"))

            if(spanishTime != null){
                if (spanishTime.hour in 6..15 && (chosenShift == "mañana")){
                    sortedList.add(sat)
                }else if(spanishTime.hour in 13..22 && (chosenShift == "tarde")){
                    sortedList.add(sat)

                }else if(spanishTime.hour in 6..10 || spanishTime.hour in 18..22 && (chosenShift == "todoeldia")){
                    sortedList.add(sat)
                }

            }
        }

        return sortedList
    }

    //establece una alarma individual
    fun setIndivudualAlarm(pass:  PassoSatelite){

        val startTimeUtc = pass.startTimeAoS.toZonedDateTimeUtc()
        val endTimeUtc = pass.endTimeLoS.toZonedDateTimeUtc()

        var spanishTime = startTimeUtc?.withZoneSameInstant(ZoneId.of("Europe/Madrid"))
        var spanishEndTime = endTimeUtc?.withZoneSameInstant(ZoneId.of("Europe/Madrid"))

        val nowInMadrid = ZonedDateTime.now(ZoneId.of("Europe/Madrid"))
        val displayTime = spanishTime?.format(DateTimeFormatter.ofPattern("HH:mm:ss 'del' dd/MM")) ?: pass.satellite

        if(spanishTime != null && spanishTime.isAfter(nowInMadrid)){

            val idBase = pass.satellite + pass.startTimeAoS

            var uniqueIdAnteCheck = (idBase + displayTime + "_check").hashCode().toLong()
            var alarmTimeAnteCheck = spanishTime.minusMinutes(16)
            alarmSetter.setAlamar(alarmTimeAnteCheck, displayTime, "_check", uniqueIdAnteCheck)

            val uniqueIdStart = (idBase + displayTime + "_start").hashCode().toLong()
            val alarmTimeStart = spanishTime.minusMinutes(6)
            alarmSetter.setAlamar(alarmTimeStart, displayTime, "_start", uniqueIdStart)

            val uniqueIdAvisoAos = (idBase + displayTime + "_aos").hashCode().toLong()
            val alarmTimeAvisoAos = spanishTime.minusMinutes(1)
            alarmSetter.setAlamar(alarmTimeAvisoAos, displayTime, "_aos", uniqueIdAvisoAos)

            Log.e("satelite", "se establecen la alarma individual ${pass.startTimeAoS}")

        }


        if(spanishEndTime != null && spanishEndTime.isAfter(nowInMadrid)){

            val idBase = pass.satellite + pass.startTimeAoS

            val uniqueIdAvisoStop = (idBase + displayTime + "_stop").hashCode().toLong()
            val alarmTimeAvisoStop = spanishEndTime.minusMinutes(0)
            alarmSetter.setAlamar(alarmTimeAvisoStop, displayTime, "_stop",uniqueIdAvisoStop)

            Log.e("satelite alarmas fin", "se establecen FIN ALARMA ${pass.endTimeLoS}")

        }
    }

    fun stopAllSetAlarms(){

        val allPasses = satelliteData.value

        // lista de todos los passes
        for (pass in allPasses) {
            val idBase = pass.satellite + pass.startTimeAoS

            val startTimeUtc = pass.startTimeAoS.toZonedDateTimeUtc()
            val spanishTime = startTimeUtc?.withZoneSameInstant(ZoneId.of("Europe/Madrid"))
            val displayTime = spanishTime?.format(DateTimeFormatter.ofPattern("HH:mm:ss 'del' dd/MM")) ?: pass.satellite

            val alarmTypes = listOf("_check", "_start", "_aos", "_stop")


            for (type in alarmTypes) {

                val uniqueIdToCancel = (idBase + displayTime + type).hashCode().toLong()

                alarmSetter.cancelAlarm(uniqueIdToCancel)
            }
        }
        Log.e("alarma viewmodel", "Proceso de cancelación de alarmas finalizado.")

    }

    fun stopCurrentlyPlayingAlarm() {

        Log.d("satelite ViewModel", "Enviando orden para detener el AlarmService si está sonando.")

        val stopIntent = Intent(getApplication(), AlarmService::class.java).apply {
            action = "STOP_ALARM"
        }

        getApplication<Application>().startService(stopIntent)

    }



}