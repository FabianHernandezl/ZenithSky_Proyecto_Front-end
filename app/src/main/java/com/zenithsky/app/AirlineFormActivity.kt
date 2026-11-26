package com.zenithsky.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.zenithsky.app.data.local.Bitacora
import com.zenithsky.app.data.remote.AirlineRequest
import com.zenithsky.app.data.remote.AirportDto
import com.zenithsky.app.data.remote.RetrofitClient
import com.zenithsky.app.data.remote.mensajeDeError
import com.zenithsky.app.data.remote.mensajeDeExcepcion
import com.zenithsky.app.ui.Cargando
import com.zenithsky.app.ui.EXTRA_ID
import com.zenithsky.app.ui.MensajeDialog
import com.zenithsky.app.ui.SelectorDropdown
import com.zenithsky.app.ui.ZenithTopBar
import com.zenithsky.app.ui.theme.ZenithSkyTheme
import kotlinx.coroutines.launch

/**
 * 5. Formulario de creación / edición de aerolínea.
 * GET /api/airports alimenta el selector de aeropuerto base.
 * POST /api/airlines (crear)  ·  PUT /api/airlines/{id} (editar)
 */
class AirlineFormActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id = intent.getIntExtra(EXTRA_ID, -1)
        setContent {
            ZenithSkyTheme {
                AirlineFormScreen(airlineId = id, onTerminar = { finish() })
            }
        }
    }
}

@Composable
fun AirlineFormScreen(airlineId: Int, onTerminar: () -> Unit) {
    val esEdicion = airlineId != -1
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var iata by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }
    var aeropuertoBase by remember { mutableStateOf<Int?>(null) }
    var aeropuertos by remember { mutableStateOf<List<AirportDto>>(emptyList()) }

    var errIata by remember { mutableStateOf<String?>(null) }
    var errNombre by remember { mutableStateOf<String?>(null) }
    var errBase by remember { mutableStateOf<String?>(null) }

    var cargando by remember { mutableStateOf(true) }
    var guardando by remember { mutableStateOf(false) }
    var dialogo by remember { mutableStateOf<String?>(null) }

    // Carga el catálogo de aeropuertos y, si es edición, la aerolínea
    LaunchedEffect(airlineId) {
        try {
            aeropuertos = RetrofitClient.api.getAirports()
            if (esEdicion) {
                val a = RetrofitClient.api.getAirline(airlineId)
                iata = a.iata.orEmpty().trim()
                nombre = a.airlinename.orEmpty()
                aeropuertoBase = a.baseAirport ?: a.airport?.airportId
            }
        } catch (e: Exception) {
            dialogo = mensajeDeExcepcion(e)
        }
        cargando = false
    }

    fun validar(): Boolean {
        errIata = when {
            iata.isBlank() -> "El código IATA es obligatorio"
            iata.length != 2 -> "Debe tener exactamente 2 caracteres"
            else -> null
        }
        errNombre = when {
            nombre.isBlank() -> "El nombre es obligatorio"
            nombre.length > 100 -> "Máximo 100 caracteres"
            else -> null
        }
        errBase = if (aeropuertoBase == null) "Seleccione el aeropuerto base" else null
        return errIata == null && errNombre == null && errBase == null
    }

    fun guardar() {
        if (!validar()) return
        guardando = true
        scope.launch {
            val body = AirlineRequest(iata = iata, airlinename = nombre.trim(), baseAirport = aeropuertoBase!!)
            try {
                val r = if (esEdicion) RetrofitClient.api.updateAirline(airlineId, body)
                        else RetrofitClient.api.createAirline(body)
                if (r.isSuccessful) {
                    Bitacora.registrar(
                        context, "Aerolínea",
                        if (esEdicion) Bitacora.ACTUALIZAR else Bitacora.CREAR,
                        "$iata - ${nombre.trim()}"
                    )
                    Toast.makeText(
                        context, if (esEdicion) "Aerolínea actualizada" else "Aerolínea creada", Toast.LENGTH_SHORT
                    ).show()
                    onTerminar()
                } else {
                    dialogo = mensajeDeError(r)
                }
            } catch (e: Exception) {
                dialogo = mensajeDeExcepcion(e)
            }
            guardando = false
        }
    }

    Scaffold(
        topBar = { ZenithTopBar(if (esEdicion) "Editar aerolínea" else "Nueva aerolínea", onBack = onTerminar) }
    ) { padding ->
        if (cargando) {
            Cargando(Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = iata,
                onValueChange = { v -> iata = v.uppercase().filter { it.isLetterOrDigit() }.take(2); errIata = null },
                label = { Text("Código IATA (2 caracteres)") },
                placeholder = { Text("ZS") },
                isError = errIata != null,
                supportingText = { Text(errIata ?: "${iata.length}/2") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it.take(100); errNombre = null },
                label = { Text("Nombre de la aerolínea") },
                placeholder = { Text("ZenithSky Airlines") },
                isError = errNombre != null,
                supportingText = { errNombre?.let { Text(it) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            // Selector de llave foránea base_airport
            SelectorDropdown(
                etiqueta = "Aeropuerto base",
                opciones = aeropuertos.map { it.airportId to "${it.iata} - ${it.name}" },
                seleccionado = aeropuertoBase,
                onSeleccionar = { aeropuertoBase = it; errBase = null },
                isError = errBase != null,
                modifier = Modifier.fillMaxWidth()
            )
            errBase?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = { guardar() },
                enabled = !guardando,
                modifier = Modifier.fillMaxWidth().height(52.dp).padding(top = 4.dp)
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                else Text(if (esEdicion) "Guardar cambios" else "Crear aerolínea")
            }
        }
    }

    dialogo?.let { MensajeDialog("Atención", it, onDismiss = { dialogo = null }) }
}
