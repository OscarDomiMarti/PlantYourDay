package cat.oscar.plantyourday.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import cat.oscar.plantyourday.ui.viewmodel.MainViewModel
import cat.oscar.plantyourday.ui.viewmodel.MainViewModelFactory
import cat.oscar.plantyourday.utils.createLocalizedContext
import cat.oscar.plantyourday.utils.formatHourLabel
import cat.oscar.plantyourday.utils.isSkipBlocked
import cat.oscar.plantyourday.utils.pastelColorForHour
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import cat.oscar.plantyourday.R
import cat.oscar.plantyourday.ui.viewmodel.PasoUi
import cat.oscar.plantyourday.ui.viewmodel.TareaHora
import java.util.Calendar

@Composable
fun MainLayout(
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: MainViewModel = viewModel(
        factory = MainViewModelFactory(context)
    )

    val agenda = viewModel.agenda
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val userConfig by viewModel.userConfig.collectAsStateWithLifecycle()
    val languageChanged by viewModel.languageChanged.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainBackgroundColor = userConfig.backgroundColor
    val mainTextColor = userConfig.onBackgroundColor
    val secondaryMainTextColor = userConfig.secondaryOnBackgroundColor

    // ── Estado reactivo de tareas completadas ──
    // Este mapa se actualiza inmediatamente desde el click del usuario
    // (vía callback) y también se sincroniza con la agenda del ViewModel.
    // Al vivir en MainLayout, tanto la lista de agenda como el pager lo leen
    // y recomponen al instante.
    val completedTasks = remember { mutableStateMapOf<String, Boolean>() }

    // Sincronizar desde la agenda del ViewModel (carga inicial y recargas)
    LaunchedEffect(Unit) {
        snapshotFlow {
            agenda.filter { it.esTareaReal && it.taskId.isNotBlank() }
                .associate { it.taskId to (it.pasos.isNotEmpty() && it.pasos.all { p -> p.completado }) }
        }.collect { updated ->
            for ((taskId, completed) in updated) {
                // Solo actualizar si el valor remoto es "más completo" o si
                // no teníamos valor local (no revertir optimistic updates).
                val local = completedTasks[taskId]
                if (local == null || completed) {
                    completedTasks[taskId] = completed
                }
            }
        }
    }

    // Cargar configuración y datos cada vez que se entra en esta pantalla
    LaunchedEffect(Unit) {
        viewModel.cargarConfiguracionUsuarioActual()
        viewModel.cargarDatos()
    }

    // When the API reports a language change (e.g. tutor changed it remotely),
    // recreate the Activity so that attachBaseContext applies the new Locale.
    LaunchedEffect(languageChanged) {
        if (languageChanged) {
            viewModel.onLanguageChangeHandled()
            (context as? android.app.Activity)?.recreate()
        }
    }

    // Crear un contexto con el idioma configurado para este usuario.
    // Solo afecta a los stringResource() dentro de este CompositionLocalProvider,
    // NO cambia el idioma del sistema ni del teclado.
    val localizedContext = remember(context, userConfig.language) {
        createLocalizedContext(context, userConfig.language)
    }

    var inicioAjustado by remember { mutableStateOf(false) }
    var primeraTareaEnfocada by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.cargarConfiguracionUsuarioActual()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val visibleHours by remember(agenda, userConfig.visibleHourRange) {
        derivedStateOf {
            userConfig.visibleHourRange.toList().filter { it in agenda.indices }
        }
    }

    val indicePrimeraTarea by remember(agenda, visibleHours) {
        derivedStateOf<Int> {
            visibleHours.indexOfFirst { hour -> agenda[hour].esTareaReal }
        }
    }

    // --- INICIO CÓDIGO HARDCODEADO ---
    // Línea original comentada para no borrarla:
    // val horaActual = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    // Se fuerza el calendario al 12-03-2026
    val calendarioHardcodeado = Calendar.getInstance().apply {
        set(Calendar.YEAR, 2026)
        set(Calendar.MONTH, Calendar.MARCH) // Enero es 0, Marzo es 2
        set(Calendar.DAY_OF_MONTH, 13)
    }

    // Obtenemos la hora de ese calendario (que seguirá siendo la hora actual de la tablet,
    // pero el día interno para cálculos de Calendar será el 12-03-2026)
    val horaActual = calendarioHardcodeado.get(Calendar.HOUR_OF_DAY)
    // --- FIN CÓDIGO HARDCODEADO ---

    val initialVisiblePage = remember(visibleHours, horaActual) {
        visibleHours.indexOf(horaActual).takeIf { it >= 0 } ?: 0
    }

    val pagerState = rememberPagerState(
        initialPage = initialVisiblePage,
        pageCount = { visibleHours.size.coerceAtLeast(1) }
    )
    val listState = rememberLazyListState()

    val currentVisiblePage = if (visibleHours.isEmpty()) 0 else pagerState.currentPage.coerceIn(0, visibleHours.lastIndex)
    val currentHour = visibleHours.getOrElse(currentVisiblePage) { 0 }
    val currentTask = agenda.getOrElse(currentHour) { TareaHora(currentHour) }
    val currentTaskCompleted = completedTasks[currentTask.taskId] == true ||
        (currentTask.esTareaReal && currentTask.pasos.isNotEmpty() && currentTask.pasos.all { it.completado })
    val pagerScrollEnabled = userConfig.skipCurrentActivity || !currentTask.esTareaReal || currentTaskCompleted
    val canGoBack = currentVisiblePage > 0
    val canGoForward = currentVisiblePage < visibleHours.lastIndex
    val nextHour = visibleHours.getOrNull(currentVisiblePage + 1)
    val skipForwardBlocked = nextHour != null && isSkipBlocked(
        agenda = agenda,
        currentHour = currentHour,
        targetHour = nextHour,
        skipCurrentActivityEnabled = userConfig.skipCurrentActivity,
        completedTasks = completedTasks
    )
    val canGoNext = canGoForward && !skipForwardBlocked

    LaunchedEffect(userConfig.visibleHourRange) {
        inicioAjustado = false
        primeraTareaEnfocada = false
    }

    LaunchedEffect(visibleHours) {
        if (visibleHours.isNotEmpty() && pagerState.currentPage > visibleHours.lastIndex) {
            pagerState.scrollToPage(visibleHours.lastIndex)
        }
    }

    // Auto-focus the first scheduled activity as soon as it's available.
    LaunchedEffect(indicePrimeraTarea, visibleHours) {
        if (visibleHours.isNotEmpty() && indicePrimeraTarea != -1 && !primeraTareaEnfocada) {
            pagerState.scrollToPage(indicePrimeraTarea)
            listState.scrollToItem(indicePrimeraTarea)
            primeraTareaEnfocada = true
            inicioAjustado = true
        }
    }

    // Fallback only when no activities exist after loading finishes.
    LaunchedEffect(isLoading, indicePrimeraTarea, initialVisiblePage, visibleHours, inicioAjustado) {
        if (!isLoading && visibleHours.isNotEmpty() && indicePrimeraTarea == -1 && !inicioAjustado) {
            pagerState.scrollToPage(initialVisiblePage)
            listState.scrollToItem(initialVisiblePage)
            inicioAjustado = true
        }
    }

    // Keep list and pager aligned while navigating.
    LaunchedEffect(pagerState.currentPage, visibleHours) {
        if (visibleHours.isNotEmpty() && currentVisiblePage != listState.firstVisibleItemIndex) {
            listState.animateScrollToItem(currentVisiblePage)
        }
    }

    var showLogoutDialog by remember { mutableStateOf(false) }
    var passwordInput by remember { mutableStateOf("") }

    CompositionLocalProvider(LocalContext provides localizedContext) {

    // --- DIÁLOGO DE LOGOUT ---
    if (showLogoutDialog) {
        Dialog(onDismissRequest = { showLogoutDialog = false; passwordInput = "" }) {
            Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.padding(16.dp)) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.tutor_mode), style = MaterialTheme.typography.headlineSmall)
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        label = { Text(stringResource(R.string.pin_label)) },
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showLogoutDialog = false }) { Text(stringResource(R.string.cancel)) }
                        Button(onClick = {
                            if (passwordInput == "1234") {
                                showLogoutDialog = false
                                onLogout()
                            }
                        }) { Text(stringResource(R.string.exit)) }
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = mainBackgroundColor,
        content = { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(mainBackgroundColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                // COLUMNA 1: JARDIN (Izquierda)
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    GardenView(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, mainTextColor.copy(alpha = 0.18f), RoundedCornerShape(12.dp)),
                        viewModel = viewModel
                    )
                }

                    VerticalDivider(thickness = 1.dp, color = mainTextColor.copy(alpha = 0.25f))

                    // COLUMNA 2: PAGER CENTRAL (Contenido principal)
                    Box(modifier = Modifier.weight(if (userConfig.viewSchedule) 1.6f else 2f).fillMaxHeight()) {

                        VerticalPager(
                            state = pagerState,
                            userScrollEnabled = pagerScrollEnabled,
                            modifier = Modifier.fillMaxSize(),
                            key = { it } // Usar el índice de la página como clave estable
                        ) { page ->
                            val hour = visibleHours.getOrElse(page) { 0 }
                            val itemAgenda: TareaHora = agenda[hour]
                            val textoRango = formatHourLabel(hour, userConfig.viewTimeRange)

                            if (itemAgenda.esTareaReal) {
                                FilaImagenConPasos(
                                    hora = textoRango,
                                    imagenUrl = itemAgenda.imagenUrl ?: "",
                                    instruccion = itemAgenda.nombre,
                                    pasos = itemAgenda.pasos,
                                    dayId = itemAgenda.dayId,
                                    taskId = itemAgenda.taskId,
                                    viewModel = viewModel,
                                    mainTextColor = mainTextColor,
                                    onTaskCompletedChange = { taskId, isCompleted ->
                                        // Actualizar inmediatamente el estado local
                                        completedTasks[taskId] = isCompleted
                                    }
                                )
                            } else {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        if (textoRango.isNotBlank()) {
                                            Text(
                                                text = textoRango,
                                                style = MaterialTheme.typography.headlineLarge,
                                                color = secondaryMainTextColor
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.free_time),
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = mainTextColor
                                        )
                                    }
                                }
                            }
                        }

                        // Flechas de navegación manual
                        if (canGoBack) {
                            IconButton(
                                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(currentVisiblePage - 1) } },
                                modifier = Modifier.align(Alignment.TopCenter)
                            ) {
                                Icon(
                                    Icons.Default.KeyboardArrowUp,
                                    null,
                                    modifier = Modifier.size(64.dp),
                                    tint = mainTextColor
                                )
                            }
                        }
                        if (canGoForward) {
                            IconButton(
                                onClick = {
                                    if (canGoNext) {
                                        coroutineScope.launch { pagerState.animateScrollToPage(currentVisiblePage + 1) }
                                    }
                                },
                                enabled = canGoNext,
                                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                            ) {
                                Icon(
                                    Icons.Default.KeyboardArrowDown,
                                    null,
                                    modifier = Modifier.size(64.dp),
                                    tint = if (canGoNext) mainTextColor else mainTextColor.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }

                    if (userConfig.viewSchedule) {
                        VerticalDivider(thickness = 1.dp, color = mainTextColor.copy(alpha = 0.25f))

                        // COLUMNA 3: AGENDA LISTA (Derecha)
                        Column(modifier = Modifier.weight(0.45f).fillMaxHeight()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(R.string.agenda),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = mainTextColor
                                )
                                IconButton(
                                    onClick = { showLogoutDialog = true },
                                    modifier = Modifier.graphicsLayer(alpha = 0f)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ExitToApp, stringResource(R.string.exit), tint = Color.Red)
                                }
                            }

                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(visibleHours.size) { index ->
                                    val hour = visibleHours[index]
                                    val item: TareaHora = agenda[hour]
                                    val esLoQueEstoyMirando = index == currentVisiblePage
                                    val textoRango = formatHourLabel(hour, userConfig.viewTimeRange)
                                    val canNavigateToHour = !isSkipBlocked(
                                        agenda = agenda,
                                        currentHour = currentHour,
                                        targetHour = hour,
                                        skipCurrentActivityEnabled = userConfig.skipCurrentActivity,
                                        completedTasks = completedTasks
                                    )

                                    val tareaCompletada = completedTasks[item.taskId] == true ||
                                        (item.esTareaReal && item.pasos.isNotEmpty() && item.pasos.all { it.completado })

                                    val colorFondo = pastelColorForHour(hour, userConfig, selected = esLoQueEstoyMirando)
                                        ?: if (esLoQueEstoyMirando) Color(0xFFE3F2FD) else Color.White.copy(alpha = 0.80f)
                                    val colorBorde = if (esLoQueEstoyMirando) {
                                        mainTextColor.copy(alpha = 0.7f)
                                    } else {
                                        mainTextColor.copy(alpha = 0.2f)
                                    }
                                    val grosorBorde = if (esLoQueEstoyMirando) 2.dp else 1.dp
                                    val rowTextColor = Color(0xFF111111)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(56.dp)
                                            .graphicsLayer(alpha = if (canNavigateToHour) 1f else 0.5f)
                                            .background(colorFondo, RoundedCornerShape(12.dp))
                                            .border(grosorBorde, colorBorde, RoundedCornerShape(12.dp))
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(enabled = canNavigateToHour) {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(index)
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (textoRango.isNotBlank()) {
                                                Text(
                                                    text = textoRango,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (esLoQueEstoyMirando) FontWeight.Bold else FontWeight.Normal,
                                                    color = rowTextColor,
                                                    modifier = Modifier.width(104.dp)
                                                )
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .size(35.dp)
                                                    .clip(RoundedCornerShape(4.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (item.imagenUrl != null) {
                                                    AsyncImage(
                                                        model = item.imagenUrl,
                                                        contentDescription = null,
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                } else {
                                                    Icon(
                                                        Icons.Default.DateRange,
                                                        null,
                                                        tint = rowTextColor.copy(alpha = 0.6f),
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            }
                                        }

                                        if (item.esTareaReal) {
                                            if (tareaCompletada) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = Color(0xFF4CAF50),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            } else {
                                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF2196F3)))
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.size(8.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                } // fin Row

                // Overlay de carga
                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 4.dp)
                    }
                }

                // Banner de error
                errorMessage?.let { msg ->
                    Snackbar(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(16.dp),
                        action = {
                            TextButton(onClick = {
                                viewModel.cargarConfiguracionUsuarioActual()
                                viewModel.cargarDatos()
                            }) {
                                Text(stringResource(R.string.retry), color = Color.White)
                            }
                        }
                    ) {
                        Text(text = stringResource(R.string.error_prefix, msg), color = Color.White)
                    }
                }
            }
        }
    )
    } // fin CompositionLocalProvider
}

@Composable
fun FilaImagenConPasos(
    hora: String,
    imagenUrl: String,
    instruccion: String,
    pasos: List<PasoUi>,
    dayId: String,
    taskId: String,
    viewModel: MainViewModel,
    mainTextColor: Color,
    onTaskCompletedChange: (String, Boolean) -> Unit // Callback para informar cambios de completado
) {
    var mostrarPopupPasos by rememberSaveable { mutableStateOf(false) }

    // Instancia ÚNICA y estable: nunca se reemplaza, solo se mutan sus elementos.
    // Esto garantiza que los clicks del usuario actualicen la UI de inmediato
    // sin depender de que el VerticalPager recomponga la página.
    val pasosCompletados = remember {
        mutableStateListOf<Boolean>().apply {
            pasos.forEach { add(it.completado) }
        }
    }

    // Sincronizar cuando el ViewModel actualiza 'pasos' desde fuera
    // (optimistic update o recarga de datos).
    LaunchedEffect(pasos) {
        if (pasos.size != pasosCompletados.size) {
            pasosCompletados.clear()
            pasos.forEach { pasosCompletados.add(it.completado) }
        } else {
            pasos.forEachIndexed { index, paso ->
                pasosCompletados[index] = paso.completado
            }
        }
    }

    // Lectura directa de la instancia estable → se re-evalúa cada vez que
    // pasosCompletados cambia (click del usuario o sync del LaunchedEffect).
    val estaCompletada = pasosCompletados.isNotEmpty() && pasosCompletados.all { it }
    val animacionEscala by animateFloatAsState(targetValue = if (estaCompletada) 0.95f else 1f, label = "scale")

    if (mostrarPopupPasos) {
        Dialog(onDismissRequest = { mostrarPopupPasos = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(shape = RoundedCornerShape(24.dp), color = Color.White, modifier = Modifier.fillMaxWidth(0.8f).padding(16.dp)) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(instruccion, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            pasos.forEachIndexed { idx, paso ->
                                val done = pasosCompletados.getOrElse(idx) { false }
                                val canSelect = idx == 0 || pasosCompletados.getOrElse(idx - 1) { false }
                                val canDeselect = idx == pasosCompletados.lastIndex || !pasosCompletados.getOrElse(idx + 1) { false }
                                val isEnabled = if (done) canDeselect else canSelect

                                Column(
                                    modifier = Modifier
                                        .width(150.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (done) Color(0xFFE8F5E9) else Color(0xFFF5F5F5))
                                        .border(2.dp, if (done) Color(0xFF4CAF50) else Color.LightGray, RoundedCornerShape(16.dp))
                                        .graphicsLayer(alpha = if (isEnabled) 1f else 0.55f)
                                        .clickable(enabled = isEnabled) {
                                            if (idx < pasosCompletados.size) {
                                                val newValue = !done
                                                pasosCompletados[idx] = newValue
                                                // NO mutar paso.completado directamente: dejamos que
                                                // el ViewModel cree copias nuevas para que Compose
                                                // detecte el cambio y recomponga correctamente.
                                                
                                                // En cada canvi de pas, actualitzar steps_done via API i després refrescar dades
                                                val stepsDoneNow = pasosCompletados.count { it }
                                                viewModel.actualizarPasos(
                                                    dayId = dayId,
                                                    taskId = taskId,
                                                    stepsDone = stepsDoneNow.coerceAtMost(pasosCompletados.size)
                                                )

                                                // Informar cambio de completado a la tarea padre
                                                onTaskCompletedChange(taskId, pasosCompletados.all { it })
                                            }
                                        }
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        AsyncImage(
                                            model = paso.imagenUrl,
                                            contentDescription = null,
                                            modifier = Modifier.size(70.dp).graphicsLayer(alpha = if (done) 0.5f else 1f)
                                        )
                                        if (done) Icon(Icons.Default.Check, null, tint = Color(0xFF4CAF50), modifier = Modifier.size(50.dp))
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = paso.nombre,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Button(
                            onClick = {
                                for (i in pasosCompletados.indices) {
                                    pasosCompletados[i] = true
                                }
                                // Marcar tots: enviar steps_done = total passos i refrescar
                                viewModel.actualizarPasos(
                                    dayId = dayId,
                                    taskId = taskId,
                                    stepsDone = pasosCompletados.size
                                )

                                // Informar cambio de completado a la tarea padre
                                onTaskCompletedChange(taskId, true)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Text(stringResource(R.string.mark_all), color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = { mostrarPopupPasos = false }) { Text(stringResource(R.string.close)) }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (hora.isNotBlank()) {
            Text(
                hora,
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Black,
                color = mainTextColor
            )
        }
        Spacer(Modifier.height(20.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.clickable { mostrarPopupPasos = true }
        ) {
            AsyncImage(
                model = imagenUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(320.dp)
                    .scale(animacionEscala)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        width = if (estaCompletada) 6.dp else 0.dp,
                        color = Color(0xFF4CAF50),
                        shape = RoundedCornerShape(24.dp)
                    ),
                contentScale = ContentScale.Crop
            )

            // Check verde superpuesto cuando la actividad está completada
            if (estaCompletada) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-12).dp, y = (-12).dp)
                        .size(56.dp)
                        .background(Color(0xFF4CAF50), CircleShape)
                        .border(3.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(
            instruccion.uppercase(),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            color = mainTextColor,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun GardenView(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel
) {
    val spawnPoints = viewModel.spawnPoints

    Box(modifier = modifier) {
        // Background Image - Usamos bkg.png como único fondo
        Image(
            painter = painterResource(id = R.drawable.bkg),
            contentDescription = stringResource(R.string.garden_desc),
            modifier = Modifier
                .fillMaxSize()
                .scale(1.1f), // "Just a bit zoomed out" - applying scale slightly > 1.0 to ensure it covers even when cropped or if aspect ratio differs.
            contentScale = ContentScale.Crop
        )

        // Spawn Points
        val positions = listOf(
            // Fila inferior: 0, 1
            0.0f to 0.95f, // 0 (púrpura) - Más a la izquierda y más abajo
            1.0f to 0.95f, // 1 (verde) - Más a la derecha y más abajo
            // Fila central: 2, 3, 4
            0.0f to 0.45f, // 2 (amarilla) - Casi tocando la pared
            0.50f to 0.52f, // 3 (naranja) - Un poco más centrada/abajo
            1.0f to 0.55f, // 4 (azul) - Casi tocando la pared
            // Fila superior: 5, 6
            0.02f to 0.10f, // 5 (verde azulada) - Más a la izquierda y un poco más arriba
            0.98f to 0.10f  // 6 (roja oscura) - Más a la derecha y un poco más arriba
        )

        // Improved Spawn Points rendering
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val w = this.maxWidth
            val h = this.maxHeight
            positions.forEachIndexed { index, pos ->
                val isActive = spawnPoints.getOrElse(index) { false }

                // Ratios from art software: 0=783px, 1=727px, 2=600px, 3=687px, 4=555px, 5=560px, 6=720px
                val pixelSize = when(index) {
                    0 -> 783f
                    1 -> 727f
                    2 -> 600f
                    3 -> 687f
                    4 -> 555f
                    5 -> 560f
                    6 -> 720f
                    else -> 783f
                }
                // New size requirements: 0 is bigger (increased from 0.55f to 0.65f)
                // Flower 0 is the reference for the 783 unit scale.
                val size = w * 0.65f * (pixelSize / 783f)

                val florRes = when (index) {
                    0 -> R.drawable.flor0
                    1 -> R.drawable.flor1
                    2 -> R.drawable.flor2
                    3 -> R.drawable.flor3
                    4 -> R.drawable.flor4
                    5 -> R.drawable.flor5
                    6 -> R.drawable.flor6
                    else -> R.drawable.flor1
                }
                val sombraRes = when (index) {
                    0 -> R.drawable.flor0sombra
                    1 -> R.drawable.flor1sombra
                    2 -> R.drawable.flor2sombra
                    3 -> R.drawable.flor3sombra
                    4 -> R.drawable.flor4sombra
                    5 -> R.drawable.flor5sombra
                    6 -> R.drawable.flor6sombra
                    else -> R.drawable.flor1sombra
                }

                Box(
                    modifier = Modifier
                        .offset(
                            x = (w - size) * pos.first,
                            y = (h - size) * pos.second
                        )
                        .size(size),
                    contentAlignment = Alignment.Center
                ) {
                    if (isActive) {
                        Image(
                            painter = painterResource(id = florRes),
                            contentDescription = stringResource(R.string.flower_desc),
                            modifier = Modifier
                                .fillMaxSize()
                        )
                        // Overlay "off" image with luminosity blend mode when active
                        Image(
                            painter = painterResource(id = sombraRes),
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = 0.35f
                                    blendMode = BlendMode.Luminosity
                                }
                        )
                    } else {
                        // Shadow of the flower when not active
                        Image(
                            painter = painterResource(id = sombraRes),
                            contentDescription = stringResource(R.string.flower_inactive_desc),
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = 0.35f
                                    blendMode = BlendMode.Luminosity
                                }
                        )
                    }
                }
            }
        }
    }
}