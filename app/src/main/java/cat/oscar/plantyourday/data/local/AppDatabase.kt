package cat.oscar.plantyourday.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Base de datos Room de la aplicación.
 *
 * Utiliza el patrón Singleton para garantizar que solo exista una instancia
 * de la base de datos en toda la app, evitando problemas de concurrencia.
 *
 * Si en el futuro se añaden más entidades, se deben incluir en el array
 * [entities] y subir el número de [version].
 */
@Database(
    entities = [
        PictogramaEntity::class,
        TareaCacheEntity::class,
        PasoCacheEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    /** Proporciona acceso al DAO de pictogramas. */
    abstract fun pictogramaDao(): PictogramaDao

    /** Proporciona acceso al DAO de la agenda en caché. */
    abstract fun agendaCacheDao(): AgendaCacheDao

    companion object {

        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Devuelve la instancia única de la base de datos.
         * Si todavía no existe, la crea de forma thread-safe.
         *
         * @param context Contexto de la aplicación (se usa applicationContext internamente).
         */
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "plantyourday_db"
                )
                    // Si en el futuro se cambia el esquema y no se quiere crear
                    // una migración, se puede usar fallbackToDestructiveMigration()
                    // para borrar y recrear la BD automáticamente.
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
