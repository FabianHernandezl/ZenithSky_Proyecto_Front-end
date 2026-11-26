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
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.zenithsky.app.data.remote.AirlineDto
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
import kotlinx.coroutines.launch

/**
 * 4. Listado de aerolíneas con eliminación.
 * GET /api/airlines  ·  DELETE /api/airlines/{id} (409 si tiene aviones asociados)
 */
class AirlineListActivity : ComponentActivity() {

    private var refrescar by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZenithSkyTheme {
                AirlineListScreen(
                    refrescar = refrescar,
                    onBack = { finish() },
                    onNueva = { startActivity(Intent(this, AirlineFormActivity::class.java)) },
                    onEditar = { id ->
                        startActivity(Intent(this, AirlineFormActivity::class.java).putExtra(EXTRA_ID, id))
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
fun AirlineListScreen(
    refrescar: Int,
    onBack: () -> Unit,
    onNueva: () -> Unit,
    onEditar: (Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var aerolineas by remember { mutableStateOf<List<AirlineDto>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var errorCarga by remember { mutableStateOf<String?>(null) }
    var porEliminar by remember { mutableStateOf<AirlineDto?>(null) }
    var dialogo by remember { mutableStateOf<Pair<String, String>?>(null) }

    suspend fun cargar() {
        cargando = true
        errorCarga = null
        try {
            aerolineas = RetrofitClient.api.getAirlines()
        } catch (e: Exception) {
            errorCarga = mensajeDeExcepcion(e)
        }
        cargando = false
    }

    LaunchedEffect(refrescar) { cargar() }

    Scaffold(
        topBar = {
            ZenithTopBar("Aerolíneas", onBack = onBack) {
                IconButton(onClick = { scope.launch { cargar() } }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Recargar")
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNueva) {
                Icon(Icons.Filled.Add, contentDescription = "Nueva aerolínea")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            when {
                cargando && aerolineas.isEmpty() -> Cargando()
                errorCarga != null -> EstadoVacio(errorCarga!!, textoAccion = "Reintentar", onAccion = { scope.launch { cargar() } })
                aerolineas.isEmpty() -> EstadoVacio("No hay aerolíneas registradas.")
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(aerolineas, key = { it.airlineId }) { aerolinea ->
                        AirlineItem(
                            aerolinea = aerolinea,
                            onEditar = { onEditar(aerolinea.airlineId) },
                            onEliminar = { porEliminar = aerolinea }
                        )
                    }
                }
            }
        }
    }

    porEliminar?.let { a ->
        ConfirmarEliminarDialog(
            mensaje = "¿Eliminar la aerolínea ${a.iata} - ${a.airlinename}?",
            onCancelar = { porEliminar = null },
            onConfirmar = {
                porEliminar = null
                scope.launch {
                    try {
                        val r = RetrofitClient.api.deleteAirline(a.airlineId)
                        when {
                            r.isSuccessful -> {
                                Bitacora.registrar(context, "Aerolínea", Bitacora.ELIMINAR, "${a.iata} - ${a.airlinename}")
                                Toast.makeText(context, "Aerolínea eliminada", Toast.LENGTH_SHORT).show()
                                cargar()
                            }
                            r.code() == 409 -> dialogo = "No se puede eliminar" to
                                "La aerolínea ${a.airlinename} posee aeronaves asignadas. Elimine o reasigne sus aviones primero.\n\n${mensajeDeError(r)}"
                            r.code() == 404 -> {
                                dialogo = "No encontrada" to "La aerolínea ya no existe."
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

/** Fila: IATA de la aerolínea, nombre y aeropuerto base (nombre / IATA). */
@Composable
fun AirlineItem(aerolinea: AirlineDto, onEditar: () -> Unit, onEliminar: () -> Unit) {
    Card(onClick = onEditar, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                aerolinea.iata ?: "--",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(aerolinea.airlinename ?: "", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Place, contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    val iataBase = aerolinea.iataAeropuertoBase
                    Text(
                        (if (iataBase.isNotBlank()) "$iataBase · " else "") + aerolinea.nombreAeropuertoBase,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, contentDescription = "Editar") }
            IconButton(onClick = onEliminar) {
                Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}
