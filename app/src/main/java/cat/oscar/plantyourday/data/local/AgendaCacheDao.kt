package cat.oscar.plantyourday.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/**
 * DAO para las operaciones de caché de la agenda completa (tareas + pasos).
 */
@Dao
interface AgendaCacheDao {

    // ── Tareas ──

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTareas(tareas: List<TareaCacheEntity>)

    @Query("SELECT * FROM tareas_cache WHERE user_id = :userId AND fecha = :fecha ORDER BY hora ASC")
    suspend fun obtenerTareasPorUsuarioYFecha(userId: String, fecha: String): List<TareaCacheEntity>

    @Query("DELETE FROM tareas_cache WHERE user_id = :userId AND fecha = :fecha")
    suspend fun borrarTareasDeUsuarioYFecha(userId: String, fecha: String)

    // ── Pasos ──

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarPasos(pasos: List<PasoCacheEntity>)

    @Query("SELECT * FROM pasos_cache WHERE tarea_id = :tareaId ORDER BY orden ASC")
    suspend fun obtenerPasosDeTarea(tareaId: String): List<PasoCacheEntity>

    @Query("SELECT * FROM pasos_cache WHERE tarea_id IN (:tareaIds) ORDER BY orden ASC")
    suspend fun obtenerPasosDeTareas(tareaIds: List<String>): List<PasoCacheEntity>

    @Query("DELETE FROM pasos_cache WHERE tarea_id IN (SELECT id FROM tareas_cache WHERE user_id = :userId AND fecha = :fecha)")
    suspend fun borrarPasosDeUsuarioYFecha(userId: String, fecha: String)

    // ── Operaciones combinadas ──

    /**
     * Reemplaza atómicamente toda la caché de un usuario+fecha:
     * borra lo antiguo e inserta lo nuevo en una sola transacción.
     */
    @Transaction
    suspend fun reemplazarAgenda(
        userId: String,
        fecha: String,
        tareas: List<TareaCacheEntity>,
        pasos: List<PasoCacheEntity>
    ) {
        borrarPasosDeUsuarioYFecha(userId, fecha)
        borrarTareasDeUsuarioYFecha(userId, fecha)
        insertarTareas(tareas)
        insertarPasos(pasos)
    }

    /** Limpia toda la caché (útil al cerrar sesión). */
    @Query("DELETE FROM tareas_cache")
    suspend fun borrarTodasLasTareas()

    @Query("DELETE FROM pasos_cache")
    suspend fun borrarTodosLosPasos()

    @Transaction
    suspend fun borrarTodo() {
        borrarTodosLosPasos()
        borrarTodasLasTareas()
    }
}

