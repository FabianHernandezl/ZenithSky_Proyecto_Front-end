package com.zenithsky.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Paso 2 de Room: @Dao
 * - Escrituras: funciones suspend (corren en segundo plano).
 * - Lecturas: Flow<List<...>> para que la UI se actualice sola con collectAsState().
 */
@Dao
interface OperacionLogDao {

    @Insert
    suspend fun insertar(log: OperacionLog)

    @Query("SELECT * FROM operacion_log ORDER BY fecha DESC LIMIT 50")
    fun obtenerRecientes(): Flow<List<OperacionLog>>

    @Query("SELECT COUNT(*) FROM operacion_log")
    fun contar(): Flow<Int>

    @Query("DELETE FROM operacion_log")
    suspend fun borrarTodo()
}

@Dao
interface AvionDestacadoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(avion: AvionDestacado)

    @Delete
    suspend fun eliminar(avion: AvionDestacado)

    @Query("DELETE FROM avion_destacado WHERE airplaneId = :airplaneId")
    suspend fun eliminarPorId(airplaneId: Int)

    @Query("SELECT * FROM avion_destacado ORDER BY fechaGuardado DESC")
    fun obtenerTodos(): Flow<List<AvionDestacado>>

    @Query("SELECT airplaneId FROM avion_destacado")
    fun obtenerIds(): Flow<List<Int>>
}
