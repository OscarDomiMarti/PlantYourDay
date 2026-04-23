package cat.oscar.plantyourday.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidad Room que representa un pictograma guardado localmente.
 *
 * Cada fila almacena la información de un pictograma asociado a un usuario
 * y una fecha concreta, junto con la ruta al archivo de imagen descargado
 * en el almacenamiento interno del dispositivo.
 *
 * Esto permite que la app funcione completamente sin conexión a Internet
 * una vez que los datos han sido sincronizados.
 */
@Entity(tableName = "pictogramas")
data class PictogramaEntity(

    /** Identificador único del pictograma (viene del backend). */
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    /** ID del usuario al que pertenece este pictograma. */
    @ColumnInfo(name = "user_id")
    val userId: String,

    /**
     * Fecha del día al que corresponde el pictograma,
     * en formato "dd-MM-yyyy" para mantener coherencia con la API.
     */
    @ColumnInfo(name = "fecha")
    val fecha: String,

    /** Texto descriptivo asociado al pictograma (nombre de la actividad / paso). */
    @ColumnInfo(name = "texto_asociado")
    val textoAsociado: String,

    /**
     * Ruta absoluta al archivo de imagen guardado en el almacenamiento interno
     * del dispositivo (Internal Storage). Ej: /data/data/<package>/files/pictos/abc123.png
     */
    @ColumnInfo(name = "ruta_imagen_local")
    val rutaImagenLocal: String
)

