package cat.oscar.plantyourday.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Caché local de una tarea de la agenda del usuario.
 * Cada fila = un slot horario con actividad asignada.
 */
@Entity(tableName = "tareas_cache")
data class TareaCacheEntity(

    /** Clave única compuesta: "{userId}_{fecha}_{hora}" */
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "user_id")
    val userId: String,

    /** Fecha en formato "dd-MM-yyyy" */
    @ColumnInfo(name = "fecha")
    val fecha: String,

    /** Hora de inicio 0-23 */
    @ColumnInfo(name = "hora")
    val hora: Int,

    /** Nombre de la actividad */
    @ColumnInfo(name = "nombre")
    val nombre: String,

    /** URL remota de la imagen de portada */
    @ColumnInfo(name = "cover_url")
    val coverUrl: String,

    /** Ruta local de la imagen de portada descargada en Internal Storage */
    @ColumnInfo(name = "cover_local")
    val coverLocal: String,
    val stepsDone: Int,
    val dayId: String,
    val taskId: String
)

