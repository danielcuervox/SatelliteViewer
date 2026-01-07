package com.example.satelliteviewer.Model

import android.util.Log
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class ParametroConfig(
    val nombre: String = "",
    val valor: String = ""
)

data class PassoSatelite(
    var satellite : String = "",
    var station : String = "",
    var startTimeAoS : String = "",
    var endTimeLoS: String = "",
    var orbitNumber : String = "",
    var parametros: MutableList<ParametroConfig> = mutableListOf()
)

fun parseXml(content: String): List<PassoSatelite> {

    val listaPases = mutableListOf<PassoSatelite>()
    var currentPass: PassoSatelite? = null
    var currentTagName: String? = null
    var inParameter = false
    var tempParamName = ""
    var tempParamValue = ""


    try {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true
        val parser = factory.newPullParser()
        parser.setInput(content.reader())

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTagName = parser.name
                    when (currentTagName) {
                        "Pass_Schedule_Request" -> {
                            currentPass = PassoSatelite() // Crea el objeto PassoSatelite
                        }
                        "Parameter" -> {
                            if (currentPass != null) { // Si estamos dentro de un pase...
                                inParameter = true
                                tempParamName = ""
                                tempParamValue = ""
                            }
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    val text = parser.text.trim()
                    if (text.isNotEmpty()) {
                        if (inParameter) { //leyendo un parámetro...
                            when (currentTagName) {
                                "Name" -> tempParamName = text
                                "Value" -> tempParamValue = text
                            }
                        } else if (currentPass != null) { //  leyendo datos del pase...
                            when (currentTagName) {
                                "Satellite_Name" -> currentPass.satellite = text
                                "Requested_Antenna" -> currentPass.station = text
                                "Start_Time" -> currentPass.startTimeAoS = text
                                "End_Time" -> currentPass.endTimeLoS = text
                                "Orbit_Number" -> currentPass.orbitNumber = text
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "Parameter" -> {
                            // sl cerrar </Parameter>, añade el parámetro a la lista DEL PASE ACTUAL
                            if (inParameter && tempParamName.isNotEmpty()) {
                                currentPass?.parametros?.add(ParametroConfig(tempParamName, tempParamValue))
                            }
                            inParameter = false
                        }
                        "Pass_Schedule_Request" -> {
                            // añade el pase completo a la lista principal
                            currentPass?.let { listaPases.add(it) }
                            currentPass = null
                        }
                    }
                    currentTagName = null
                }
            }
            eventType = parser.next()
        }
    } catch (e: Exception) {
        Log.e("parseXml", "Error al parsear el XML con XmlPullParser", e)
    }

    Log.d("parseXml", "Parseo finalizado. Pases encontrados: ${listaPases.size}")

    return listaPases
}

