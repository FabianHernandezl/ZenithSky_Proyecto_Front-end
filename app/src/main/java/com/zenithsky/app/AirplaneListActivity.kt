package com.zenithsky.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zenithsky.app.data.local.AvionDestacado
import com.zenithsky.app.data.local.Bitacora
import com.zenithsky.app.data.local.ZenithDatabase
import com.zenithsky.app.data.remote.AirlineDto
import com.zenithsky.app.data.remote.AirplaneDto
import com.zenithsky.app.data.remote.AirplaneTypeDto
import com.zenithsky.app.data.remote.RetrofitClient
import com.zenithsky.app.data.remote.mensajeDeError
import com.zenithsky.app.data.remote.mensajeDeExcepcion
import com.zenithsky.app.ui.Cargando
import com.zenithsky.app.ui.ConfirmarEliminarDialog
import com.zenithsky.app.ui.EXTRA_ID
import com.zenithsky.app.ui.EstadoVacio
import com.zenithsky.app.ui.MensajeDialog
import com.zenithsky.app.ui.SelectorDropdown
import com.zenithsky.app.ui.ZenithTopBar
import com.zenithsky.app.ui.theme.ZenithSkyTheme
import kotlinx.coroutines.launch

/**
 * 6. Listado de aviones con filtros (tipo / aerolínea), eliminación y "Destacadas Offline" (Room).
 * GET /api/airplanes?typeId=&airlineId=  ·  DELETE /api/airplanes/{id}
 */
class AirplaneListActivity : ComponentActivity() {

    private var refrescar by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZenithSkyTheme {
                AirplaneListScreen(
                    refrescar = refrescar,
                    onBack = { finish() },
                    onNuevo = { startActivity(Intent(this, AirplaneFormActivity::class.java)) },
                    onEditar = { id ->
                        startActivity(Intent(this, AirplaneFormActivity::class.java).putExtra(EXTRA_ID, id))
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refrescar++
    }
}

@Composable
fun AirplaneListScreen(
    refrescar: Int,
    onBack: () -> Unit,
    onNuevo: () -> Unit,
    onEditar: (Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val destacadoDao = remember { ZenithDatabase.getDatabase(context).avionDestacadoDao() }

    var aviones by remember { mutableStateOf<List<AirplaneDto>>(emptyList()) }
    var tipos by remember { mutableStateOf<List<AirplaneTypeDto>>(emptyList()) }
    var aerolineas by remember { mutableStateOf<List<AirlineDto>>(emptyList()) }

    var filtroTipo by remember { mutableStateOf<Int?>(null) }
    var filtroAerolinea by remember { mutableStateOf<Int?>(null) }

    var cargando by remember { mutableStateOf(true) }
    var errorCarga by remember { mutableStateOf<String?>(null) }
    var porEliminar by remember { mutableStateOf<AirplaneDto?>(null) }
    var dialogo by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Ids destacados guardados en Room (reactivo)
    val idsDestacados by destacadoDao.obtenerIds().collectAsState(initial = emptyList())

    suspend fun cargar() {
        cargando = true
        errorCarga = null
        try {
            aviones = RetrofitClient.api.getAirplanes(typeId = filtroTipo, airlineId = filtroAerolinea)
        } catch (e: Exception) {
            errorCarga = mensajeDeExcepcion(e)
        }
        cargando = false
    }

    // Catálogos para los filtros (una sola vez)
    LaunchedEffect(Unit) {
        try {
            tipos = RetrofitClient.api.getAirplaneTypes()
            aerolineas = RetrofitClient.api.getAirlines()
        } catch (e: Exception) { /* el error se muestra al cargar la lista */ }
    }

    // Recarga al volver del formulario o al cambiar un filtro
    LaunchedEffect(refrescar, filtroTipo, filtroAerolinea) { cargar() }

    Scaffold(
        topBar = { ZenithTopBar("Aviones", onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(onClick = onNuevo) {
                Icon(Icons.Filled.Add, contentDescription = "Nuevo avión")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // ----- Filtros con DropdownMenu -----
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectorDropdown(
                    etiqueta = "Tipo de avión",
                    opciones = listOf<Pair<Int?, String>>(null to "Todos") +
                        tipos.map { it.typeId to (it.identifier ?: "Tipo ${it.typeId}") },
                    seleccionado = filtroTipo,
                    onSeleccionar = { filtroTipo = it },
                    textoVacio = "Todos",
                    modifier = Modifier.weight(1f)
                )
                SelectorDropdown(
                    etiqueta = "Aerolínea",
                    opciones = listOf<Pair<Int?, String>>(null to "Todas") +
                        aerolineas.map { it.airlineId to (it.airlinename ?: "Aerolínea ${it.airlineId}") },
                    seleccionado = filtroAerolinea,
                    onSeleccionar = { filtroAerolinea = it },
                    textoVacio = "Todas",
                    modifier = Modifier.weight(1f)
                )
            }
            if (filtroTipo != null || filtroAerolinea != null) {
                TextButton(
                    onClick = { filtroTipo = null; filtroAerolinea = null },
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) { Text("Quitar filtros") }
            }

            when {
                cargando && aviones.isEmpty() -> Cargando()
                errorCarga != null -> EstadoVacio(errorCarga!!, textoAccion = "Reintentar", onAccion = { scope.launch { cargar() } })
                aviones.isEmpty() -> EstadoVacio("No hay aviones con los filtros seleccionados.")
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(aviones, key = { it.airplaneId }) { avion ->
                        val destacado = avion.airplaneId in idsDestacados
                        AirplaneItem(
                            avion = avion,
                            destacado = destacado,
                            onDestacar = {
                                scope.launch {
                                    if (destacado) {
                                        destacadoDao.eliminarPorId(avion.airplaneId)
                                        Toast.makeText(context, "Quitado de destacados", Toast.LENGTH_SHORT).show()
                                    } else {
                                        destacadoDao.insertar(
                                            AvionDestacado(
                                                airplaneId = avion.airplaneId,
                                                capacity = avion.capacity,
                                                tipo = avion.identificadorTipo,
                                                descripcionTipo = avion.descripcionTipo,
                                                aerolinea = avion.nombreAerolinea
                                            )
                                        )
                                        Toast.makeText(context, "Guardado como destacado offline", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onEditar = { onEditar(avion.airplaneId) },
                            onEliminar = { porEliminar = avion }
                        )
                    }
                }
            }
        }
    }

    porEliminar?.let { a ->
        ConfirmarEliminarDialog(
            mensaje = "¿Eliminar el avión #${a.airplaneId} (${a.identificadorTipo}) de ${a.nombreAerolinea}?",
            onCancelar = { porEliminar = null },
            onConfirmar = {
                porEliminar = null
                scope.launch {
                    try {
                        val r = RetrofitClient.api.deleteAirplane(a.airplaneId)
                        if (r.isSuccessful) {
                            destacadoDao.eliminarPorId(a.airplaneId) // ya no existe en el servidor
                            Bitacora.registrar(
                                context, "Avión", Bitacora.ELIMINAR,
                                "#${a.airplaneId} ${a.identificadorTipo} - ${a.nombreAerolinea}"
                            )
                            Toast.makeText(context, "Avión eliminado", Toast.LENGTH_SHORT).show()
                            cargar()
                        } else {
                            dialogo = "No se pudo eliminar" to mensajeDeError(r)
                        }
                    } catch (e: Exception) {
                        dialogo = "Error de conexión" to mensajeDeExcepcion(e)
                    }
                }
            }
        )
    }

    dialogo?.let { (titulo, mensaje) ->
        MensajeDialog(titulo, mensaje, onDismiss = { dialogo = null })
    }
}

/** Fila: ID, capacidad, tipo (identifier + description) y aerolínea operadora. */
@Composable
fun AirplaneItem(
    avion: AirplaneDto,
    destacado: Boolean,
    onDestacar: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    Card(onClick = onEditar, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "#${avion.airplaneId}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        avion.identificadorTipo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (avion.descripcionTipo.isNotBlank()) {
                    Text(avion.descripcionTipo, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    "${avion.nombreAerolinea} · ${avion.capacity} pasajeros",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            IconButton(onClick = onDestacar) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = if (destacado) "Quitar de destacados" else "Marcar como destacado",
                    tint = if (destacado) MaterialTheme.colorScheme.tertiary
                           else MaterialTheme.colorScheme.outlineVariant
                )
            }
            IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, contentDescription = "Editar") }
            IconButton(onClick = onEliminar) {
                Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}
