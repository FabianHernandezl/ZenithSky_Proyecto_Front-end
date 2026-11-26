package com.zenithsky.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Paso 3 de Room: @Database con patrón Singleton en companion object.
 * Archivo SQLite: zenithsky_local.db (visible en App Inspection > Database Inspector).
 */
@Database(
    entities = [OperacionLog::class, AvionDestacado::class],
    version = 1,
    exportSchema = false
)
abstract class ZenithDatabase : RoomDatabase() {

    abstract fun operacionLogDao(): OperacionLogDao
    abstract fun avionDestacadoDao(): AvionDestacadoDao

    companion object {
        @Volatile
        private var INSTANCE: ZenithDatabase? = null

        fun getDatabase(context: Context): ZenithDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ZenithDatabase::class.java,
                    "zenithsky_local.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

/** Atajo para registrar en la bitácora desde cualquier pantalla. */
object Bitacora {
    const val CREAR = "CREAR"
    const val ACTUALIZAR = "ACTUALIZAR"
    const val ELIMINAR = "ELIMINAR"

    suspend fun registrar(context: Context, entidad: String, operacion: String, descripcion: String) {
        ZenithDatabase.getDatabase(context).operacionLogDao().insertar(
            OperacionLog(entidad = entidad, operacion = operacion, descripcion = descripcion)
        )
    }
}
