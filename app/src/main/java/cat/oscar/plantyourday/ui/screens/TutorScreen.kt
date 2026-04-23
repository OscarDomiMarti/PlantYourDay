package cat.oscar.plantyourday.ui.screens

import android.os.Build
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import cat.oscar.plantyourday.data.CreateActivityRequest
import cat.oscar.plantyourday.R
import cat.oscar.plantyourday.data.ActivityResponse
import cat.oscar.plantyourday.data.Pictogram
import cat.oscar.plantyourday.data.CalendarTodoRequest
import cat.oscar.plantyourday.network.RetrofitClient
import cat.oscar.plantyourday.network.SessionManager
import cat.oscar.plantyourday.ui.components.UserPhotoImage
import cat.oscar.plantyourday.ui.viewmodel.TutorViewModel
import cat.oscar.plantyourday.ui.viewmodel.TutorViewModelFactory
import cat.oscar.plantyourday.data.StatsData
import cat.oscar.plantyourday.utils.formatHourLabel
import cat.oscar.plantyourday.utils.resolveUserConfig
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import retrofit2.HttpException
import java.net.URL
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID
import android.util.Log
import androidx.lifecycle.viewmodel.compose.viewModel

// ...existing code...

/**
 * Calcula la edad en años a partir de una fecha de nacimiento ISO 8601.
 * Formato esperado: "2015-05-20T00:00:00.000Z" (MongoDB / JSON).
 * Devuelve null si el String es nulo o no se puede parsear.
 */
@RequiresApi(Build.VERSION_CODES.O)
fun calcularEdad(birthday: String?): Int? {
    if (birthday.isNullOrBlank()) return null
    return try {
        val fechaNacimiento = LocalDate.parse(
            birthday.substringBefore("T")          // "2015-05-20"
        )
        Period.between(fechaNacimiento, LocalDate.now()).years
    } catch (_: Exception) {
        null
    }
}

data class TareaAgenda(
    val idPrincipal: Int,
    val pasos: List<Int> = emptyList(),
    val nombre: String = "",
    val coverUrl: String? = null,
    val pasosUrls: List<String> = emptyList(),
    val actionId: String? = null,
    val validated: Boolean = false,
    val done: Boolean = false,
    val stepsDone: Int = 0,
    val stepsTodo: Int = 0,
    val pasosNombres: List<String> = emptyList()
)

data class Plantilla(
    val id: Int,
    val nombre: String,
    val tareas: Map<String, TareaAgenda>
)

data class PlantillaPasos(
    val id: Int,
    val nombre: String,
    val pasos: List<Int>
)

private const val DEFAULT_PROFILE_IMAGE_URL =
    "https://wallpapers.com/images/hd/blank-default-pfp-wue0zko1dfxs9z2c.jpg"

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun CalendarioSemanal(
    diaSeleccionado: LocalDate,
    onDiaSeleccionado: (LocalDate) -> Unit
) {
    val hoy = LocalDate.now()
    val diasSemana = (0..6).map { hoy.plusDays(it.toLong()) }

    // Mes y aÃ±o del dÃ­a seleccionado como encabezado
    val mesAnio = diaSeleccionado.month
        .getDisplayName(TextStyle.FULL, Locale.getDefault())
        .replaceFirstChar { it.uppercase() } + " ${diaSeleccionado.year}"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(vertical = 12.dp)
    ) {
        // â”€â”€ Encabezado con mes/aÃ±o â”€â”€
        Text(
            text = mesAnio,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF2D3748),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // â”€â”€ Fila de dÃ­as â”€â”€
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            items(diasSemana) { dia ->
                val nombreDia = dia.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                    .replaceFirstChar { it.uppercase() }
                val numeroDia = dia.dayOfMonth
                val esHoy = dia == hoy
                val esSeleccionado = dia == diaSeleccionado

                val fondoColor = when {
                    esSeleccionado -> Color(0xFF5B8DEF)
                    esHoy -> Color(0xFFE8F0FE)
                    else -> Color(0xFFF7F8FA)
                }
                val textoColorDia = when {
                    esSeleccionado -> Color.White.copy(alpha = 0.85f)
                    else -> Color(0xFF8893A7)
                }
                val textoColorNum = when {
                    esSeleccionado -> Color.White
                    esHoy -> Color(0xFF5B8DEF)
                    else -> Color(0xFF2D3748)
                }

                Column(
                    modifier = Modifier
                        .width(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(fondoColor)
                        .clickable { onDiaSeleccionado(dia) }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = nombreDia,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = textoColorDia,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    // NÃºmero dentro de un cÃ­rculo
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                color = if (esSeleccionado) Color.White.copy(alpha = 0.2f)
                                else Color.Transparent,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$numeroDia",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = textoColorNum
                        )
                    }
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeleccionFechaScreen(alumno: Alumno, onFechaSeleccionada: (LocalDate) -> Unit, onBack: () -> Unit) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            stringResource(R.string.select_date),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            alumno.nombre,
                            fontSize = 13.sp,
                            color = Color(0xFF8893A7)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, stringResource(R.string.back_desc), tint = Color(0xFF2D3748))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        containerColor = Color(0xFFF0F4F8)
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ── DatePicker dentro de una card blanca ──
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                DatePicker(
                    state = datePickerState,
                    modifier = Modifier.padding(8.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Botón de confirmación ──
            Button(
                onClick = {
                    val selectedDateMillis = datePickerState.selectedDateMillis
                    if (selectedDateMillis != null) {
                        val localDate = LocalDate.ofEpochDay(selectedDateMillis / (24 * 60 * 60 * 1000))
                        onFechaSeleccionada(localDate)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF5B8DEF)
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 4.dp,
                    pressedElevation = 8.dp
                )
            ) {
                Icon(
                    Icons.Default.CalendarToday,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(R.string.view_schedule),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

// Main Tutor Screen
@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TutorScreen(onLogout: () -> Unit) {
    val context = LocalContext.current
    val viewModel: TutorViewModel = viewModel(factory = TutorViewModelFactory(context))

    var alumnoSeleccionado by remember { mutableStateOf<Alumno?>(null) }
    var fechaSeleccionada by remember { mutableStateOf<LocalDate?>(null) }
    var configAlumno by remember { mutableStateOf<Alumno?>(null) }
    var alumnoParaEstadisticas by remember { mutableStateOf<Alumno?>(null) }

    val isLoadingAlumnos by viewModel.isLoading.collectAsState()
    val errorCargaAlumnos by viewModel.errorMessage.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.cargarAlumnos()
    }

    when {
        configAlumno != null -> {
            UserConfigScreen(
                alumno = configAlumno!!,
                onBack = {
                    configAlumno = null
                    alumnoSeleccionado = null
                    fechaSeleccionada = null
                }
            )
        }

        alumnoParaEstadisticas != null -> {
            val stats by viewModel.statsMap.collectAsState()
            StatsScreen(
                alumno = alumnoParaEstadisticas!!,
                stats = stats[alumnoParaEstadisticas!!.id],
                onBack = { alumnoParaEstadisticas = null }
            )
        }

        alumnoSeleccionado == null -> {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(stringResource(R.string.tutor_panel)) },
                        actions = {
                            IconButton(onClick = onLogout) {
                                Icon(Icons.Default.ExitToApp, stringResource(R.string.exit), tint = Color.Red)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
                    )
                },
                containerColor = Color(0xFFF0F4F8)
            ) { padding ->
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                ) {
                    // ── Saludo superior ──
                    Text(
                        text = stringResource(R.string.hello_user, viewModel.nombreTutor),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2D3748),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                    )

                    if (isLoadingAlumnos) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    errorCargaAlumnos?.let { mensaje ->
                        Text(
                            text = mensaje,
                            color = Color.Red,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // ── Cuadrícula de 2 columnas ──
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(viewModel.listaAlumnos.size) { index ->
                            val alumno = viewModel.listaAlumnos[index]
                            val stats by viewModel.statsMap.collectAsState()
                            ItemAlumno(
                                alumno = alumno,
                                stats = stats[alumno.id],
                                onClick = { alumnoSeleccionado = alumno },
                                onConfigClick = { configAlumno = alumno },
                                onStatsClick = { alumnoParaEstadisticas = alumno },
                                onResetClick = {
                                    viewModel.resetReward(alumno.id) { success ->
                                        if (success) {
                                            Toast.makeText(context, R.string.reward_reset_success, Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, R.string.reward_reset_error, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        alumnoSeleccionado != null && fechaSeleccionada == null -> {
            SeleccionFechaScreen(
                alumno = alumnoSeleccionado!!,
                onFechaSeleccionada = { fecha -> fechaSeleccionada = fecha },
                onBack = { alumnoSeleccionado = null }
            )
        }

        else -> {
            HorarioScreen(
                alumno = alumnoSeleccionado!!,
                fecha = fechaSeleccionada!!,
                onBack = { fechaSeleccionada = null }
            )
        }
    }
}

// Dialog for adding new student
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogNuevoAlumno(
    onDismiss: () -> Unit,
    onGuardar: (nombre: String, edad: Int) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var edadText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_new_student)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.enter_student_info))
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text(stringResource(R.string.name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = edadText,
                    onValueChange = { edadText = it },
                    label = { Text(stringResource(R.string.age_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val edad = edadText.toIntOrNull() ?: 0
                    if (nombre.isNotBlank()) {
                        onGuardar(nombre, edad)
                    }
                },
                enabled = nombre.isNotBlank() && edadText.isNotBlank()
            ) {
                Text(stringResource(R.string.add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

// Schedule Screen for Student
@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HorarioScreen(alumno: Alumno, fecha: LocalDate, onBack: () -> Unit) {
    val context = LocalContext.current
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    val fechaFormateada = fecha.format(formatter)

    var diaSeleccionado by remember { mutableStateOf(fecha) }
    val agendaPorDia = remember { mutableStateMapOf<LocalDate, MutableMap<String, TareaAgenda>>() }
    val plantillas = remember { mutableStateListOf<Plantilla>() }
    val plantillasPasos = remember { mutableStateListOf<PlantillaPasos>() }

    var showEditor by remember { mutableStateOf(false) }
    var horaSeleccionada by remember { mutableStateOf("") }
    var showDialogoPlantillas by remember { mutableStateOf(false) }
    var showDialogoGuardarPlantilla by remember { mutableStateOf(false) }

    var isLoadingSchedule by remember { mutableStateOf(false) }
    var scheduleError by remember { mutableStateOf<String?>(null) }
    var currentDayId by remember { mutableStateOf<String?>(null) }
    var userConfig by remember(alumno.id) { mutableStateOf(resolveUserConfig(null)) }

    val coroutineScope = rememberCoroutineScope()

    val agendaActual = agendaPorDia.getOrPut(diaSeleccionado) { mutableStateMapOf() }
    val horasVisibles by remember(userConfig.visibleHourRange) {
        derivedStateOf { userConfig.visibleHourRange.toList() }
    }

    LaunchedEffect(alumno.id) {
        try {
            val response = RetrofitClient.instance.getUserConfig(alumno.id)
            userConfig = resolveUserConfig(response.data.takeIf { response.successful == true })
        } catch (_: Exception) {
            userConfig = resolveUserConfig(null)
        }
    }

    // ── Cargar actividades del backend al cambiar de día ──
    val apiDateFormatter = remember { DateTimeFormatter.ofPattern("dd-MM-yyyy") }

    LaunchedEffect(diaSeleccionado) {
        isLoadingSchedule = true
        scheduleError = null
        currentDayId = null
        try {
            val dateForApi = diaSeleccionado.format(apiDateFormatter)
            val userId = alumno.id

            Log.d("HorarioScreen", "📅 GET /calendar/$userId?d=$dateForApi")

            val response = RetrofitClient.instance.getActivitiesForDay(userId, dateForApi)

            if (response.successful) {
                val dayApi = response.data?.days?.firstOrNull()
                currentDayId = dayApi?.id
                val todos = dayApi?.todo.orEmpty()
                val newAgenda = mutableStateMapOf<String, TareaAgenda>()

                for (todo in todos) {
                    val horaKey = String.format("%02d:00", todo.hourFrom)

                    // Extraer ID de pictograma ARASAAC de la URL del cover
                    val coverId = todo.activity.cover
                        ?.trimEnd('/')
                        ?.substringAfterLast('/')
                        ?.toIntOrNull() ?: 0

                    // Extraer IDs de pictogramas de las URLs de los pasos
                    val stepIds = todo.activity.pictograms.mapNotNull { picto ->
                        picto.url
                            .trimEnd('/')
                            .substringAfterLast('/')
                            .toIntOrNull()
                    }

                    newAgenda[horaKey] = TareaAgenda(
                        idPrincipal = coverId,
                        pasos = stepIds,
                        nombre = todo.activity.name,
                        coverUrl = todo.activity.cover,
                        pasosUrls = todo.activity.pictograms.map { it.url },
                        actionId = todo.actionId,
                        validated = todo.validated,
                        done = todo.done,
                        stepsDone = todo.stepsDone,
                        stepsTodo = todo.stepsTodo,
                        pasosNombres = todo.activity.pictograms.map { it.name }
                    )
                    Log.d("HorarioScreen", "✅ Actividad mapeada: $horaKey → ${todo.activity.name} (cover=$coverId, ${stepIds.size} pasos)")
                }

                agendaPorDia[diaSeleccionado] = newAgenda
                Log.d("HorarioScreen", "🎉 ${newAgenda.size} actividades cargadas para $dateForApi  dayId=$currentDayId")
            } else {
                scheduleError = response.message ?: context.getString(R.string.api_error_schedule)
                Log.e("HorarioScreen", "❌ API error: ${response.message}")
            }
        } catch (e: HttpException) {
            val body = e.response()?.errorBody()?.string().orEmpty()
            scheduleError = context.getString(R.string.http_error_code, e.code())
            Log.e("HorarioScreen", "❌ HttpException ${e.code()}: $body", e)
        } catch (e: Exception) {
            scheduleError = e.message ?: context.getString(R.string.connection_error_generic)
            Log.e("HorarioScreen", "❌ Error cargando horario: ${e.message}", e)
        } finally {
            isLoadingSchedule = false
        }
    }

    var isValidatingAll by remember { mutableStateOf(false) }

    val allValidated = agendaActual.values.let { tasks ->
        tasks.isNotEmpty() && tasks.all { it.validated }
    }

    val hasAnyTask = agendaActual.values.any { it.actionId != null }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            alumno.nombre,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color(0xFF2D3748)
                        )
                        Text(
                            fechaFormateada,
                            fontSize = 13.sp,
                            color = Color(0xFF8893A7)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, stringResource(R.string.back_desc), tint = Color(0xFF2D3748))
                    }
                },
                actions = {
                    if (hasAnyTask) {
                        if (isValidatingAll) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .size(32.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF5B8DEF)
                            )
                        } else {
                            val bgColor = if (allValidated) Color(0xFF4CAF50) else Color(0xFFE0E0E0)
                            val iconColor = if (allValidated) Color.White else Color(0xFFBDBDBD)
                            val borderColor = if (allValidated) Color(0xFF388E3C) else Color(0xFFCBD5E1)

                            Box(
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(bgColor)
                                    .border(2.dp, borderColor, CircleShape)
                                    .clickable {
                                        if (currentDayId != null) {
                                            isValidatingAll = true
                                            coroutineScope.launch {
                                                try {
                                                    val tareasConAccion = agendaActual.entries
                                                        .filter { it.value.actionId != null && !it.value.validated }

                                                    for ((hora, tarea) in tareasConAccion) {
                                                        try {
                                                            val response = RetrofitClient.instance.validateActivity(
                                                                dayId = currentDayId!!,
                                                                activityId = tarea.actionId!!
                                                            )
                                                            if (response.isSuccessful) {
                                                                agendaActual[hora] = tarea.copy(validated = true)
                                                            }
                                                        } catch (e: Exception) {
                                                            Log.e("HorarioScreen", "Error validando $hora: ${e.message}")
                                                        }
                                                    }
                                                } finally {
                                                    isValidatingAll = false
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DoneAll,
                                    contentDescription = stringResource(R.string.validate_all_day),
                                    tint = iconColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF0F4F8)
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {

            // Indicador de carga mientras se obtienen actividades del backend
            if (isLoadingSchedule) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF5B8DEF)
                        )
                        Text(stringResource(R.string.loading_schedule), color = Color(0xFF8893A7), fontSize = 14.sp)
                    }
                }
            }

            // Banner de error si falla la carga
            scheduleError?.let { errorMsg ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Warning, null, tint = Color(0xFFEF4444), modifier = Modifier.size(20.dp))
                        Text(errorMsg, color = Color(0xFFDC2626), fontSize = 13.sp, modifier = Modifier.weight(1f))
                    }
                }
            }

            // ── Franjas horarias ──
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
            items(horasVisibles) { hour ->
                val hora = String.format("%02d:00", hour)
                val textoHora = formatHourLabel(hour, userConfig.viewTimeRange)
                val tarea = agendaActual[hora]
                val cardColor = when {
                    tarea == null -> Color.White.copy(alpha = 0.7f)
                    tarea.done || (tarea.stepsTodo > 0 && tarea.stepsDone >= tarea.stepsTodo) ->
                        Color(0xFFE8F5E9) // green tint – completed
                    tarea.stepsTodo > 0 && tarea.stepsDone < tarea.stepsTodo ->
                        Color(0xFFFDECEC) // red tint – steps pending
                    else -> Color.White
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clickable {
                            horaSeleccionada = hora
                            showEditor = true
                        },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = cardColor
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = if (tarea != null) 2.dp else 0.dp
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // ── Columna de la hora ──
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .fillMaxHeight()
                                .background(
                                    Color(0xFFF0F4F8),
                                    RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                textoHora,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color(0xFF5B8DEF)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // ── Contenido de la actividad ──
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            val tarea = agendaActual[hora]
                            if (tarea != null) {
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AsyncImage(
                                            model = tarea.coverUrl
                                                ?: "https://api.arasaac.org/api/pictograms/${tarea.idPrincipal}",
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFFF7F8FA))
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = tarea.nombre.ifBlank { stringResource(R.string.activity_label) },
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 15.sp,
                                            color = Color(0xFF2D3748)
                                        )
                                    }
                                    if (tarea.pasos.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(stringResource(R.string.steps_label), fontSize = 10.sp, color = Color(0xFF8893A7))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            tarea.pasos.forEachIndexed { idx, pasoId ->
                                                AsyncImage(
                                                    model = tarea.pasosUrls.getOrNull(idx)
                                                        ?: "https://api.arasaac.org/api/pictograms/$pasoId",
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                )
                                                if (idx < tarea.pasos.lastIndex) {
                                                    Icon(
                                                        Icons.Default.ArrowForward, null,
                                                        Modifier.size(10.dp),
                                                        tint = Color(0xFFCBD5E1)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = null,
                                        tint = Color(0xFFCBD5E1),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        stringResource(R.string.add_activity),
                                        color = Color(0xFFAEB8C8),
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        // ── Botón redondo de validación ──
                        val tarea = agendaActual[hora]
                        if (tarea != null) {
                            var isValidated by remember(diaSeleccionado, hora, tarea.validated) {
                                mutableStateOf(tarea.validated)
                            }
                            var isValidating by remember { mutableStateOf(false) }

                            if (isValidating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp).padding(start = 8.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF5B8DEF)
                                )
                            } else {
                                val bgColor = if (isValidated) Color(0xFF4CAF50) else Color(0xFFE0E0E0)
                                val iconColor = if (isValidated) Color.White else Color(0xFFBDBDBD)

                                Box(
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(bgColor)
                                        .border(
                                            width = 2.dp,
                                            color = if (isValidated) Color(0xFF388E3C) else Color(0xFFCBD5E1),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            if (currentDayId != null && tarea.actionId != null) {
                                                val newState = !isValidated
                                                isValidating = true
                                                coroutineScope.launch {
                                                    try {
                                                        val response = RetrofitClient.instance.validateActivity(
                                                            dayId = currentDayId!!,
                                                            activityId = tarea.actionId
                                                        )
                                                        if (response.isSuccessful) {
                                                            isValidated = newState
                                                            agendaActual[hora] = tarea.copy(validated = newState)
                                                            Log.d("HorarioScreen", if (newState) "✅ Actividad validada: $hora" else "↩️ Validación retirada: $hora")
                                                        } else {
                                                            Log.e("HorarioScreen", "❌ Error validando: ${response.code()}")
                                                            withContext(Dispatchers.Main) {
                                                                Toast.makeText(context, "Error: ${response.code()}", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    } catch (e: Exception) {
                                                        Log.e("HorarioScreen", "❌ Error validando actividad: ${e.message}", e)
                                                        withContext(Dispatchers.Main) {
                                                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                                        }
                                                    } finally {
                                                        isValidating = false
                                                    }
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = iconColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    if (showEditor) {
        DialogEditorTarea(
            hora = horaSeleccionada,
            tareaPrevia = agendaActual[horaSeleccionada],
            plantillasPasos = plantillasPasos,
            dayId = currentDayId,
            userId = alumno.id,
            calendarId = alumno.calendarId,
            dateForApi = diaSeleccionado.format(apiDateFormatter),
            onDismiss = { showEditor = false },
            onGuardar = { nuevaTarea ->
                agendaActual[horaSeleccionada] = nuevaTarea
                showEditor = false
            }
        )
    }

    if (showDialogoGuardarPlantilla) {
        DialogGuardarPlantilla(
            agenda = agendaActual.toMap(),
            onDismiss = { showDialogoGuardarPlantilla = false },
            onGuardar = { nombre ->
                val nuevoId = (plantillas.maxOfOrNull { it.id } ?: 0) + 1
                plantillas.add(Plantilla(nuevoId, nombre, agendaActual.toMap()))
                showDialogoGuardarPlantilla = false
            }
        )
    }

    if (showDialogoPlantillas) {
        DialogVerPlantillas(
            plantillas = plantillas,
            onDismiss = { showDialogoPlantillas = false },
            onCargar = { plantilla ->
                agendaActual.clear()
                agendaActual.putAll(plantilla.tareas)
                showDialogoPlantillas = false
            }
        )
    }
}

// Task Editor Dialog with Search Integration
@Composable
fun DialogEditorTarea(
    hora: String,
    tareaPrevia: TareaAgenda?,
    plantillasPasos: MutableList<PlantillaPasos>,
    dayId: String? = null,
    userId: String = "",
    calendarId: String? = null,
    dateForApi: String = "",
    onDismiss: () -> Unit,
    onGuardar: (TareaAgenda) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var mainId by remember { mutableStateOf(tareaPrevia?.idPrincipal) }
    var mainNombre by remember { mutableStateOf(tareaPrevia?.nombre ?: "") }
    var pasos by remember { mutableStateOf(tareaPrevia?.pasos ?: emptyList()) }
    var pasosNombres by remember { mutableStateOf(tareaPrevia?.pasosNombres ?: emptyList()) }
    var loadedActionId by remember { mutableStateOf(tareaPrevia?.actionId) }

    var mostrandoBuscador by remember { mutableStateOf(false) }
    var contextoBusqueda by remember { mutableStateOf("MAIN") }

    var mostrarDialogoGuardarApi by remember { mutableStateOf(false) }
    var mostrarDialogoCargarActividades by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    // State for editing pictogram name
    var editandoNombreIndex by remember { mutableStateOf<Int?>(null) } // null = main, >= 0 = step index
    var showEditNombreDialog by remember { mutableStateOf(false) }
    var editNombreTexto by remember { mutableStateOf("") }

    if (showEditNombreDialog) {
        AlertDialog(
            onDismissRequest = { showEditNombreDialog = false },
            title = { Text(stringResource(R.string.activity_name)) },
            text = {
                Column {
                    val pictoId = if (editandoNombreIndex == null) mainId else pasos.getOrNull(editandoNombreIndex!!)
                    if (pictoId != null) {
                        AsyncImage(
                            model = "https://api.arasaac.org/api/pictograms/$pictoId",
                            contentDescription = null,
                            modifier = Modifier
                                .size(80.dp)
                                .align(Alignment.CenterHorizontally)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    OutlinedTextField(
                        value = editNombreTexto,
                        onValueChange = { editNombreTexto = it },
                        label = { Text(stringResource(R.string.name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (editandoNombreIndex == null) {
                        mainNombre = editNombreTexto
                    } else {
                        val idx = editandoNombreIndex!!
                        pasosNombres = pasosNombres.toMutableList().apply {
                            if (idx < size) set(idx, editNombreTexto)
                        }
                    }
                    showEditNombreDialog = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showEditNombreDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (!mostrandoBuscador) {
        Dialog(onDismissRequest = onDismiss) {
            Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.edit_hour, hora), style = MaterialTheme.typography.headlineSmall)
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(stringResource(R.string.main_activity), fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .background(Color(0xFFEEEEEE), RoundedCornerShape(8.dp))
                            .clickable {
                                if (mainId != null) {
                                    // Click on existing pictogram → edit name
                                    editandoNombreIndex = null
                                    editNombreTexto = mainNombre
                                    showEditNombreDialog = true
                                } else {
                                    contextoBusqueda = "MAIN"
                                    mostrandoBuscador = true
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (mainId != null) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box {
                                    AsyncImage(
                                        model = "https://api.arasaac.org/api/pictograms/$mainId",
                                        contentDescription = null,
                                        modifier = Modifier.size(70.dp)
                                    )
                                    // X button to delete main pictogram
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .background(Color.Red, CircleShape)
                                            .clickable {
                                                mainId = null
                                                mainNombre = ""
                                            }
                                            .align(Alignment.TopEnd),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("✕", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (mainNombre.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        mainNombre,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF2D3748),
                                        maxLines = 1
                                    )
                                }
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Search, null, tint = Color.Gray)
                                Text(stringResource(R.string.tap_to_search), color = Color.Gray)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.steps_sequence), fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { mostrarDialogoCargarActividades = true },
                                modifier = Modifier.height(36.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.load), fontSize = 12.sp)
                            }
                            Button(
                                onClick = { mostrarDialogoGuardarApi = true },
                                enabled = mainId != null && !isSaving,
                                modifier = Modifier.height(36.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.save), fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        pasos.forEachIndexed { index, id ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box {
                                    AsyncImage(
                                        model = "https://api.arasaac.org/api/pictograms/$id",
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(60.dp)
                                            .border(1.dp, Color.Gray, RoundedCornerShape(8.dp))
                                            .padding(4.dp)
                                            .clickable {
                                                editandoNombreIndex = index
                                                editNombreTexto = pasosNombres.getOrElse(index) { "" }
                                                showEditNombreDialog = true
                                            }
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .background(Color.Red, CircleShape)
                                            .clickable {
                                                pasos = pasos.toMutableList().apply { removeAt(index) }
                                                pasosNombres = pasosNombres.toMutableList().apply {
                                                    if (index < size) removeAt(index)
                                                }
                                            }
                                            .align(Alignment.TopEnd),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("x", color = Color.White, fontSize = 12.sp)
                                    }
                                }
                                val stepName = pasosNombres.getOrElse(index) { "" }
                                if (stepName.isNotBlank()) {
                                    Text(
                                        stepName,
                                        fontSize = 9.sp,
                                        color = Color(0xFF5B6B7F),
                                        maxLines = 1,
                                        modifier = Modifier.widthIn(max = 64.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("→")
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .background(Color(0xFFE0E0E0), RoundedCornerShape(8.dp))
                                .clickable {
                                    contextoBusqueda = "PASO"
                                    mostrandoBuscador = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, null)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                        Button(
                            onClick = {
                                if (mainId == null) return@Button
                                isSaving = true

                                coroutineScope.launch {
                                    try {
                                        // ── Paso 1: Obtener o crear el actionId ──
                                        var actionId = loadedActionId

                                        if (actionId.isNullOrBlank()) {
                                            // Crear la actividad en el backend
                                            val coverUrl = "https://api.arasaac.org/api/pictograms/${mainId ?: 0}"
                                            val pictograms = pasos.mapIndexed { index, pasoId ->
                                                Pictogram(
                                                    name = pasosNombres.getOrElse(index) { "Step ${index + 1}" },
                                                    url = "https://api.arasaac.org/api/pictograms/$pasoId"
                                                )
                                            }
                                            val createRequest = CreateActivityRequest(
                                                name = mainNombre.ifBlank { "Activity" },
                                                description = "Activity scheduled at $hora",
                                                cover = coverUrl,
                                                pictograms = pictograms
                                            )

                                            Log.d("DialogEditor", "📤 POST /activities/ (crear actividad)")
                                            val createResponse = RetrofitClient.instance.createActivity(createRequest)

                                            if (!createResponse.successful || createResponse.data == null) {
                                                withContext(Dispatchers.Main) {
                                                    Toast.makeText(context, context.getString(R.string.error_creating_activity, createResponse.message ?: context.getString(R.string.unknown_error)), Toast.LENGTH_LONG).show()
                                                }
                                                return@launch
                                            }

                                            actionId = createResponse.data._id
                                            loadedActionId = actionId
                                            Log.d("DialogEditor", "✅ Actividad creada con id=$actionId")
                                        }

                                        // ── Paso 2: Asignar al calendario via POST /calendar/{id}/todo?d=date ──
                                        val calendarPathId = when {
                                            !dayId.isNullOrBlank() -> dayId
                                            !calendarId.isNullOrBlank() -> calendarId
                                            userId.isNotBlank() -> userId
                                            else -> ""
                                        }

                                        if (calendarPathId.isNotBlank() && dateForApi.isNotBlank()) {
                                            val hourFrom = hora.substringBefore(":").toIntOrNull() ?: 0
                                            val hourTo = hourFrom + 1

                                            val saveRequest = CalendarTodoRequest(
                                                actionId = actionId,
                                                hourFrom = hourFrom,
                                                hourTo = hourTo
                                            )

                                            Log.d("DialogEditor", "📤 POST /calendar/$calendarPathId/todo?d=$dateForApi  body=$saveRequest")
                                            val saveResponse = RetrofitClient.instance.saveTodoToDay(calendarPathId, dateForApi, saveRequest)

                                            if (saveResponse.isSuccessful) {
                                                Log.d("DialogEditor", "✅ Actividad asignada al calendario")
                                                withContext(Dispatchers.Main) {
                                                    Toast.makeText(context, context.getString(R.string.activity_saved_calendar), Toast.LENGTH_SHORT).show()
                                                }
                                            } else {
                                                val errorBody = saveResponse.errorBody()?.string().orEmpty()
                                                Log.e("DialogEditor", "❌ Error HTTP ${saveResponse.code()}: $errorBody")

                                                // Si falló con dayId o calendarId, reintentar con userId
                                                if (calendarPathId != userId && userId.isNotBlank()) {
                                                    Log.d("DialogEditor", "🔄 Reintentando con userId=$userId")
                                                    val retryResponse = RetrofitClient.instance.saveTodoToDay(userId, dateForApi, saveRequest)
                                                    if (retryResponse.isSuccessful) {
                                                        Log.d("DialogEditor", "✅ Actividad asignada al calendario (retry con userId)")
                                                        withContext(Dispatchers.Main) {
                                                            Toast.makeText(context, context.getString(R.string.activity_saved_calendar), Toast.LENGTH_SHORT).show()
                                                        }
                                                    } else {
                                                        val retryError = retryResponse.errorBody()?.string().orEmpty()
                                                        Log.e("DialogEditor", "❌ Retry también falló: ${retryResponse.code()}: $retryError")
                                                        withContext(Dispatchers.Main) {
                                                            Toast.makeText(context, context.getString(R.string.error_saving_calendar, retryResponse.code()), Toast.LENGTH_LONG).show()
                                                        }
                                                    }
                                                } else {
                                                    withContext(Dispatchers.Main) {
                                                        Toast.makeText(context, context.getString(R.string.error_saving_calendar, saveResponse.code()), Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            }
                                        } else {
                                            Log.w("DialogEditor", "⚠️ No dayId/calendarId/userId or date available, skipping calendar POST")
                                            withContext(Dispatchers.Main) {
                                                Toast.makeText(context, context.getString(R.string.activity_created_no_calendar), Toast.LENGTH_LONG).show()
                                            }
                                        }

                                        // ── Paso 3: Actualizar estado local ──
                                        withContext(Dispatchers.Main) {
                                            onGuardar(TareaAgenda(mainId!!, pasos, nombre = mainNombre, actionId = actionId, pasosNombres = pasosNombres))
                                        }
                                    } catch (e: HttpException) {
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(context, context.getString(R.string.http_error_generic, e.code(), e.message()), Toast.LENGTH_LONG).show()
                                        }
                                    } catch (e: Exception) {
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(context, context.getString(R.string.error_generic, e.message ?: context.getString(R.string.connection_failed)), Toast.LENGTH_LONG).show()
                                        }
                                    } finally {
                                        isSaving = false
                                    }
                                }
                            },
                            enabled = mainId != null && !isSaving
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.saving))
                            } else {
                                Text(stringResource(R.string.save_all))
                            }
                        }
                    }
                }
            }
        }
    } else {
        BuscadorArasaac(
            onDismiss = { mostrandoBuscador = false },
            onSelect = { idSeleccionado, nombreSeleccionado ->
                if (contextoBusqueda == "MAIN") {
                    mainId = idSeleccionado
                    mainNombre = nombreSeleccionado
                } else {
                    pasos = pasos + idSeleccionado
                    pasosNombres = pasosNombres + nombreSeleccionado
                }
                mostrandoBuscador = false
            }
        )
    }

    if (mostrarDialogoGuardarApi) {
        DialogGuardarActividadApi(
            mainId = mainId,
            pasos = pasos,
            onDismiss = { mostrarDialogoGuardarApi = false },
            onSave = { nombre, descripcion ->
                mostrarDialogoGuardarApi = false
                isSaving = true

                coroutineScope.launch {
                    try {
                        val coverUrl = "https://api.arasaac.org/api/pictograms/${mainId ?: 0}"
                        val pictograms = pasos.mapIndexed { index, pasoId ->
                            Pictogram(
                                name = pasosNombres.getOrElse(index) { "Step ${index + 1}" },
                                url = "https://api.arasaac.org/api/pictograms/$pasoId"
                            )
                        }
                        val request = CreateActivityRequest(
                            name = nombre.ifBlank { mainNombre.ifBlank { "Activity" } },
                            description = descripcion,
                            cover = coverUrl,
                            pictograms = pictograms
                        )

                        val response = RetrofitClient.instance.createActivity(request)

                        withContext(Dispatchers.Main) {
                            if (response.successful) {
                                Toast.makeText(context, context.getString(R.string.activity_saved_success), Toast.LENGTH_SHORT).show()
                                if (mainId != null) {
                                    onGuardar(TareaAgenda(mainId!!, pasos, nombre = mainNombre, pasosNombres = pasosNombres))
                                }
                            } else {
                                Toast.makeText(context, context.getString(R.string.error_generic, response.message ?: context.getString(R.string.unknown_error)), Toast.LENGTH_LONG).show()
                            }
                        }
                    } catch (e: retrofit2.HttpException) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, context.getString(R.string.http_error_generic, e.code(), e.message()), Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, context.getString(R.string.error_generic, e.message ?: context.getString(R.string.connection_failed)), Toast.LENGTH_LONG).show()
                        }
                    } finally {
                        isSaving = false
                    }
                }
            }
        )
    }

    if (mostrarDialogoCargarActividades) {
        DialogCargarActividadesApi(
            onDismiss = { mostrarDialogoCargarActividades = false },
            onSeleccionar = { activity ->
                // Extract pictogram ID from cover URL (last path segment)
                val coverId = activity.cover
                    .trimEnd('/')
                    .substringAfterLast('/')
                    .toIntOrNull()
                if (coverId != null) {
                    mainId = coverId
                }

                // Set activity name from API
                mainNombre = activity.name

                // Extract step IDs from pictogram URLs
                pasos = activity.pictograms.mapNotNull { picto ->
                    picto.url
                        .trimEnd('/')
                        .substringAfterLast('/')
                        .toIntOrNull()
                }

                // Extract step names from API
                pasosNombres = activity.pictograms.map { it.name }

                // Store the backend activity ID for Save All
                loadedActionId = activity.id

                mostrarDialogoCargarActividades = false
            }
        )
    }
}

// Pictogram Search Component
@Composable
fun BuscadorArasaac(onDismiss: () -> Unit, onSelect: (Int, String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var resultados by remember { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }
    var cargando by remember { mutableStateOf(false) }

    val sugerencias = listOf(
        2260 to "pictogram", 2262 to "pictogram", 2264 to "pictogram",
        2266 to "pictogram", 2268 to "pictogram", 5440 to "pictogram", 2350 to "pictogram"
    )

    LaunchedEffect(query) {
        if (query.length >= 3) {
            cargando = true
            delay(500)
            try {
                resultados = withContext(Dispatchers.IO) { buscarIdsConNombres(query) }
            } catch (e: Exception) { e.printStackTrace() }
            finally { cargando = false }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth().height(500.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.search_pictogram), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Search, null) }
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (cargando) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                } else {
                    val lista = if (query.length < 3) sugerencias else resultados
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(lista.size) { index ->
                            val (id, nombre) = lista[index]
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable { onSelect(id, nombre) }
                                    .padding(4.dp)
                            ) {
                                AsyncImage(
                                    model = "https://api.arasaac.org/api/pictograms/$id",
                                    contentDescription = nombre,
                                    modifier = Modifier
                                        .size(80.dp)
                                        .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp))
                                        .padding(4.dp)
                                )
                                if (nombre.isNotBlank() && nombre != "pictogram") {
                                    Text(
                                        nombre,
                                        fontSize = 10.sp,
                                        color = Color(0xFF5B6B7F),
                                        maxLines = 1,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        modifier = Modifier.widthIn(max = 80.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Button(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text(stringResource(R.string.back_desc)) }
            }
        }
    }
}

// Student List Item Component
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun ItemAlumno(
    alumno: Alumno,
    stats: StatsData? = null,
    onClick: () -> Unit,
    onConfigClick: () -> Unit = {},
    onStatsClick: () -> Unit = {},
    onResetClick: () -> Unit = {}
) {
    val edad = calcularEdad(alumno.birthday)
    val textoNombre = if (edad != null) {
        stringResource(R.string.years_old_parenthesis, alumno.nombre, edad)
    } else {
        alumno.nombre
    }

    Card(
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier.fillMaxWidth().height(120.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Main content area — clickable to select student
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onClick() }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(70.dp)
                ) {
                    UserPhotoImage(
                        photo = alumno.foto,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color.LightGray)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        textoNombre,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 2
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Stats area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (stats != null) {
                        VisualStats(stats)
                    } else {
                        Text(
                            stringResource(R.string.loading_stats),
                            fontSize = 10.sp,
                            color = Color.LightGray
                        )
                    }
                }

                Spacer(modifier = Modifier.width(36.dp)) // Space for buttons
            }

            // Buttons area on the right
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                IconButton(
                    onClick = onStatsClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = stringResource(R.string.statistics),
                        tint = Color(0xFF5B8DEF),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onConfigClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.config_desc),
                        tint = Color(0xFF8893A7),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onResetClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.reset_reward),
                        tint = Color.Black,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun VisualStats(stats: StatsData) {
    // A simple visual representation of stats: top completed vs top skipped
    val totalCompleted = stats.topCompleted.sumOf { it.count }
    val totalSkipped = stats.topSkipped.sumOf { it.count }
    val total = totalCompleted + totalSkipped

    if (total == 0) {
        Text(stringResource(R.string.no_activity_data), fontSize = 10.sp, color = Color.Gray)
        return
    }

    Column(horizontalAlignment = Alignment.Start) {
        Text(stringResource(R.string.top_activities), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        
        // Simple bar chart
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFFE2E8F0))
        ) {
            val completedWeight = if (total > 0) totalCompleted.toFloat() / total else 0f
            if (completedWeight > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(completedWeight)
                        .background(Color(0xFF48BB78))
                )
            }
            val skippedWeight = if (total > 0) totalSkipped.toFloat() / total else 0f
            if (skippedWeight > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(skippedWeight)
                        .background(Color(0xFFF56565))
                )
            }
        }
        
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatLabel(label = stringResource(R.string.stat_done), count = totalCompleted, color = Color(0xFF48BB78))
            StatLabel(label = stringResource(R.string.stat_skipped), count = totalSkipped, color = Color(0xFFF56565))
        }
    }
}

@Composable
fun StatLabel(label: String, count: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(4.dp))
        Text("$label: $count", fontSize = 9.sp, color = Color.DarkGray)
    }
}

// Dialog for saving schedule template
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogGuardarPlantilla(
    agenda: Map<String, TareaAgenda>,
    onDismiss: () -> Unit,
    onGuardar: (nombre: String) -> Unit
) {
    var nombrePlantilla by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.save_as_template)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.template_description))
                OutlinedTextField(
                    value = nombrePlantilla,
                    onValueChange = { nombrePlantilla = it },
                    label = { Text(stringResource(R.string.template_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.total_tasks, agenda.size), fontSize = 12.sp, color = Color.Gray)
            }
        },
        confirmButton = {
            Button(
                onClick = { onGuardar(nombrePlantilla) },
                enabled = nombrePlantilla.isNotBlank()
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

// Dialog for viewing saved schedule templates
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogVerPlantillas(
    plantillas: List<Plantilla>,
    onDismiss: () -> Unit,
    onCargar: (Plantilla) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth(0.9f)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.my_saved_schedules), style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(16.dp))

                if (plantillas.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Info, null, modifier = Modifier.size(48.dp), tint = Color.Gray)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(stringResource(R.string.no_saved_schedules), color = Color.Gray, fontSize = 14.sp)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(plantillas.size) { index ->
                            val plantilla = plantillas[index]
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onCargar(plantilla) },
                                elevation = CardDefaults.cardElevation(2.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
                            ) {
                                Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
                                    Text(plantilla.nombre, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(stringResource(R.string.n_tasks, plantilla.tareas.size), fontSize = 12.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    }
}

// Dialog for saving steps sequence template
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogGuardarPlantillaPasos(
    pasos: List<Int>,
    onDismiss: () -> Unit,
    onGuardar: (nombre: String) -> Unit
) {
    var nombrePlantilla by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.save_sequence)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.sequence_description))
                OutlinedTextField(
                    value = nombrePlantilla,
                    onValueChange = { nombrePlantilla = it },
                    label = { Text(stringResource(R.string.sequence_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.total_steps, pasos.size), fontSize = 12.sp, color = Color.Gray)
            }
        },
        confirmButton = {
            Button(
                onClick = { onGuardar(nombrePlantilla) },
                enabled = nombrePlantilla.isNotBlank()
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

// Dialog for loading steps sequence template
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogCargarPlantillaPasos(
    plantillas: List<PlantillaPasos>,
    onDismiss: () -> Unit,
    onCargar: (PlantillaPasos) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth(0.9f)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.my_saved_sequences), style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(16.dp))

                if (plantillas.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Info, null, modifier = Modifier.size(48.dp), tint = Color.Gray)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(stringResource(R.string.no_saved_sequences), color = Color.Gray, fontSize = 14.sp)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(plantillas.size) { index ->
                            val plantilla = plantillas[index]
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onCargar(plantilla) },
                                elevation = CardDefaults.cardElevation(2.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
                            ) {
                                Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
                                    Text(plantilla.nombre, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(stringResource(R.string.n_steps, plantilla.pasos.size), fontSize = 12.sp, color = Color.Gray)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        plantilla.pasos.forEach { pasoId ->
                                            AsyncImage(
                                                model = "https://api.arasaac.org/api/pictograms/$pasoId",
                                                contentDescription = null,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    }
}

// Dialog for loading activities from API (GET /activities/)
@Composable
fun DialogCargarActividadesApi(
    onDismiss: () -> Unit,
    onSeleccionar: (ActivityResponse) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var actividades by remember { mutableStateOf<List<ActivityResponse>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val actividadesFiltradas by remember {
        derivedStateOf {
            if (searchQuery.isBlank()) actividades
            else actividades.filter { it.name.contains(searchQuery, ignoreCase = true) }
        }
    }

    // Fetch activities on first composition
    LaunchedEffect(Unit) {
        isLoading = true
        errorMsg = null
        try {
            val response = RetrofitClient.instance.getActivities()
            if (response.successful) {
                actividades = response.data.orEmpty()
            } else {
                errorMsg = response.message ?: context.getString(R.string.api_error_schedule)
            }
        } catch (e: HttpException) {
            errorMsg = "HTTP ${e.code()}: ${e.message()}"
        } catch (e: Exception) {
            errorMsg = e.message ?: context.getString(R.string.connection_failed)
        } finally {
            isLoading = false
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(min = 200.dp, max = 500.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.load_activity), style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    stringResource(R.string.load_activity_desc),
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Search field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.search_activity_hint)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = null)
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(stringResource(R.string.loading_activities), color = Color.Gray, fontSize = 13.sp)
                            }
                        }
                    }

                    errorMsg != null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Warning, null, tint = Color.Red, modifier = Modifier.size(40.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(stringResource(R.string.error_prefix, errorMsg ?: ""), color = Color.Red, fontSize = 13.sp)
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedButton(onClick = {
                                    // Retry
                                    isLoading = true
                                    errorMsg = null
                                    coroutineScope.launch {
                                        try {
                                            val response = RetrofitClient.instance.getActivities()
                                            if (response.successful) {
                                                actividades = response.data.orEmpty()
                                            } else {
                                                errorMsg = response.message ?: context.getString(R.string.api_error_schedule)
                                            }
                                        } catch (e: Exception) {
                                            errorMsg = e.message ?: context.getString(R.string.connection_failed)
                                        } finally {
                                            isLoading = false
                                        }
                                    }
                                }) {
                                    Text(stringResource(R.string.retry))
                                }
                            }
                        }
                    }

                    actividades.isEmpty() && searchQuery.isBlank() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Info, null, modifier = Modifier.size(48.dp), tint = Color.Gray)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(stringResource(R.string.no_activities_found), color = Color.Gray, fontSize = 14.sp)
                            }
                        }
                    }

                    actividadesFiltradas.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.SearchOff, null, modifier = Modifier.size(48.dp), tint = Color.Gray)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(stringResource(R.string.no_activities_found), color = Color.Gray, fontSize = 14.sp)
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(actividadesFiltradas.size) { index ->
                                val activity = actividadesFiltradas[index]
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSeleccionar(activity) },
                                    elevation = CardDefaults.cardElevation(2.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .padding(12.dp)
                                            .fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = activity.cover,
                                            contentDescription = activity.name,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp))
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                activity.name,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            if (activity.description.isNotBlank()) {
                                                Text(
                                                    activity.description,
                                                    fontSize = 12.sp,
                                                    color = Color.Gray,
                                                    maxLines = 2
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                stringResource(R.string.n_steps_parenthesis, activity.pictograms.size),
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Icon(
                                            Icons.Default.ChevronRight,
                                            contentDescription = stringResource(R.string.select_desc),
                                            tint = Color.Gray
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    }
}

// Dialog for saving activity to API
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogGuardarActividadApi(
    mainId: Int?,
    pasos: List<Int>,
    onDismiss: () -> Unit,
    onSave: (nombre: String, descripcion: String) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.save_activity)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.save_activity_desc))

                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text(stringResource(R.string.activity_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { descripcion = it },
                    label = { Text(stringResource(R.string.description_label)) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

                if (mainId != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.cover_label) + " ", fontSize = 12.sp, color = Color.Gray)
                        AsyncImage(
                            model = "https://api.arasaac.org/api/pictograms/$mainId",
                            contentDescription = null,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Text(stringResource(R.string.n_pictograms, pasos.size), fontSize = 12.sp, color = Color.Gray)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(nombre, descripcion) },
                enabled = nombre.isNotBlank()
            ) {
                Text(stringResource(R.string.save_to_server))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

// API Search Function
suspend fun buscarIdsConNombres(query: String): List<Pair<Int, String>> {
    return try {
        val lang = java.util.Locale.getDefault().language // "es", "en", "ca", etc.
        val url = URL("https://api.arasaac.org/api/pictograms/$lang/search/$query")
        val json = url.readText()
        val array = JSONArray(json)
        val list = mutableListOf<Pair<Int, String>>()
        for (i in 0 until minOf(array.length(), 21)) {
            val obj = array.getJSONObject(i)
            val id = obj.getInt("_id")
            val keywords = obj.optJSONArray("keywords")
            val nombre = keywords?.optJSONObject(0)?.optString("keyword", "") ?: ""
            list.add(id to nombre)
        }
        list
    } catch (e: Exception) { emptyList() }
}


