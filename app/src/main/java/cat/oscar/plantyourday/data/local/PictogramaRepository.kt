package cat.oscar.plantyourday.data.local

import android.content.Context
import android.util.Log
import cat.oscar.plantyourday.data.DayResponse
import cat.oscar.plantyourday.data.TodoApi
import cat.oscar.plantyourday.network.ApiConfig
import cat.oscar.plantyourday.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL

/**
 * Repositorio con estrategia **Offline-First** para la agenda del usuario.
 *
 * Flujo de [sincronizarYObtenerAgenda]:
 *
 *  1. Intenta descargar los datos del día desde la API.
 *  2. Si tiene éxito: descarga las imágenes al almacenamiento interno,
 *     guarda todo en Room (tareas + pasos con rutas locales) y devuelve desde Room.
 *  3. Si falla (sin conexión): carga directamente desde Room lo que ya estaba cacheado.
 *  4. La UI siempre recibe datos desde Room → fuente única de la verdad.
 *
 * Resultado: la app funciona sin internet usando los datos previamente sincronizados.
 */
class PictogramaRepository(private val context: Context) {

    private val agendaDao: AgendaCacheDao = AppDatabase.getInstance(context).agendaCacheDao()
    private val pictogramaDao: PictogramaDao = AppDatabase.getInstance(context).pictogramaDao()

    companion object {
        private const val TAG = "PictogramaRepo"
        private const val IMAGES_DIR = "pictos"
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  FUNCIÓN PRINCIPAL: sincronizar agenda y devolver datos locales
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Resultado de la sincronización: contiene las tareas y pasos cacheados,
     * listos para ser convertidos a objetos de UI (TareaHora, PasoUi).
     */
    data class AgendaLocal(
        val tareas: List<TareaCacheEntity>,
        val pasosPorTarea: Map<String, List<PasoCacheEntity>>
    )

    /**
     * Sincroniza la agenda del usuario para la fecha indicada.
     *
     * - CON internet: descarga datos de la API → guarda en Room → devuelve desde Room
     * - SIN internet: devuelve directamente desde Room (datos cacheados previamente)
     *
     * @return [AgendaLocal] con tareas y pasos listos para la UI.
     */
    suspend fun sincronizarYObtenerAgenda(
        userId: String,
        calendarId: String,
        fecha: String
    ): AgendaLocal {

        // ── PASO 1: Intentar sincronizar desde la red ──
        var sincronizoDesdeRed = false
        try {
            val respuesta: DayResponse = withContext(Dispatchers.IO) {
                RetrofitClient.instance.getTodayCalendar(calendarId, fecha)
            }

            if (respuesta.successful) {
                val dayInfo = respuesta.data?.days?.firstOrNull()
                val tareasApi = dayInfo?.todo.orEmpty()
                val dayId = dayInfo?.id ?: ""
                guardarAgendaEnCache(userId, fecha, tareasApi, dayId)
                sincronizoDesdeRed = true
                Log.d(TAG, "✅ Agenda sincronizada desde red: ${tareasApi.size} tareas")
            } else {
                Log.w(TAG, "⚠️ API respondió pero no fue exitosa: ${respuesta.message}")
            }
        } catch (e: Exception) {
            Log.w(TAG, "📴 Sin conexión o error de red, usando caché local: ${e.message}")
        }

        // ── PASO 2: Intentar fallback si la primera llamada falló ──
        if (!sincronizoDesdeRed) {
            try {
                val respuesta: DayResponse = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.getCalendarById(calendarId)
                }
                if (respuesta.successful) {
                    val dayInfo = respuesta.data?.days?.firstOrNull()
                    val tareasApi = dayInfo?.todo.orEmpty()
                    val dayId = dayInfo?.id ?: ""
                    guardarAgendaEnCache(userId, fecha, tareasApi, dayId)
                    sincronizoDesdeRed = true
                    Log.d(TAG, "✅ Agenda sincronizada desde fallback: ${tareasApi.size} tareas")
                }
            } catch (e: Exception) {
                Log.w(TAG, "📴 Fallback también falló, usando caché local: ${e.message}")
            }
        }

        // ── PASO 3: SIEMPRE devolver desde Room (fuente única de la verdad) ──
        return cargarAgendaDesdeCache(userId, fecha)
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  GUARDAR en Room: API → descarga imágenes → Room
    // ═══════════════════════════════════════════════════════════════════════

    private suspend fun guardarAgendaEnCache(
        userId: String,
        fecha: String,
        tareasApi: List<TodoApi>,
        dayId: String
    ) {
        val tareasEntidad = mutableListOf<TareaCacheEntity>()
        val pasosEntidad = mutableListOf<PasoCacheEntity>()

        for (tarea in tareasApi) {
            val hora = tarea.hourFrom
            if (hora !in 0..23) continue

            val coverUrl = ApiConfig.normalizeUrl(tarea.activity.cover)
            val coverLocal = if (coverUrl.isNotBlank()) {
                descargarImagenALocal(coverUrl) ?: ""
            } else ""

            val tareaId = "${userId}_${fecha}_$hora"

            tareasEntidad.add(
                TareaCacheEntity(
                    id = tareaId,
                    userId = userId,
                    fecha = fecha,
                    hora = hora,
                    nombre = tarea.activity.name,
                    coverUrl = coverUrl,
                    coverLocal = coverLocal,
                    stepsDone = tarea.stepsDone,
                    dayId = dayId,
                    taskId = tarea.actionId
                )
            )

            // Guardar pasos/pictogramas
            tarea.activity.pictograms.forEachIndexed { idx, picto ->
                val pictoUrl = ApiConfig.normalizeUrl(picto.url)
                val pictoLocal = if (pictoUrl.isNotBlank()) {
                    descargarImagenALocal(pictoUrl) ?: ""
                } else ""

                pasosEntidad.add(
                    PasoCacheEntity(
                        id = "${tareaId}_paso_$idx",
                        tareaId = tareaId,
                        nombre = picto.name,
                        imagenUrl = pictoUrl,
                        imagenLocal = pictoLocal,
                        orden = idx
                    )
                )
            }
        }

        // Transacción atómica: borra lo viejo e inserta lo nuevo
        agendaDao.reemplazarAgenda(userId, fecha, tareasEntidad, pasosEntidad)
        Log.d(TAG, "💾 Guardadas ${tareasEntidad.size} tareas y ${pasosEntidad.size} pasos en Room")
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  CARGAR desde Room → AgendaLocal
    // ═══════════════════════════════════════════════════════════════════════

    private suspend fun cargarAgendaDesdeCache(
        userId: String,
        fecha: String
    ): AgendaLocal {
        val tareas = agendaDao.obtenerTareasPorUsuarioYFecha(userId, fecha)
        val tareaIds = tareas.map { it.id }

        val pasosPorTarea: Map<String, List<PasoCacheEntity>> = if (tareaIds.isNotEmpty()) {
            agendaDao.obtenerPasosDeTareas(tareaIds).groupBy { it.tareaId }
        } else {
            emptyMap()
        }

        Log.d(TAG, "📖 Cargadas ${tareas.size} tareas desde caché local")
        return AgendaLocal(tareas, pasosPorTarea)
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Descarga de imágenes al almacenamiento interno
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Descarga la imagen de la URL y la guarda en Internal Storage.
     * Si ya existe (deduplicado por hash de URL), retorna la ruta directamente.
     *
     * @return ruta absoluta del archivo local, o null si falla.
     */
    private suspend fun descargarImagenALocal(url: String): String? {
        return withContext(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, IMAGES_DIR)
                if (!dir.exists()) dir.mkdirs()

                // Hash de la URL como nombre para deduplicar
                val nombreArchivo = "${url.hashCode()}.img"
                val archivo = File(dir, nombreArchivo)

                // Si ya existe, no re-descargar
                if (archivo.exists()) {
                    return@withContext archivo.absolutePath
                }

                val bytes = URL(url).readBytes()
                FileOutputStream(archivo).use { it.write(bytes) }

                Log.d(TAG, "📥 Imagen descargada: ${archivo.name}")
                archivo.absolutePath
            } catch (e: Exception) {
                Log.e(TAG, "❌ Error descargando imagen ($url): ${e.message}")
                null
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Utilidades públicas
    // ═══════════════════════════════════════════════════════════════════════

    /** Borra toda la caché (al cerrar sesión). */
    suspend fun limpiarTodo() {
        agendaDao.borrarTodo()
        pictogramaDao.borrarTodos()
        val dir = File(context.filesDir, IMAGES_DIR)
        if (dir.exists()) dir.deleteRecursively()
        Log.d(TAG, "🗑️ Caché completa eliminada")
    }
}
