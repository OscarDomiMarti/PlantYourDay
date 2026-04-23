package cat.oscar.plantyourday.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Image
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cat.oscar.plantyourday.R
import cat.oscar.plantyourday.data.UserConfig
import cat.oscar.plantyourday.data.UserConfigPatchRequest
import cat.oscar.plantyourday.network.RetrofitClient
import kotlinx.coroutines.launch
import retrofit2.HttpException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserConfigScreen(
    alumno: Alumno,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Pre-resolve strings for use inside coroutines
    val strErrorLoadingConfig = stringResource(R.string.error_loading_config)
    val strConfigSaved = stringResource(R.string.config_saved)
    val strErrorSavingConfig = stringResource(R.string.error_saving_config)

    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Config fields
    var viewSchedule by remember { mutableStateOf(true) }
    var hourFrom by remember { mutableStateOf(6) }
    var hourTo by remember { mutableStateOf(23) }
    var viewTimeRange by remember { mutableStateOf(2) }
    var backgroundColor by remember { mutableStateOf("FFFFFF") }
    var skipCurrentActivity by remember { mutableStateOf(true) }
    var enableColoredHours by remember { mutableStateOf(false) }
    var morningFrom by remember { mutableStateOf(6) }
    var morningTo by remember { mutableStateOf(13) }
    var afternoonFrom by remember { mutableStateOf(14) }
    var afternoonTo by remember { mutableStateOf(19) }
    var nightFrom by remember { mutableStateOf(20) }
    var nightTo by remember { mutableStateOf(5) }
    var morningHourColors by remember { mutableStateOf("FFF9C4") }
    var afternoonHourColors by remember { mutableStateOf("FFE0B2") }
    var nightHourColors by remember { mutableStateOf("BBDEFB") }
    var language by remember { mutableStateOf("") }

    // String backing for hour text fields so the user can clear them freely.
    var hourFromText by remember { mutableStateOf("6") }
    var hourToText by remember { mutableStateOf("23") }
    var morningFromText by remember { mutableStateOf("6") }
    var morningToText by remember { mutableStateOf("13") }
    var afternoonFromText by remember { mutableStateOf("14") }
    var afternoonToText by remember { mutableStateOf("19") }
    var nightFromText by remember { mutableStateOf("20") }
    var nightToText by remember { mutableStateOf("5") }

    // Original values to detect changes
    var originalConfig by remember { mutableStateOf<UserConfig?>(null) }

    // Load config on first composition
    LaunchedEffect(alumno.id) {
        isLoading = true
        errorMsg = null
        try {
            val response = RetrofitClient.instance.getUserConfig(alumno.id)
            if (response.successful == true && response.data != null) {
                val cfg = response.data
                viewSchedule = cfg.safeViewSchedule()
                hourFrom = cfg.safeHourRange().getOrElse(0) { 6 }
                hourTo = cfg.safeHourRange().getOrElse(1) { 23 }
                viewTimeRange = cfg.safeViewTimeRange()
                backgroundColor = cfg.safeBackgroundColor()
                skipCurrentActivity = cfg.safeSkipCurrentActivity()
                enableColoredHours = cfg.safeEnableColoredHours()
                morningFrom = cfg.safeMorningHours().getOrElse(0) { 6 }
                morningTo = cfg.safeMorningHours().getOrElse(1) { 13 }
                afternoonFrom = cfg.safeAfternoonHours().getOrElse(0) { 14 }
                afternoonTo = cfg.safeAfternoonHours().getOrElse(1) { 19 }
                nightFrom = cfg.safeNightHours().getOrElse(0) { 20 }
                nightTo = cfg.safeNightHours().getOrElse(1) { 5 }
                morningHourColors = cfg.safeMorningHourColors()
                afternoonHourColors = cfg.safeAfternoonHourColors()
                nightHourColors = cfg.safeNightHourColors()
                language = cfg.safeLanguage() ?: ""
                originalConfig = cfg

                // Sync text fields
                hourFromText = hourFrom.toString()
                hourToText = hourTo.toString()
                morningFromText = morningFrom.toString()
                morningToText = morningTo.toString()
                afternoonFromText = afternoonFrom.toString()
                afternoonToText = afternoonTo.toString()
                nightFromText = nightFrom.toString()
                nightToText = nightTo.toString()
            } else {
                errorMsg = response.message ?: strErrorLoadingConfig
            }
        } catch (e: HttpException) {
            errorMsg = "HTTP ${e.code()}: ${e.message()}"
        } catch (e: Exception) {
            errorMsg = e.message ?: strErrorLoadingConfig
        } finally {
            isLoading = false
        }
    }

    fun saveConfig() {
        coroutineScope.launch {
            isSaving = true
            try {
                val orig = originalConfig
                val patch = UserConfigPatchRequest(
                    viewSchedule = if (viewSchedule != (orig?.safeViewSchedule() ?: true)) viewSchedule else null,
                    viewScheduleHourRange = if (
                        hourFrom != (orig?.safeHourRange()?.getOrElse(0) { 6 } ?: 6) ||
                        hourTo != (orig?.safeHourRange()?.getOrElse(1) { 23 } ?: 23)
                    ) listOf(hourFrom, hourTo) else null,
                    viewTimeRange = if (viewTimeRange != (orig?.safeViewTimeRange() ?: 2)) viewTimeRange else null,
                    backgroundColor = if (backgroundColor != (orig?.safeBackgroundColor() ?: "FFFFFF")) backgroundColor else null,
                    skipCurrentActivity = if (skipCurrentActivity != (orig?.safeSkipCurrentActivity() ?: true)) skipCurrentActivity else null,
                    language = run {
                        val origLang = orig?.safeLanguage() ?: ""
                        if (language != origLang) language else null
                    },
                    enableColoredHours = if (enableColoredHours != (orig?.safeEnableColoredHours() ?: false)) enableColoredHours else null,
                    morningHours = if (
                        morningFrom != (orig?.safeMorningHours()?.getOrElse(0) { 6 } ?: 6) ||
                        morningTo != (orig?.safeMorningHours()?.getOrElse(1) { 13 } ?: 13)
                    ) listOf(morningFrom, morningTo) else null,
                    afternoonHours = if (
                        afternoonFrom != (orig?.safeAfternoonHours()?.getOrElse(0) { 14 } ?: 14) ||
                        afternoonTo != (orig?.safeAfternoonHours()?.getOrElse(1) { 19 } ?: 19)
                    ) listOf(afternoonFrom, afternoonTo) else null,
                    nightHours = if (
                        nightFrom != (orig?.safeNightHours()?.getOrElse(0) { 20 } ?: 20) ||
                        nightTo != (orig?.safeNightHours()?.getOrElse(1) { 5 } ?: 5)
                    ) listOf(nightFrom, nightTo) else null,
                    morningHourColors = if (morningHourColors != (orig?.safeMorningHourColors() ?: "FFF9C4")) morningHourColors else null,
                    afternoonHourColors = if (afternoonHourColors != (orig?.safeAfternoonHourColors() ?: "FFE0B2")) afternoonHourColors else null,
                    nightHourColors = if (nightHourColors != (orig?.safeNightHourColors() ?: "BBDEFB")) nightHourColors else null
                )

                // Only PATCH if something changed
                if (patch.viewSchedule != null || patch.viewScheduleHourRange != null ||
                    patch.viewTimeRange != null || patch.backgroundColor != null ||
                    patch.skipCurrentActivity != null || patch.language != null ||
                    patch.enableColoredHours != null || patch.morningHours != null ||
                    patch.afternoonHours != null || patch.nightHours != null ||
                    patch.morningHourColors != null || patch.afternoonHourColors != null ||
                    patch.nightHourColors != null
                ) {
                    val resp = RetrofitClient.instance.patchUserConfig(alumno.id, patch)
                    if (resp.isSuccessful) {
                        // Update original to current values
                        originalConfig = UserConfig(
                            viewSchedule = viewSchedule,
                            viewScheduleHourRange = listOf(hourFrom, hourTo),
                            viewTimeRange = viewTimeRange,
                            backgroundColor = backgroundColor,
                            skipCurrentActivity = skipCurrentActivity,
                            language = language.ifBlank { null },
                            enableColoredHours = enableColoredHours,
                            morningHours = listOf(morningFrom, morningTo),
                            afternoonHours = listOf(afternoonFrom, afternoonTo),
                            nightHours = listOf(nightFrom, nightTo),
                            morningHourColors = morningHourColors,
                            afternoonHourColors = afternoonHourColors,
                            nightHourColors = nightHourColors
                        )
                        Toast.makeText(context, strConfigSaved, Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, strErrorSavingConfig, Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, strConfigSaved, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    "$strErrorSavingConfig: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                isSaving = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            stringResource(R.string.user_config),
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
                        @Suppress("DEPRECATION")
                        Icon(Icons.Default.ArrowBack, stringResource(R.string.back_desc), tint = Color(0xFF2D3748))
                    }
                },
                actions = {
                    IconButton(
                        onClick = { saveConfig() },
                        enabled = !isSaving && !isLoading
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = stringResource(R.string.save),
                                tint = Color(0xFF5B8DEF)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF0F4F8)
    ) { padding ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(stringResource(R.string.loading_config))
                    }
                }
            }

            errorMsg != null -> {
                Box(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(errorMsg!!, color = Color.Red, fontSize = 16.sp)
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // ── View Schedule Toggle ──
                    ConfigCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.view_schedule_label),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Switch(
                                checked = viewSchedule,
                                onCheckedChange = { viewSchedule = it },
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = Color(0xFF5B8DEF)
                                )
                            )
                        }
                    }

                    // ── Schedule Hour Range ──
                    ConfigCard {
                        Text(
                            stringResource(R.string.schedule_hour_range_label),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = hourFromText,
                                onValueChange = { v ->
                                    hourFromText = v
                                    v.toIntOrNull()?.let { if (it in 0..23) hourFrom = it }
                                },
                                label = { Text(stringResource(R.string.hour_from)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = hourToText,
                                onValueChange = { v ->
                                    hourToText = v
                                    v.toIntOrNull()?.let { if (it in 0..23) hourTo = it }
                                },
                                label = { Text(stringResource(R.string.hour_to)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // ── View Time Range ──
                    ConfigCard {
                        Text(
                            stringResource(R.string.view_time_range_label),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        val timeRangeOptions = listOf(
                            0 to stringResource(R.string.time_range_none),
                            1 to stringResource(R.string.time_range_partial),
                            2 to stringResource(R.string.time_range_complete)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            timeRangeOptions.forEach { (value, label) ->
                                val iconRes = when (value) {
                                    0 -> R.drawable.horaescondida
                                    1 -> R.drawable.horaparcial
                                    else -> R.drawable.horacompleta
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = iconRes),
                                        contentDescription = label,
                                        modifier = Modifier.height(120.dp)
                                            .aspectRatio(1f)
                                    )
                                    FilterChip(
                                        selected = viewTimeRange == value,
                                        onClick = { viewTimeRange = value },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(0xFF5B8DEF),
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // ── Background Color ──
                    ConfigCard {
                        Text(
                            stringResource(R.string.background_color_label),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        val paletteColors = listOf(
                            "FFFFFF" to "Blanco",
                            "F0F4F8" to "Gris claro",
                            "E2E8F0" to "Gris",
                            "FED7D7" to "Rosa claro",
                            "FEB2B2" to "Rosa",
                            "FC8181" to "Rojo claro",
                            "F56565" to "Rojo",
                            "FEFCBF" to "Amarillo claro",
                            "FAF089" to "Amarillo",
                            "ECC94B" to "Dorado",
                            "C6F6D5" to "Verde claro",
                            "9AE6B4" to "Verde menta",
                            "68D391" to "Verde",
                            "48BB78" to "Verde oscuro",
                            "BEE3F8" to "Azul claro",
                            "90CDF4" to "Azul cielo",
                            "63B3ED" to "Azul",
                            "4299E1" to "Azul medio",
                            "E9D8FD" to "Lavanda",
                            "D6BCFA" to "Púrpura claro",
                            "B794F4" to "Púrpura",
                            "9F7AEA" to "Violeta",
                            "FED7E2" to "Rosa pastel",
                            "FBB6CE" to "Fucsia claro",
                            "F687B3" to "Fucsia",
                            "FEEBC8" to "Melocotón",
                            "FBD38D" to "Naranja claro",
                            "F6AD55" to "Naranja",
                            "ED8936" to "Naranja oscuro",
                            "C4F1F9" to "Cian claro"
                        )

                        var colorDropdownExpanded by remember { mutableStateOf(false) }

                        // Color actual parseado
                        val parsedColor = try {
                            Color(android.graphics.Color.parseColor("#$backgroundColor"))
                        } catch (_: Exception) {
                            Color.White
                        }

                        // Nombre del color seleccionado (o hex personalizado)
                        val selectedLabel = paletteColors
                            .firstOrNull { it.first.equals(backgroundColor, ignoreCase = true) }
                            ?.second ?: "#$backgroundColor"

                        ExposedDropdownMenuBox(
                            expanded = colorDropdownExpanded,
                            onExpandedChange = { colorDropdownExpanded = it }
                        ) {
                            // Campo que muestra el color seleccionado
                            OutlinedTextField(
                                value = selectedLabel,
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                label = { Text(stringResource(R.string.background_color_label)) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(parsedColor)
                                            .border(1.5.dp, Color.LightGray, CircleShape)
                                    )
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = colorDropdownExpanded)
                                },
                                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                            )

                            ExposedDropdownMenu(
                                expanded = colorDropdownExpanded,
                                onDismissRequest = { colorDropdownExpanded = false }
                            ) {
                                paletteColors.forEach { (hex, label) ->
                                    val color = try {
                                        Color(android.graphics.Color.parseColor("#$hex"))
                                    } catch (_: Exception) {
                                        Color.White
                                    }
                                    val isSelected = backgroundColor.equals(hex, ignoreCase = true)
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(color)
                                                        .border(
                                                            width = if (isSelected) 2.5.dp else 1.dp,
                                                            color = if (isSelected) Color(0xFF5B8DEF) else Color.LightGray,
                                                            shape = CircleShape
                                                        )
                                                )
                                                Text(
                                                    text = label,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                )
                                                if (isSelected) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                    Icon(
                                                        Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = Color(0xFF5B8DEF),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            backgroundColor = hex
                                            colorDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // ── Skip Current Activity Toggle ──
                    ConfigCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.skip_current_activity_label),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Switch(
                                checked = skipCurrentActivity,
                                onCheckedChange = { skipCurrentActivity = it },
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = Color(0xFF5B8DEF)
                                )
                            )
                        }
                    }

                    // ── Language ──
                    ConfigCard {
                        Text(
                            stringResource(R.string.language_label),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        val languageOptions = listOf(
                            "" to stringResource(R.string.language_system),
                            "ca" to "Català",
                            "es" to "Español",
                            "en" to "English"
                        )
                        var langDropdownExpanded by remember { mutableStateOf(false) }
                        val selectedLangLabel = languageOptions
                            .firstOrNull { it.first == language }?.second
                            ?: stringResource(R.string.language_system)

                        ExposedDropdownMenuBox(
                            expanded = langDropdownExpanded,
                            onExpandedChange = { langDropdownExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedLangLabel,
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                label = { Text(stringResource(R.string.language_label)) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = langDropdownExpanded)
                                },
                                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = langDropdownExpanded,
                                onDismissRequest = { langDropdownExpanded = false }
                            ) {
                                languageOptions.forEach { (tag, label) ->
                                    val isSelected = language == tag
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            language = tag
                                            langDropdownExpanded = false
                                        },
                                        trailingIcon = {
                                            if (isSelected) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = Color(0xFF5B8DEF),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // ── Enable Colored Hours ──
                    ConfigCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.enable_colored_hours_label),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Switch(
                                checked = enableColoredHours,
                                onCheckedChange = { enableColoredHours = it },
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = Color(0xFF5B8DEF)
                                )
                            )
                        }

                        if (enableColoredHours) {
                            val hourColorPalette = listOf(
                                "FFF9C4" to stringResource(R.string.color_soft_yellow),
                                "FFF176" to stringResource(R.string.color_yellow),
                                "FFE0B2" to stringResource(R.string.color_soft_orange),
                                "FFCC80" to stringResource(R.string.color_orange),
                                "BBDEFB" to stringResource(R.string.color_soft_blue),
                                "90CAF9" to stringResource(R.string.color_blue),
                                "C8E6C9" to stringResource(R.string.color_soft_green),
                                "A5D6A7" to stringResource(R.string.color_green),
                                "F8BBD0" to stringResource(R.string.color_soft_pink),
                                "F48FB1" to stringResource(R.string.color_pink),
                                "D1C4E9" to stringResource(R.string.color_soft_purple),
                                "B39DDB" to stringResource(R.string.color_purple),
                                "B2EBF2" to stringResource(R.string.color_soft_cyan),
                                "80DEEA" to stringResource(R.string.color_cyan),
                                "FFCDD2" to stringResource(R.string.color_soft_red),
                                "EF9A9A" to stringResource(R.string.color_red)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Morning hours
                            Text(
                                stringResource(R.string.morning_hours_label),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFE6A700)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                OutlinedTextField(
                                    value = morningFromText,
                                    onValueChange = { v ->
                                        morningFromText = v
                                        v.toIntOrNull()?.let { if (it in 0..23) morningFrom = it }
                                    },
                                    label = { Text(stringResource(R.string.hour_from)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = morningToText,
                                    onValueChange = { v ->
                                        morningToText = v
                                        v.toIntOrNull()?.let { if (it in 0..23) morningTo = it }
                                    },
                                    label = { Text(stringResource(R.string.hour_to)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            HourColorPicker(
                                label = stringResource(R.string.morning_color_label),
                                selectedHex = morningHourColors,
                                palette = hourColorPalette,
                                onColorSelected = { morningHourColors = it }
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Afternoon hours
                            Text(
                                stringResource(R.string.afternoon_hours_label),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFE65100)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                OutlinedTextField(
                                    value = afternoonFromText,
                                    onValueChange = { v ->
                                        afternoonFromText = v
                                        v.toIntOrNull()?.let { if (it in 0..23) afternoonFrom = it }
                                    },
                                    label = { Text(stringResource(R.string.hour_from)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = afternoonToText,
                                    onValueChange = { v ->
                                        afternoonToText = v
                                        v.toIntOrNull()?.let { if (it in 0..23) afternoonTo = it }
                                    },
                                    label = { Text(stringResource(R.string.hour_to)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            HourColorPicker(
                                label = stringResource(R.string.afternoon_color_label),
                                selectedHex = afternoonHourColors,
                                palette = hourColorPalette,
                                onColorSelected = { afternoonHourColors = it }
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Night hours
                            Text(
                                stringResource(R.string.night_hours_label),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF1565C0)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                OutlinedTextField(
                                    value = nightFromText,
                                    onValueChange = { v ->
                                        nightFromText = v
                                        v.toIntOrNull()?.let { if (it in 0..23) nightFrom = it }
                                    },
                                    label = { Text(stringResource(R.string.hour_from)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = nightToText,
                                    onValueChange = { v ->
                                        nightToText = v
                                        v.toIntOrNull()?.let { if (it in 0..23) nightTo = it }
                                    },
                                    label = { Text(stringResource(R.string.hour_to)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            HourColorPicker(
                                label = stringResource(R.string.night_color_label),
                                selectedHex = nightHourColors,
                                palette = hourColorPalette,
                                onColorSelected = { nightHourColors = it }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // ── Save Button ──
                    Button(
                        onClick = { saveConfig() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5B8DEF)),
                        enabled = !isSaving
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.save),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfigCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HourColorPicker(
    label: String,
    selectedHex: String,
    palette: List<Pair<String, String>>,
    onColorSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    val parsedColor = try {
        Color(android.graphics.Color.parseColor("#$selectedHex"))
    } catch (_: Exception) {
        Color.White
    }

    val selectedLabel = palette
        .firstOrNull { it.first.equals(selectedHex, ignoreCase = true) }
        ?.second ?: "#$selectedHex"

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            leadingIcon = {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(parsedColor)
                        .border(1.5.dp, Color.LightGray, CircleShape)
                )
            },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            palette.forEach { (hex, colorLabel) ->
                val color = try {
                    Color(android.graphics.Color.parseColor("#$hex"))
                } catch (_: Exception) {
                    Color.White
                }
                val isSelected = selectedHex.equals(hex, ignoreCase = true)
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) Color(0xFF5B8DEF) else Color.LightGray,
                                        shape = CircleShape
                                    )
                            )
                            Text(
                                text = colorLabel,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.weight(1f))
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF5B8DEF),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    onClick = {
                        onColorSelected(hex)
                        expanded = false
                    }
                )
            }
        }
    }
}




