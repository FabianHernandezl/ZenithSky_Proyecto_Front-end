package com.zenithsky.app

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zenithsky.app.data.local.AvionDestacado
import com.zenithsky.app.data.local.OperacionLog
import com.zenithsky.app.data.local.ZenithDatabase
import com.zenithsky.app.ui.ConfirmarEliminarDialog
import com.zenithsky.app.ui.ZenithTopBar
import com.zenithsky.app.ui.theme.ZenithSkyTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 1. Panel principal operativo (sin login).
 * Navega con Intent a las 3 listas y muestra datos locales de Room con collectAsState().
 */
class MainActivity : ComponentActivity() {

    // Android 17: permiso en tiempo de ejecución para llegar a la API en la red local
    private val permisoRedLocal = "android.permission.ACCESS_LOCAL_NETWORK"

    private val pedirPermisoRedLocal =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
            if (!concedido) {
                Toast.makeText(
                    this,
                    "Sin el permiso de red local la app no puede conectarse a la API",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= 37 &&
            checkSelfPermission(permisoRedLocal) != PackageManager.PERMISSION_GRANTED
        ) {
            pedirPermisoRedLocal.launch(permisoRedLocal)
        }

        setContent {
            ZenithSkyTheme {
                PanelPrincipal(
                    onAeropuertos = { startActivity(Intent(this, AirportListActivity::class.java)) },
                    onAerolineas = { startActivity(Intent(this, AirlineListActivity::class.java)) },
                    onAviones = { startActivity(Intent(this, AirplaneListActivity::class.java)) }
                )
            }
        }
    }
}

@Composable
fun PanelPrincipal(onAeropuertos: () -> Unit, onAerolineas: () -> Unit, onAviones: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { ZenithDatabase.getDatabase(context) }

    // Flujos reactivos de Room -> estado de Compose
    val historial by db.operacionLogDao().obtenerRecientes().collectAsState(initial = emptyList())
    val destacados by db.avionDestacadoDao().obtenerTodos().collectAsState(initial = emptyList())

    var confirmarLimpiar by remember { mutableStateOf(false) }

    Scaffold(topBar = { ZenithTopBar("ZenithSky · Operaciones") }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Catálogo corporativo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            item { TarjetaNavegacion("Aeropuertos", "Consultar, crear y editar aeropuertos", Icons.Filled.Home, onAeropuertos) }
            item { TarjetaNavegacion("Aerolíneas", "Aerolíneas y su aeropuerto base", Icons.AutoMirrored.Filled.List, onAerolineas) }
            item { TarjetaNavegacion("Aviones", "Flota, filtros y destacados offline", Icons.AutoMirrored.Filled.Send, onAviones) }

            // ----- Aeronaves destacadas (Room) -----
            item {
                Spacer(Modifier.size(4.dp))
                Text(
                    "Aeronaves destacadas offline (${destacados.size})",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                )
            }
            if (destacados.isEmpty()) {
                item { TextoSecundario("Marque aviones con la estrella en la lista de Aviones.") }
            } else {
                items(destacados, key = { "d${it.airplaneId}" }) { DestacadoItem(it) }
            }

            // ----- Historial de operaciones (Room) -----
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Historial reciente de operaciones",
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (historial.isNotEmpty()) {
                        IconButton(onClick = { confirmarLimpiar = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Limpiar historial")
                        }
                    }
                }
            }
            if (historial.isEmpty()) {
                item { TextoSecundario("Aún no hay operaciones registradas desde este teléfono.") }
            } else {
                items(historial, key = { "h${it.id}" }) { HistorialItem(it) }
            }
        }
    }

    if (confirmarLimpiar) {
        ConfirmarEliminarDialog(
            mensaje = "¿Desea borrar todo el historial local de operaciones?",
            onConfirmar = {
                confirmarLimpiar = false
                scope.launch { db.operacionLogDao().borrarTodo() }
            },
            onCancelar = { confirmarLimpiar = false }
        )
    }
}

@Composable
fun TarjetaNavegacion(titulo: String, subtitulo: String, icono: ImageVector, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(16.dp))
            Column {
                Text(titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(subtitulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun DestacadoItem(avion: AvionDestacado) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Avión #${avion.airplaneId} · ${avion.tipo}", fontWeight = FontWeight.SemiBold)
                Text("${avion.aerolinea} · ${avion.capacity} pasajeros", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun HistorialItem(log: OperacionLog) {
    val color = when (log.operacion) {
        "CREAR" -> MaterialTheme.colorScheme.secondary
        "ELIMINAR" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.tertiary
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row {
                Text(log.operacion, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(8.dp))
                Text(log.entidad, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.weight(1f))
                Text(formatearFecha(log.fecha), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(log.descripcion, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun TextoSecundario(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

fun formatearFecha(millis: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(millis))
