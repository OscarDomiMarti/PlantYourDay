package cat.oscar.plantyourday.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cat.oscar.plantyourday.data.DayResponse
import cat.oscar.plantyourday.data.DayApi
import cat.oscar.plantyourday.data.TodoApi
import cat.oscar.plantyourday.data.CalendarTodoRequest
import cat.oscar.plantyourday.data.UpdateStepsRequest
import cat.oscar.plantyourday.data.UserConfig
import cat.oscar.plantyourday.data.local.PictogramaRepository
import cat.oscar.plantyourday.network.ApiConfig
import cat.oscar.plantyourday.network.RetrofitClient
import cat.oscar.plantyourday.network.SessionManager
import cat.oscar.plantyourday.utils.ResolvedUserConfig
import cat.oscar.plantyourday.utils.resolveUserConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar

data class TareaHora(
    val hora: Int,
    val nombre: String = "Libre",
    val imagenUrl: String? = null,
    val esTareaReal: Boolean = false,
    val pasos: List<PasoUi> = emptyList(),
    val dayId: String = "",
    val taskId: String = ""
)

data class PasoUi(
    val nombre: String,
    val imagenUrl: String,
    val completado: Boolean = false
)

class MainViewModel(context: Context? = null) : ViewModel() {

    private val sessionManager: SessionManager? = context?.let { SessionManager(it) }
    private val repository: PictogramaRepository? = context?.let { PictogramaRepository(it.applicationContext) }

    val agenda = mutableStateListOf<TareaHora>().apply {
        repeat(24) { add(TareaHora(it)) }
    }

    // --- Garden State ---
    val spawnPoints = mutableStateListOf<Boolean>().apply {
        repeat(7) { add(false) }
    }


    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    // Load cached language immediately so the UI doesn't flash the system locale.
    private val _userConfig = MutableStateFlow(
        resolveUserConfig(null).let { default ->
            val cachedLang = sessionManager?.getLanguage()
            if (cachedLang != null) default.copy(language = cachedLang) else default
        }
    )
    val userConfig: StateFlow<ResolvedUserConfig> = _userConfig

    /**
     * Emits `true` when the API returns a language different from what was
     * previously cached, meaning the Activity must recreate to apply the new locale
     * at the base-context level.
     */
    private val _languageChanged = MutableStateFlow(false)
    val languageChanged: StateFlow<Boolean> = _languageChanged

    private val mongoIdRegex = Regex("^[a-fA-F0-9]{24}$")

    private fun fechaHoyParaApi(): String {
        // --- INICIO CÓDIGO HARDCODEADO ---
        // Línea original comentada para no borrarla:
        // return SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())

        // Retornamos la fecha hardcodeada solicitada:
        return "12-03-2026"
    }

    private fun getFechasUltimos7Dias(): String {
        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
        val cal = Calendar.getInstance()

        // Usamos la fecha base del proyecto como "hoy" para consistencia con el resto del código
        // 12-03-2026
        cal.set(2026, Calendar.MARCH, 12)

        val fechas = mutableListOf<String>()
        repeat(7) {
            fechas.add(sdf.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return fechas.joinToString(",")
    }

    private fun resetAgenda() {
        agenda.clear()
        repeat(24) { agenda.add(TareaHora(it)) }
    }

    private fun normalizarUrl(url: String?): String = ApiConfig.normalizeUrl(url)

    private fun getFechaOffset(offset: Int): String {
        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
        val cal = Calendar.getInstance()
        cal.set(2026, Calendar.MARCH, 12)
        cal.add(Calendar.DAY_OF_YEAR, -offset)
        return sdf.format(cal.time)
    }

    private suspend fun obtenerDiaPorUsuario(): DayResponse? {
        val userId = sessionManager?.getUserId()?.trim().orEmpty()
        val calendarId = sessionManager?.getCalendarId()?.trim().orEmpty()

        val idParaCalendario = when {
            calendarId.matches(mongoIdRegex) -> calendarId
            userId.matches(mongoIdRegex) -> userId
            else -> ""
        }

        if (idParaCalendario.isBlank()) {
            _errorMessage.value = "No hay calendarId/userId valido en sesion (24 caracteres hex)."
            return null
        }

        val fecha = fechaHoyParaApi()

        return try {
            // En tu backend suele ser necesario enviar la fecha: /calendar/{id}?d=dd-MM-yyyy
            Log.d("MainViewModel", "GET /calendar/$idParaCalendario?d=$fecha")
            RetrofitClient.instance.getTodayCalendar(idParaCalendario, fecha)
        } catch (e: HttpException) {
            val errorBody = e.response()?.errorBody()?.string().orEmpty()

            // Fallback por compatibilidad para entornos que aceptan /calendar/{id} sin query.
            if (e.code() == 400 || e.code() == 404) {
                return try {
                    Log.d("MainViewModel", "Fallback: GET /calendar/$idParaCalendario")
                    RetrofitClient.instance.getCalendarById(idParaCalendario)
                } catch (e2: HttpException) {
                    val body2 = e2.response()?.errorBody()?.string().orEmpty()
                    Log.e("MainViewModel", "HTTP ${e2.code()} en fallback calendario: $body2", e2)
                    _errorMessage.value = "HTTP ${e2.code()} en calendario/{id}"
                    null
                } catch (e2: Exception) {
                    Log.e("MainViewModel", "Error en fallback calendario: ${e2.message}", e2)
                    _errorMessage.value = e2.message ?: "No se pudo cargar el calendario"
                    null
                }
            }

            Log.e("MainViewModel", "HTTP ${e.code()} al obtener calendario: $errorBody", e)
            _errorMessage.value = "HTTP ${e.code()} al obtener calendario"
            null
        } catch (e: Exception) {
            Log.e("MainViewModel", "Error al obtener calendario: ${e.message}", e)
            _errorMessage.value = e.message ?: "No se pudo cargar el calendario"
            null
        }
    }

    fun actualizarPasos(dayId: String, taskId: String, stepsDone: Int) {
        if (dayId.isBlank() || taskId.isBlank()) {
            Log.w("MainViewModel", "dayId o taskId vacíos, no se puede actualizar pasos")
            return
        }

        // Actualización optimista local: actualizar la agenda inmediatamente
        // para que la UI (tick verde en la lista) reaccione sin esperar a la API.
        for (i in agenda.indices) {
            val tarea = agenda[i]
            if (tarea.taskId == taskId && tarea.esTareaReal) {
                val nuevoPasos = tarea.pasos.mapIndexed { index, paso ->
                    paso.copy(completado = index < stepsDone)
                }
                agenda[i] = tarea.copy(pasos = nuevoPasos)
                break
            }
        }

        viewModelScope.launch {
            try {
                val response = RetrofitClient.instance.updateTaskSteps(
                    dayId = dayId,
                    taskId = taskId,
                    request = UpdateStepsRequest(stepsDone = stepsDone)
                )
                if (response.isSuccessful) {
                    Log.d("MainViewModel", "Pasos actualizados correctamente: $stepsDone")
                    // Refresco suave: mantiene la agenda actual en pantalla para no cerrar el popup.
                    cargarDatos(preserveCurrentAgenda = true, showLoading = false)
                } else {
                    Log.e("MainViewModel", "Error al actualizar pasos: ${response.code()}")
                }
            } catch (e: Exception) {
                Log.e("MainViewModel", "Excepción al actualizar pasos: ${e.message}")
            }
        }
    }

    fun cargarConfiguracionUsuarioActual() {
        viewModelScope.launch {
            val userId = sessionManager?.getUserId()?.trim().orEmpty()
            val previousLanguage = sessionManager?.getLanguage()

            try {
                Log.d("MainViewModel", "⚙️ Cargando configuración del usuario actual con GET /config")
                val response = RetrofitClient.instance.getConfig()
                if (response.successful == true && response.data != null) {
                    applyAndCacheConfig(response.data, previousLanguage)
                    Log.d("MainViewModel", "✅ Configuración cargada desde /config: ${_userConfig.value}")
                    return@launch
                }

                Log.w("MainViewModel", "⚠️ /config no devolvió datos válidos. Se intentará fallback por userId=$userId")
            } catch (e: Exception) {
                Log.w("MainViewModel", "⚠️ Falló GET /config. Se intentará fallback por userId=$userId. ${e.message}")
            }

            if (userId.isNotBlank()) {
                try {
                    val response = RetrofitClient.instance.getUserConfig(userId)
                    if (response.successful == true && response.data != null) {
                        applyAndCacheConfig(response.data, previousLanguage)
                        Log.d("MainViewModel", "✅ Configuración cargada desde users/{id}/config: ${_userConfig.value}")
                        return@launch
                    }

                    Log.w("MainViewModel", "⚠️ Fallback users/{id}/config sin datos válidos para $userId")
                } catch (e: Exception) {
                    Log.w("MainViewModel", "⚠️ Falló fallback users/{id}/config para $userId. ${e.message}")
                }
            }

            Log.w("MainViewModel", "⚠️ No se pudo cargar la configuración. Se aplican valores por defecto.")
            _userConfig.value = resolveUserConfig(null)
        }
    }

    /**
     * Applies the resolved config, persists the language to SharedPreferences
     * and signals when the language changed compared to the previously cached value.
     */
    private fun applyAndCacheConfig(config: UserConfig, previousLanguage: String?) {
        val resolved = resolveUserConfig(config)
        _userConfig.value = resolved

        // Persist the new language so it's available immediately on next launch.
        val newLanguage = resolved.language
        sessionManager?.saveLanguage(newLanguage)

        // If the language actually changed compared to what was cached before
        // this API call, the Activity needs to recreate to update attachBaseContext.
        if (newLanguage != previousLanguage) {
            Log.d("MainViewModel", "🌐 Idioma cambiado: $previousLanguage → $newLanguage — señalando recreación")
            _languageChanged.value = true
        }
    }

    /** Call after the Activity has handled the recreation signal. */
    fun onLanguageChangeHandled() {
        _languageChanged.value = false
    }

    fun cargarDatos(
        preserveCurrentAgenda: Boolean = false,
        showLoading: Boolean = true
    ) {
        viewModelScope.launch {
            try {
                Log.d("MainViewModel", "🚀 cargarDatos() iniciado")
                if (showLoading) _isLoading.value = true
                _errorMessage.value = null

                // En refresco suave no vaciamos la agenda para evitar parpadeos/cierre de popup.
                if (!preserveCurrentAgenda) {
                    resetAgenda()
                }

                val userId = sessionManager?.getUserId()?.trim().orEmpty()
                val calendarId = sessionManager?.getCalendarId()?.trim().orEmpty()

                val idParaCalendario = when {
                    calendarId.matches(mongoIdRegex) -> calendarId
                    userId.matches(mongoIdRegex) -> userId
                    else -> ""
                }

                if (idParaCalendario.isBlank() || userId.isBlank()) {
                    _errorMessage.value = "No hay calendarId/userId valido en sesion."
                    return@launch
                }

                // ── 1. Cargar flores (Días desde reset) ──
                try {
                    Log.d("MainViewModel", "Cargando días desde el último reset")
                    val resDays = RetrofitClient.instance.getDaysSinceReset(userId)
                    if (resDays.successful) {
                        val count = resDays.data?.daysSinceReset ?: 0
                        val cappedCount = if (count > 7) 7 else count
                        repeat(7) { i ->
                            if (i < spawnPoints.size) {
                                spawnPoints[i] = i < cappedCount
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e("MainViewModel", "Error cargando días desde reset: ${e.message}")
                }

                // ── 2. Cargar agenda (hoy) - OFFLINE-FIRST ──
                val fecha = fechaHoyParaApi()

                // ── OFFLINE-FIRST: sincronizar red → Room → UI ──
                val repo = repository

                if (repo != null) {
                    val agendaLocal = repo.sincronizarYObtenerAgenda(userId, idParaCalendario, fecha)

                    if (agendaLocal.tareas.isNotEmpty()) {
                        // Poblar la agenda desde la caché local (fuente única de la verdad)
                        agendaLocal.tareas.forEach { tareaCache ->
                            val hour = tareaCache.hora
                            if (hour in 0..23) {
                                val pasos = agendaLocal.pasosPorTarea[tareaCache.id].orEmpty()
                                var stepsDone = tareaCache.stepsDone // Extraído de Room

                                // Si estamos haciendo un refresco suave (preserveCurrentAgenda),
                                // no revertir el progreso de pasos que ya fue actualizado
                                // optimistamente en local (evita race condition con la API).
                                if (preserveCurrentAgenda) {
                                    val existente = agenda.getOrNull(hour)
                                    if (existente != null && existente.esTareaReal && existente.taskId == tareaCache.taskId) {
                                        val localStepsDone = existente.pasos.count { it.completado }
                                        if (localStepsDone > stepsDone) {
                                            stepsDone = localStepsDone
                                        }
                                    }
                                }

                                val pasosVisuales = pasos.sortedBy { it.orden }.mapIndexed { index, paso ->
                                    val imagenPaso = if (paso.imagenLocal.isNotBlank() && File(paso.imagenLocal).exists()) {
                                        File(paso.imagenLocal).toURI().toString()
                                    } else {
                                        paso.imagenUrl
                                    }
                                    PasoUi(
                                        nombre = paso.nombre,
                                        imagenUrl = imagenPaso,
                                        completado = index < stepsDone // Lógica de completado recuperada
                                    )
                                }

                                // Usar imagen local si existe, sino la URL remota
                                val imagenCover = if (tareaCache.coverLocal.isNotBlank() && File(tareaCache.coverLocal).exists()) {
                                    File(tareaCache.coverLocal).toURI().toString()
                                } else {
                                    tareaCache.coverUrl
                                }

                                agenda[hour] = TareaHora(
                                    hora = hour,
                                    nombre = tareaCache.nombre,
                                    imagenUrl = imagenCover,
                                    esTareaReal = true,
                                    pasos = pasosVisuales,
                                    dayId = tareaCache.dayId,   // Recuperado de Room
                                    taskId = tareaCache.taskId  // Recuperado de Room
                                )

                                Log.d("MainViewModel", "✅ [CACHE] Tarea en agenda[$hour]: ${tareaCache.nombre}")
                            }
                        }
                        Log.d("MainViewModel", "🎉 Agenda cargada: ${agendaLocal.tareas.size} tareas")
                    } else {
                        Log.w("MainViewModel", "⚠️ No hay datos en la caché local ni en la red")
                        _errorMessage.value = "No hay datos disponibles. Conecta a internet para sincronizar."
                    }
                } else {
                    // Fallback
                    cargarDatosDesdeApiDirectamente(preserveCurrentAgenda)
                }

            } catch (e: Exception) {
                Log.e("MainViewModel", "❌ Error fatal cargando el calendario: ${e.message}", e)
                _errorMessage.value = e.message
            } finally {
                if (showLoading) _isLoading.value = false
            }
        }
    }

    /**
     * Fallback: carga datos directamente de la API sin caché.
     */
    private suspend fun cargarDatosDesdeApiDirectamente(preserveCurrentAgenda: Boolean = false) {
        val diaRespuesta = obtenerDiaPorUsuario()

        if (diaRespuesta == null || !diaRespuesta.successful) {
            _errorMessage.value = diaRespuesta?.message ?: "Error de API"
            return
        }

        val dayId = diaRespuesta.data?.days?.firstOrNull()?.id ?: ""
        val tareasDelDia = diaRespuesta.data?.days?.firstOrNull()?.todo.orEmpty()

        tareasDelDia.forEach { tareaApi ->
            val hour = tareaApi.hourFrom
            if (hour in 0..23) {
                var stepsDone = tareaApi.stepsDone

                // Proteger actualización optimista local
                if (preserveCurrentAgenda) {
                    val existente = agenda.getOrNull(hour)
                    if (existente != null && existente.esTareaReal && existente.taskId == tareaApi.actionId) {
                        val localStepsDone = existente.pasos.count { it.completado }
                        if (localStepsDone > stepsDone) {
                            stepsDone = localStepsDone
                        }
                    }
                }

                val pasosVisuales = tareaApi.activity.pictograms.mapIndexed { index, picto ->
                    PasoUi(
                        nombre = picto.name,
                        imagenUrl = normalizarUrl(picto.url),
                        completado = index < stepsDone
                    )
                }

                agenda[hour] = TareaHora(
                    hora = hour,
                    nombre = tareaApi.activity.name,
                    imagenUrl = normalizarUrl(tareaApi.activity.cover),
                    esTareaReal = true,
                    pasos = pasosVisuales,
                    dayId = dayId,
                    taskId = tareaApi.actionId
                )
            }
        }
    }

    // ── Get Activities For Day: obtener actividades de un día seleccionado ──

    private val _selectedDayActivities = MutableStateFlow<List<TodoApi>>(emptyList())
    val selectedDayActivities: StateFlow<List<TodoApi>> = _selectedDayActivities

    /** Mapa indexado por hour_from → TodoApi para consulta rápida por franja horaria. */
    private val _activitiesByHour = MutableStateFlow<Map<Int, TodoApi>>(emptyMap())
    val activitiesByHour: StateFlow<Map<Int, TodoApi>> = _activitiesByHour

    private val _selectedDayId = MutableStateFlow<String?>(null)
    val selectedDayId: StateFlow<String?> = _selectedDayId

    private val _isLoadingDay = MutableStateFlow(false)
    val isLoadingDay: StateFlow<Boolean> = _isLoadingDay

    /**
     * Convierte una lista de [TodoApi] en un Map<Int, TodoApi>
     * donde la clave es [TodoApi.hourFrom].
     *
     * Si dos actividades comparten la misma hora de inicio,
     * se conserva la primera encontrada.
     */
    private fun mapTodoByHour(todos: List<TodoApi>): Map<Int, TodoApi> {
        val map = mutableMapOf<Int, TodoApi>()
        for (todo in todos) {
            if (!map.containsKey(todo.hourFrom)) {
                map[todo.hourFrom] = todo
            } else {
                Log.w("MainViewModel", "⚠️ Hora ${todo.hourFrom} duplicada: se conserva '${map[todo.hourFrom]?.activity?.name}', se descarta '${todo.activity.name}'")
            }
        }
        return map
    }

    /**
     * Obtiene las actividades programadas para un día y usuario concretos.
     * Se invoca al seleccionar un día en el calendario.
     *
     * GET /calendar/{user_id}?d=date
     *
     * @param userId ID del usuario (parámetro de ruta)
     * @param date   Fecha en formato dd-MM-yyyy (query param "d")
     */
    fun getActivitiesForDay(userId: String, date: String) {
        viewModelScope.launch {
            try {
                _isLoadingDay.value = true
                _errorMessage.value = null
                _selectedDayActivities.value = emptyList()
                _activitiesByHour.value = emptyMap()
                _selectedDayId.value = null

                Log.d("MainViewModel", "📅 GET /calendar/$userId?d=$date")

                val response = RetrofitClient.instance.getActivitiesForDay(userId, date)

                if (!response.successful) {
                    Log.e("MainViewModel", "❌ API error: ${response.message}")
                    _errorMessage.value = response.message ?: "Error al obtener el día"
                    return@launch
                }

                val dayApi: DayApi? = response.data?.days?.firstOrNull()

                if (dayApi == null) {
                    Log.w("MainViewModel", "⚠️ No se encontró información para la fecha $date")
                    _errorMessage.value = "No hay datos para la fecha seleccionada"
                    return@launch
                }

                // Guardamos el ID del día (necesario para POST /calendar/{day_id}/todo)
                _selectedDayId.value = dayApi.id

                // Lista completa de todos
                _selectedDayActivities.value = dayApi.todo

                // Mapa indexado por hora para acceso rápido desde la UI
                _activitiesByHour.value = mapTodoByHour(dayApi.todo)

                Log.d("MainViewModel",
                    "✅ Día ${dayApi.id} cargado: ${dayApi.todo.size} actividades para $date " +
                    "→ horas ocupadas: ${_activitiesByHour.value.keys.sorted()}"
                )

            } catch (e: HttpException) {
                val body = e.response()?.errorBody()?.string().orEmpty()
                Log.e("MainViewModel", "❌ HttpException ${e.code()}: $body", e)
                _errorMessage.value = "Error HTTP ${e.code()}: $body"
            } catch (e: Exception) {
                Log.e("MainViewModel", "❌ Error obteniendo actividades del día: ${e.message}", e)
                _errorMessage.value = e.message ?: "Error desconocido al cargar el día"
            } finally {
                _isLoadingDay.value = false
            }
        }
    }

    // ── Save All: asignar actividad a un día/horario ──────────────────

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving

    private val _saveSuccess = MutableStateFlow<Boolean?>(null)
    val saveSuccess: StateFlow<Boolean?> = _saveSuccess

    /**
     * Asigna una actividad a un día y horario concretos.
     * Se invoca al pulsar "Save All".
     *
     * @param dayId    ID del día en el calendario (parámetro de ruta)
     * @param actionId ID de la actividad a asignar
     * @param hourFrom Hora de inicio (0-23)
     * @param hourTo   Hora de fin (0-23)
     */
    fun assignTodoToDay(dayId: String, actionId: String, hourFrom: Int, hourTo: Int) {
        viewModelScope.launch {
            try {
                _isSaving.value = true
                _errorMessage.value = null
                _saveSuccess.value = null

                val request = CalendarTodoRequest(
                    actionId = actionId,
                    hourFrom = hourFrom,
                    hourTo   = hourTo
                )

                Log.d("MainViewModel", "📤 POST /calendar/$dayId/todo  body=$request")

                val response = RetrofitClient.instance.addTodoToDay(dayId, request)

                if (response.isSuccessful) {
                    Log.d("MainViewModel", "✅ Todo asignado correctamente al día $dayId")
                    _saveSuccess.value = true
                    // Recargar agenda para reflejar el cambio
                    cargarDatos()
                } else {
                    val errorBody = response.errorBody()?.string().orEmpty()
                    Log.e("MainViewModel", "❌ Error HTTP ${response.code()}: $errorBody")
                    _errorMessage.value = "Error ${response.code()}: $errorBody"
                    _saveSuccess.value = false
                }
            } catch (e: HttpException) {
                val body = e.response()?.errorBody()?.string().orEmpty()
                Log.e("MainViewModel", "❌ HttpException ${e.code()}: $body", e)
                _errorMessage.value = "Error HTTP ${e.code()}: $body"
                _saveSuccess.value = false
            } catch (e: Exception) {
                Log.e("MainViewModel", "❌ Error asignando todo: ${e.message}", e)
                _errorMessage.value = e.message ?: "Error desconocido al guardar"
                _saveSuccess.value = false
            } finally {
                _isSaving.value = false
            }
        }
    }

    /** Resetea el estado de guardado (útil tras mostrar un Snackbar). */
    fun clearSaveState() {
        _saveSuccess.value = null
    }

    // ── Save Activity To Calendar: POST /calendar/{day_id}/todo?d=date ──

    /**
     * Guarda una actividad en el calendario de un día concreto.
     * Combina @Path("day_id"), @Query("d") y @Body.
     *
     * Ejemplo de URL: POST /calendar/69b051ec9ad9632fc5ee0740/todo?d=12-02-2026
     *
     * @param dayId    ID del día en el calendario (path param)
     * @param date     Fecha en formato dd-MM-yyyy (query param "d")
     * @param actionId ID de la actividad ya creada en el backend
     * @param hourFrom Hora de inicio (0-23)
     * @param hourTo   Hora de fin (0-23)
     */
    fun saveActivityToCalendar(
        dayId: String,
        date: String,
        actionId: String,
        hourFrom: Int,
        hourTo: Int
    ) {
        viewModelScope.launch {
            try {
                _isSaving.value = true
                _errorMessage.value = null
                _saveSuccess.value = null

                val request = CalendarTodoRequest(
                    actionId = actionId,
                    hourFrom = hourFrom,
                    hourTo   = hourTo
                )

                Log.d("MainViewModel", "📤 POST /calendar/$dayId/todo?d=$date  body=$request")

                val response = RetrofitClient.instance.saveTodoToDay(dayId, date, request)

                if (response.isSuccessful) {
                    Log.d("MainViewModel", "✅ Actividad asignada al día $dayId ($date) en horario $hourFrom-$hourTo")
                    _saveSuccess.value = true
                    cargarDatos()
                } else {
                    val errorBody = response.errorBody()?.string().orEmpty()
                    Log.e("MainViewModel", "❌ Error HTTP ${response.code()}: $errorBody")
                    _errorMessage.value = "Error ${response.code()}: $errorBody"
                    _saveSuccess.value = false
                }
            } catch (e: HttpException) {
                val body = e.response()?.errorBody()?.string().orEmpty()
                Log.e("MainViewModel", "❌ HttpException ${e.code()}: $body", e)
                _errorMessage.value = "Error HTTP ${e.code()}: $body"
                _saveSuccess.value = false
            } catch (e: Exception) {
                Log.e("MainViewModel", "❌ Error guardando actividad en calendario: ${e.message}", e)
                _errorMessage.value = e.message ?: "Error desconocido al guardar"
                _saveSuccess.value = false
            } finally {
                _isSaving.value = false
            }
        }
    }
}

class MainViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}