package com.example.satelliteviewer

import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults.topAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.satelliteviewer.Model.ParametroConfig
import com.example.satelliteviewer.Model.PassoSatelite
import com.example.satelliteviewer.ViewModel.SatelliteViewModel
import com.example.satelliteviewer.ui.theme.BlueIndraHeader
import com.example.satelliteviewer.ui.theme.LabelBackGround
import com.example.satelliteviewer.ui.theme.White
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlin.text.format
import java.time.Duration
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextDecoration
import kotlinx.coroutines.isActive
import java.time.ZonedDateTime

import android.content.Intent
import android.net.Uri
import androidx.core.content.ContextCompat



class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)



        enableEdgeToEdge()
        setContent {

            SatelliteViewerTheme()

        }
    }

    fun checkOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            // Si no tenemos permiso, lanzamos un intent para que el usuario lo conceda
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
    }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SatelliteViewerTheme(satelliteViewModel: SatelliteViewModel = viewModel()){

    val infoCompleta by satelliteViewModel.satelliteData.collectAsState()
    var selectedPass by remember { mutableStateOf<PassoSatelite?>(null) }

    //para el FAB floatActionButton
    var isMenuExpanded by remember { mutableStateOf(false) }
    // Variables para controlar los diálogos. Las gestionamos aquí.
    var showADOnSatellite by remember { mutableStateOf(false) }
    var showAlarmOptionsDialog by remember { mutableStateOf(false) }
    var showStopAlarmDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        satelliteViewModel.processXmlFile(uri)
    }

    Scaffold(
        topBar = {
            Box(
                contentAlignment = Alignment.CenterStart
            ){
                Image(
                    painter = painterResource(id = R.drawable.header3),
                    contentDescription = "Fondo de la tarjeta",
                    modifier = Modifier
                        .fillMaxWidth() // Haz que ocupe todo el ancho
                        .matchParentSize(),
                    contentScale = ContentScale.Crop,
                )
                TopAppBar(
                    title = {
                        Text(
                        text= "",
                        textAlign = TextAlign.Center
                        )
                            },
                    colors = topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = White,
                    ),
                    //windowInsets = TopAppBarDefaults.windowInsets(),
                    modifier = Modifier.background(Color.Transparent)
                )
            }

        },

        floatingActionButton = {

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                AnimatedVisibility(visible = isMenuExpanded) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {

                        //--botón subir xml
                        MiniFab(
                            icon = painterResource(id = R.drawable.ic_load_arrow), // Un icono de archivo
                            label = "Cargar XML",
                            onClick = {
                                launcher.launch("text/xml")
                                isMenuExpanded = false
                            }
                        )

                        // --- botoón colocar alarmas
                        MiniFab(
                            icon = painterResource(id = R.drawable.ic_alarm_bell),
                            label = "Alarmas Turno",
                            onClick = {
                                if (infoCompleta.isNotEmpty()) {
                                    showAlarmOptionsDialog = true
                                } else {
                                    Toast.makeText(context, "Carga primero un archivo XML", Toast.LENGTH_SHORT).show()
                                }
                                isMenuExpanded = false
                            }
                        )
                        MiniFab( icon = painterResource(id = R.drawable.alarma_stop),
                            label = "Parar Alarmas",
                            onClick ={
                                showStopAlarmDialog = true
                                isMenuExpanded = false
                            })

                        MiniFab(
                            icon = painterResource(id = R.drawable.ic_permisos), // Necesitas un icono de permiso
                            label = "Permiso Pantalla",
                            onClick = {
                                // Buscamos la Activity desde el contexto para llamar a su método
                                val activity = context as? MainActivity
                                activity?.checkOverlayPermission()
                                isMenuExpanded = false
                            }
                        )
                    }
                }
                //botón que despliega la selección del xml y seleccionar turno
                FloatingActionButton(
                    onClick = {
                        isMenuExpanded = !isMenuExpanded
                    },
                    shape = RoundedCornerShape(16.dp),
                    containerColor = BlueIndraHeader
                ) {
                    Icon(
                        painter = if (isMenuExpanded) {
                            painterResource(id = R.drawable.ic_x_close)
                        } else {
                            painterResource(id = R.drawable.add_float_button)
                        },
                        //painterResource(id = R.drawable.add_float_button),
                        contentDescription = "Nueva Lista",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

        },

        floatingActionButtonPosition = FabPosition.End
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            if (infoCompleta.isEmpty()) {
                EmptyState()
            } else {
                // Si hay datos, muestra la LazyColumn con ellos.
                LazyColumnXml(
                    datosSatelites = infoCompleta,
                    satelliteViewModel = satelliteViewModel,
                    onSatelliteSelected = { receSatellite ->
                        selectedPass = receSatellite
                        showADOnSatellite = true
                    }
                )
            }

        }
    }

    if(showADOnSatellite && selectedPass != null){
        OptionsSatellite(
            onDismiss ={ showADOnSatellite = false },
            satelliteViewModel = satelliteViewModel,
            satellite = selectedPass!!
        )
    }


    // El diálogo para las alarmas de turno ahora se controla desde aquí
    if (showAlarmOptionsDialog) {
        ShiftAlarmDialog(
            onDismiss = { showAlarmOptionsDialog = false },
            onShiftSelected = { chosenShift ->

                satelliteViewModel.selectSameShiftAlarms(chosenShift)
                Toast.makeText(context, "Alarmas programadas para el turno", Toast.LENGTH_SHORT).show()
                showAlarmOptionsDialog = false
            }
        )
    }

    if(showStopAlarmDialog){
        StopAlarmDialog(
            onDismiss = { showStopAlarmDialog = false },
            onConfirm = {

                satelliteViewModel.stopAllSetAlarms()
                Toast.makeText(context, "Se han parado todas las alarmas" , Toast.LENGTH_SHORT).show()
                showStopAlarmDialog = false
            }
        )
    }

}



//se muestra cuando no hay un xml cargado
@Composable
fun EmptyState() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("No hay datos cargados.")
        Text("Usa el botón ➕ para cargar un archivo XML.")
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LazyColumnXml(datosSatelites: List<PassoSatelite>,
                  satelliteViewModel: SatelliteViewModel,
                  onSatelliteSelected: (PassoSatelite) -> Unit){

    val context = LocalContext.current

    var trigger by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(1000) // Espera un segundo
            trigger = LocalDateTime.now() // Actualiza el disparador
        }
    }

    val nextPass by remember(datosSatelites, trigger) {
        derivedStateOf {
            val nowInUtc = LocalDateTime.now(ZoneId.of("UTC"))
            datosSatelites
                .mapNotNull { pass -> satelliteViewModel.parseUtcString(pass.startTimeAoS)?.let { pass to it } }
                .filter { (_, startTime) -> startTime.isAfter(nowInUtc) }
                .minByOrNull { (_, startTime) -> startTime }
                ?.first
        }
    }

    var NextPassCountDown by remember {mutableStateOf("--:--:--")}
    var CurrentLocalTimeNow by remember {mutableStateOf("--:--:--")}
    var currentDateTime  = ""

    //para mostrar el countdown superior
    LaunchedEffect(nextPass, trigger) {
        if (nextPass == null) {
            NextPassCountDown = "No hay próximos pases"
            return@LaunchedEffect
        }

        //para el countDown
        nextPass?.let { pass ->
            val startTimeUtc = satelliteViewModel.parseUtcString(pass.startTimeAoS)

            if (startTimeUtc != null) {

                    val nowInUtc = LocalDateTime.now(ZoneId.of("UTC"))
                    val duration = Duration.between(nowInUtc, startTimeUtc)

                    if (duration.isNegative) {
                        NextPassCountDown = "PASSING"

                    }

                    val hours = duration.toHours()
                    val minutes = duration.toMinutes() % 60
                    val seconds = duration.seconds % 60

                    NextPassCountDown = String.format("%02d:%02d:%02d", hours, minutes, seconds)
                    //delay(1000)

            }
        }
    }

//    //para mostrar la hora actual
//    LaunchedEffect(Unit) {
//        while (isActive) {
//            CurrentLocalTimeNow = satelliteViewModel.getCurrentLocalTime()
//            // tiempo de actualización
//            delay(1000)
//        }
//    }

    LaunchedEffect(trigger) {
        CurrentLocalTimeNow = satelliteViewModel.getCurrentLocalTime()
    }

    //box q muestra el countdown del siguinte satélite
    Box(modifier = Modifier
        .fillMaxWidth()
        .background(color = BlueIndraHeader),contentAlignment = Alignment.Center){
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ){
            Text(fontSize = 20.sp,
                text="Next Pass: ${NextPassCountDown}",
                textAlign = TextAlign.Center,
                color = White)

            Text(fontSize = 10.sp,
                text="Current Local Time: ${CurrentLocalTimeNow}",
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = White)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        items(datosSatelites) { pasoSat ->

        currentDateTime = satelliteViewModel.parseUtcString(pasoSat.startTimeAoS)?.let { localDateTime ->
            satelliteViewModel.toLocalFormattedString(localDateTime)
        } ?: "Fecha inválida"

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .combinedClickable(
                        onClick = {
                            Toast.makeText(
                                context,
                                "Clic en: ${pasoSat.satellite}",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onLongClick = {
                            Toast.makeText(
                                context,
                                "Opciones para: ${currentDateTime}",
                                Toast.LENGTH_SHORT
                            ).show()
                            onSatelliteSelected(pasoSat)
                        }
                    ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            ) {

                Box(modifier = Modifier.fillMaxWidth()){
                        Image(
                            painter = painterResource(id = R.drawable.background),
                            contentDescription = "Fondo de la tarjeta",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit,
                        )

                        Column(modifier = Modifier.padding(16.dp)) {

                            Row(modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ){
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(
                                            color = White.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    LabelStyleColorSimple("Satellite:", pasoSat.satellite)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(
                                            color = White.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    LabelStyleColorSimple("Station:", pasoSat.station)
                                }
                            }


                            Spacer(modifier = Modifier.height(12.dp))

                            //segunda fila de fechas y hora
                            Row(
                                modifier = Modifier.fillMaxWidth(),

                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ){

                                val dateTimeStartFormatted = pasoSat.startTimeAoS.formatDateTime()
                                val dateTimeEndFormatted = pasoSat.endTimeLoS.formatDateTime()

                                LabelStyleColor("Local Time", currentDateTime)
                                LabelStyleColor("Start Time (AOS)", dateTimeStartFormatted, modifier = Modifier.weight(1f))
                                LabelStyleColor("End Time (LOS)", dateTimeEndFormatted,modifier = Modifier.weight(1f))

                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            //tercera fila
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ){
                                var duration = getPassDuration(pasoSat.startTimeAoS, pasoSat.endTimeLoS, satelliteViewModel)

                                LabelStyleColor("Orbit Nº", pasoSat.orbitNumber, modifier = Modifier.weight(1f))
                                LabelStyleColor("Duration", duration, modifier = Modifier.weight(1f))
                                LabelStyleColorElevation("Elevation", pasoSat.parametros, modifier = Modifier.weight(1f))
                                LabelStyleColorOperationSXG("Op. (S-X[G])",pasoSat.parametros)
                            }
                        }
                    }


            }
        }
    }


}

@Composable
fun MiniFab(
    icon: Painter,
    label: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Etiqueta de texto
        Card(
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = BlueIndraHeader),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Text(
                text = label,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                fontWeight = FontWeight.Bold,
                color = White
            )
        }

        // Botón pequeño
        FloatingActionButton(
            onClick = onClick,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(50.dp)
        ) {
            Icon(
                painter = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSecondary
            )
        }
    }
}

@Composable
fun StopAlarmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirmación") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Text("¿Deseas parar todas las alarmas?")

            }    },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Aceptar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}


@Composable
fun ShiftAlarmDialog(
    onDismiss: () -> Unit,
    onShiftSelected: (chosenShift: String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Seleccionar Turno") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                //botón para activar el turno de la mañana
                Button(
                    onClick = {
                        onShiftSelected("mañana")
                    },
                    modifier = Modifier
                        .padding(1.dp)
                        .height(100.dp)
                        .width(200.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BlueIndraHeader
                    )

                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            modifier = Modifier.size(60.dp),
                            painter = painterResource(id = R.drawable.ic_manana),
                            contentDescription = "imagen turno mañana"
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Mañana")
                    }
                }

                //botón para activar el turno de la tarde
                Button(

                    onClick = {
                        onShiftSelected("tarde")
                    },

                    modifier = Modifier
                        .padding(1.dp)
                        .height(100.dp)
                        .width(200.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BlueIndraHeader
                    )

                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            modifier = Modifier.size(60.dp),
                            painter = painterResource(id = R.drawable.ic_tarde),
                            contentDescription = "imagen turno tarde"
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Tarde")
                    }
                }

                //botón para activar el turno de FIN DE SEMANA
                Button(
                    onClick = {
                        onShiftSelected("todoeldia")
                    },
                    modifier = Modifier
                        .padding(1.dp)
                        .height(100.dp)
                        .width(200.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BlueIndraHeader
                    )

                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            modifier = Modifier.size(60.dp),
                            painter = painterResource(id = R.drawable.ic_findesemana),
                            contentDescription = "imagen todo el día"
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Todo el día")
                    }
                }

            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

//para establece una alarma individual
@Composable
fun OptionsSatellite(onDismiss: () -> Unit,
                     satelliteViewModel: SatelliteViewModel,
                     satellite : PassoSatelite){

    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = { Text("Alarmas") },
        text = {

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ){

                //activa la alarma de un solo satélite
                Button(

                    onClick = {
                        val passToAlarm = satellite!!
                        satelliteViewModel.setIndivudualAlarm(passToAlarm)
                        Toast.makeText(context, "Alarma programada para ${passToAlarm.startTimeAoS} + 1 - UTC", Toast.LENGTH_LONG).show()
                        onDismiss()
                    },

                    modifier = Modifier
                        .padding(1.dp)
                        .height(100.dp)
                        .width(200.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BlueIndraHeader
                    )

                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            modifier = Modifier.size(60.dp),
                            painter = painterResource(id = R.drawable.satelite),
                            contentDescription = "satélite individual"
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Activar para este satélite")
                    }
                }

            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                }
            ) {
                Text("Cancelar")
            }
        }

    )

}

//para mostrar los 2 atributos superiores
@Composable
fun LabelStyleColorSimple(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
            color = BlueIndraHeader,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .padding(horizontal = 4.dp, vertical = 4.dp)
        )

        Text(
            text = value,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

//para mostrar los datos normales
@Composable
fun LabelStyleColor(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        // etiqeuta
        Text(
            text = label,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
            color = BlueIndraHeader, // Letra azul
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .background(
                    color = LabelBackGround,
                    shape = RoundedCornerShape(4.dp)
                )
                .padding(horizontal = 4.dp, vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = value,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}


//para mostrar la elevación
@Composable
fun LabelStyleColorElevation(
    label: String,
    listaParameters: List<ParametroConfig>,
    modifier: Modifier = Modifier
) {

    var elevation = ""

    for (parameter in listaParameters){
        if (parameter.nombre.equals("Max_Elevation")) elevation = parameter.valor
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
            color = BlueIndraHeader, // Letra azul
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .background(
                    color = LabelBackGround,
                    shape = RoundedCornerShape(4.dp)
                )
                .padding(horizontal = 4.dp, vertical = 4.dp)
        )

        Text(
            text = elevation,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}


//para mostrar los colores de las fechas
@Composable
fun LabelStyleColorOperationSXG(label: String,
                                lista: List<ParametroConfig>
)
{

    var x_band = ""
    var x_band_uplink = ""
    var x_band_downlink = ""

    var imagenIzquierda : Int = R.drawable.red_up_down_r
    var imagenDerecha : Int = R.drawable.green_down_r


    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        //-----------------------modifier = modifier
    ) {
        // etiqeuta
        Text(
            text = label,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
            color = BlueIndraHeader, // Letra azul
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .background(
                    color = LabelBackGround,
                    shape = RoundedCornerShape(4.dp)
                )
                .padding(horizontal = 4.dp, vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(2.dp))


        for(item in lista){
            when(item.nombre){

                "X_Band" -> {
                    x_band = item.valor
                }
                "S_Band_Uplink" -> {
                    x_band_uplink = item.valor
                }
                "S_Band_Downlink" -> {
                    x_band_downlink = item.valor
                }
            }

        }

        //para la flecha de la derecha (flecha sola)
        if(x_band == "0"){
            imagenDerecha = R.drawable.red_down_r
        }

        //para la flecha doble
        if(x_band_uplink == "1" && x_band_downlink == "0"){
            imagenIzquierda = R.drawable.green_up_red_down_r
        }else if(x_band_uplink == "0" && x_band_downlink == "1"){
            imagenIzquierda = R.drawable.red_up_green_down_r
        }else if(x_band_uplink == "1" && x_band_downlink == "1"){
            imagenIzquierda = R.drawable.green_both
        }

        //Row con las dos imágenes
        Row(){
            Image(
                modifier = Modifier.size(40.dp),
                painter = painterResource(imagenIzquierda),
                contentDescription = "fleha x_band_up"
            )
            Image(
                modifier = Modifier.size(40.dp),
                painter = painterResource(imagenDerecha),
                contentDescription = "Flecha x_band"
            )
        }

    }
}


private fun String.formatDateTime(): String {
    //fecha de entrda
    val inputFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")

    // formato fecha de salida
    val outputFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss")

    return try {
        // parsear
        val dateTime = LocalDateTime.parse(this, inputFormatter)
        // formate a la cadena de salida
        dateTime.format(outputFormatter)
    } catch (e: DateTimeParseException) {
        Log.e("formatDateTime", "Error al formatear la fecha: $this", e)
        this
    }
}



private fun getPassDuration(startTimeAoS: String, endTimeLoS: String, satelliteViewModel: SatelliteViewModel): String {
    try {
        val startTime = satelliteViewModel.parseUtcString(startTimeAoS) ?: return "--:--"
        val endTime = satelliteViewModel.parseUtcString(endTimeLoS) ?: return "--:--"
        val duration = Duration.between(startTime, endTime)
        val minutes = duration.toMinutes()
        val seconds = duration.minusMinutes(minutes).seconds
        return String.format("%02d:%02d", minutes, seconds)
    } catch (e: Exception) {
        Log.e("pase", "Error calculando la duración", e)
        return "--:--"
    }
}
