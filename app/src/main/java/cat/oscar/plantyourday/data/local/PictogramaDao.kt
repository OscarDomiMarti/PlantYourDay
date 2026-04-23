package cat.oscar.plantyourday.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/**
 * Data Access Object para la tabla de pictogramas.
 *
 * Todas las funciones son suspendidas para integrarse con Corrutinas de Kotlin
 * y no bloquear el hilo principal.
 */
@Dao
interface PictogramaDao {

    /**
     * Inserta una lista de pictogramas en la base de datos local.
     * Si ya existe un pictograma con el mismo [PictogramaEntity.id],
     * se reemplaza con los datos nuevos (REPLACE).
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarPictogramas(pictogramas: List<PictogramaEntity>)

    /**
     * Obtiene todos los pictogramas de un usuario para una fecha específica.
     * Esta es la consulta principal: devuelve los datos locales que se muestran en la UI.
     *
     * @param userId ID del usuario.
     * @param fecha  Fecha en formato "dd-MM-yyyy".
     * @return Lista de pictogramas almacenados localmente.
     */
    @Query("SELECT * FROM pictogramas WHERE user_id = :userId AND fecha = :fecha")
    suspend fun obtenerPictogramasPorUsuarioYFecha(userId: String, fecha: String): List<PictogramaEntity>

    /**
     * Elimina todos los pictogramas de fechas anteriores a la indicada,
     * útil para limpiar la caché y liberar espacio en disco.
     *
     * NOTA: Como la fecha se almacena en formato "dd-MM-yyyy" (String),
     * la comparación lexicográfica NO funciona correctamente para ordenar fechas.
     * Para una limpieza fiable se borran todos los registros cuya fecha
     * NO sea la fecha actual.
     *
     * @param fechaActual Fecha de hoy en formato "dd-MM-yyyy".
     */
    @Query("DELETE FROM pictogramas WHERE fecha != :fechaActual")
    suspend fun borrarPictogramasAntiguos(fechaActual: String)

    /**
     * Elimina TODOS los pictogramas de la tabla (útil al cerrar sesión).
     */
    @Query("DELETE FROM pictogramas")
    suspend fun borrarTodos()
}

