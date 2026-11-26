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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zenithsky.app.data.local.Bitacora
import com.zenithsky.app.data.remote.AirportDto
import com.zenithsky.app.data.remote.RetrofitClient
import com.zenithsky.app.data.remote.mensajeDeError
import com.zenithsky.app.data.remote.mensajeDeExcepcion
import com.zenithsky.app.ui.Cargando
import com.zenithsky.app.ui.ConfirmarEliminarDialog
import com.zenithsky.app.ui.EXTRA_ID
import com.zenithsky.app.ui.EstadoVacio
import com.zenithsky.app.ui.MensajeDialog
import com.zenithsky.app.ui.ZenithTopBar
import com.zenithsky.app.ui.theme.ZenithSkyTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 2. Listado de aeropuertos con búsqueda y eliminación.
 * GET /api/airports  ·  DELETE /api/airports/{id} (409 si es base de una aerolínea)
 */
class AirportListActivity : ComponentActivity() {

    // Se incrementa en onResume para recargar la lista al volver del formulario
    private var refrescar by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZenithSkyTheme {
                AirportListScreen(
                    refrescar = refrescar,
                    onBack = { finish() },
                    onNuevo = { startActivity(Intent(this, AirportFormActivity::class.java)) },
                    onEditar = { id ->
                        startActivity(Intent(this, AirportFormActivity::class.java).putExtra(EXTRA_ID, id))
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
fun AirportListScreen(
    refrescar: Int,
    onBack: () -> Unit,
    onNuevo: () -> Unit,
    onEditar: (Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var aeropuertos by remember { mutableStateOf<List<AirportDto>>(emptyList()) }
    var busqueda by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(true) }
    var errorCarga by remember { mutableStateOf<String?>(null) }
    var porEliminar by remember { mutableStateOf<AirportDto?>(null) }
    var dialogo by remember { mutableStateOf<Pair<String, String>?>(null) } // (titulo, mensaje)

    suspend fun cargar() {
        cargando = true
        errorCarga = null
        try {
            aeropuertos = RetrofitClient.api.getAirports(busqueda.trim().ifBlank { null })
        } catch (e: Exception) {
            errorCarga = mensajeDeExcepcion(e)
        }
        cargando = false
    }

    // Carga inicial, al volver del formulario y al escribir en la búsqueda (con pequeña espera)
    LaunchedEffect(refrescar, busqueda) {
        if (busqueda.isNotEmpty()) delay(350)
        cargar()
    }

    // Filtro local adicional (por si el backend usa otro nombre de parámetro de búsqueda)
    val q = busqueda.trim()
    val filtrados = if (q.isBlank()) aeropuertos else aeropuertos.filter {
        (it.name ?: "").contains(q, true) || (it.iata ?: "").contains(q, true) || (it.icao ?: "").contains(q, true)
    }

    Scaffold(
        topBar = { ZenithTopBar("Aeropuertos", onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(onClick = onNuevo) {
                Icon(Icons.Filled.Add, contentDescription = "Nuevo aeropuerto")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                label = { Text("Buscar por nombre, IATA o ICAO") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            )
            when {
                cargando && aeropuertos.isEmpty() -> Cargando()
                errorCarga != null -> EstadoVacio(errorCarga!!, textoAccion = "Reintentar", onAccion = { scope.launch { cargar() } })
                filtrados.isEmpty() -> EstadoVacio("No se encontraron aeropuertos.")
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtrados, key = { it.airportId }) { aeropuerto ->
                        AirportItem(
                            aeropuerto = aeropuerto,
                            onEditar = { onEditar(aeropuerto.airportId) },
                            onEliminar = { porEliminar = aeropuerto }
                        )
                    }
                }
            }
        }
    }

    porEliminar?.let { a ->
        ConfirmarEliminarDialog(
            mensaje = "¿Eliminar el aeropuerto ${a.iata} - ${a.name}?",
            onCancelar = { porEliminar = null },
            onConfirmar = {
                porEliminar = null
                scope.launch {
                    try {
                        val r = RetrofitClient.api.deleteAirport(a.airportId)
                        when {
                            r.isSuccessful -> {
                                Bitacora.registrar(context, "Aeropuerto", Bitacora.ELIMINAR, "${a.iata} - ${a.name}")
                                Toast.makeText(context, "Aeropuerto eliminado", Toast.LENGTH_SHORT).show()
                                cargar()
                            }
                            r.code() == 409 -> dialogo = "No se puede eliminar" to
                                "El aeropuerto ${a.iata} es el aeropuerto base de al menos una aerolínea.\n\n${mensajeDeError(r)}"
                            r.code() == 404 -> {
                                dialogo = "No encontrado" to "El aeropuerto ya no existe."
                                cargar()
                            }
                            else -> dialogo = "Error" to mensajeDeError(r)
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

/** Fila de la LazyColumn: IATA, ICAO y nombre. */
@Composable
fun AirportItem(aeropuerto: AirportDto, onEditar: () -> Unit, onEliminar: () -> Unit) {
    Card(onClick = onEditar, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row {
                    Text(
                        aeropuerto.iata ?: "---",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        aeropuerto.icao ?: "----",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.align(Alignment.Bottom)
                    )
                }
                Text(aeropuerto.name ?: "", style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, contentDescription = "Editar") }
            IconButton(onClick = onEliminar) {
                Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}
