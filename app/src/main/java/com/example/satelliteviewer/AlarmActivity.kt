package com.example.satelliteviewer


import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity // ✅ 1. CAMBIA a ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels // ✅ 2. AÑADE este import para 'by viewModels()'
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ModifierLocalBeyondBoundsLayout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.satelliteviewer.ViewModel.SatelliteViewModel
import com.example.satelliteviewer.ui.theme.BlueIndraHeader

class AlarmActivity : ComponentActivity() {

    private val satelliteViewModel: SatelliteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val satelliteName = intent.getStringExtra("EXTRA_SATELLITE_NAME") ?: "Satélite Desconocido"
        val alarmType = intent.getStringExtra("EXTRA_ALARM_TYPE") ?: "Pase"

        setContent {
            RingingAlarmDialog(
                satelliteName = satelliteName,
                alarmType = alarmType,
                onStopClick = {

                    satelliteViewModel.stopCurrentlyPlayingAlarm()

                    Toast.makeText(this, "Alarma detenida", Toast.LENGTH_SHORT).show()

                    finish()
                }
            )
        }

    }
}

@Composable
fun RingingAlarmDialog(
    satelliteName: String,
    alarmType: String,
    onStopClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            //no hace nada hasta que la pare
        },
        modifier = Modifier
            .width(200.dp)
            .height(300.dp)
            .wrapContentHeight(),
        title = { Text("¡Alarma para '$alarmType'!") },

        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ){
                Image(
                    modifier = Modifier.size(100.dp),
                    painter = painterResource(id = R.drawable.ic_satellite_alarm),
                    contentDescription = "Alarma sonando"
                )
                Text("El satélite '$satelliteName' está en fase de '$alarmType'.")
            }

        },
        confirmButton = {
            Button(onClick = onStopClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BlueIndraHeader
                ) ) {
                Text("Parar Alarma")
            }
        }
    )
}