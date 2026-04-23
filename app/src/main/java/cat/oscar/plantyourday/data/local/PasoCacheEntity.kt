package cat.oscar.plantyourday.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Caché local de un paso (pictograma) dentro de una tarea.
 * Cada fila = un paso individual con su imagen descargada.
 */
@Entity(tableName = "pasos_cache")
data class PasoCacheEntity(

    /** Clave única: "{tareaId}_paso_{orden}" */
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    /** FK lógica a TareaCacheEntity.id */
    @ColumnInfo(name = "tarea_id")
    val tareaId: String,

    /** Nombre del paso */
    @ColumnInfo(name = "nombre")
    val nombre: String,

    /** URL remota de la imagen del pictograma */
    @ColumnInfo(name = "imagen_url")
    val imagenUrl: String,

    /** Ruta local de la imagen descargada en Internal Storage */
    @ColumnInfo(name = "imagen_local")
    val imagenLocal: String,

    /** Orden del paso dentro de la tarea (0-based) */
    @ColumnInfo(name = "orden")
    val orden: Int
)

