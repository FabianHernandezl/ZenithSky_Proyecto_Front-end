package com.zenithsky.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Paso 1 de Room: @Entity
 *
 * Bitácora de operaciones CRUD hechas desde el teléfono.
 * Tabla: operacion_log
 */
@Entity(tableName = "operacion_log")
data class OperacionLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val entidad: String,      // "Aeropuerto", "Aerolínea", "Avión"
    val operacion: String,    // "CREAR", "ACTUALIZAR", "ELIMINAR"
    val descripcion: String,  // ej. "SJO - Juan Santamaría"
    val fecha: Long = System.currentTimeMillis()
)

/**
 * Aeronaves marcadas como "Destacadas Offline".
 * Guardamos una copia de los datos para poder verlas sin conexión.
 * Tabla: avion_destacado
 */
@Entity(tableName = "avion_destacado")
data class AvionDestacado(
    @PrimaryKey val airplaneId: Int,
    val capacity: Int,
    val tipo: String,
    val descripcionTipo: String,
    val aerolinea: String,
    val fechaGuardado: Long = System.currentTimeMillis()
)
