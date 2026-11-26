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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zenithsky.app.data.local.Bitacora
import com.zenithsky.app.data.remote.AirlineDto
import com.zenithsky.app.data.remote.AirplaneRequest
import com.zenithsky.app.data.remote.AirplaneTypeDto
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
 * 7. Formulario de creación / edición de avión.
 * Selectores: GET /api/airplane-types y GET /api/airlines.
 * POST /api/airplanes (crear)  ·  PUT /api/airplanes/{id} (editar)
 */
class AirplaneFormActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id = intent.getIntExtra(EXTRA_ID, -1)
        setContent {
            ZenithSkyTheme {
                AirplaneFormScreen(airplaneId = id, onTerminar = { finish() })
            }
        }
    }
}

@Composable
fun AirplaneFormScreen(airplaneId: Int, onTerminar: () -> Unit) {
    val esEdicion = airplaneId != -1
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var capacidad by remember { mutableStateOf("") }
    var tipoId by remember { mutableStateOf<Int?>(null) }
    var aerolineaId by remember { mutableStateOf<Int?>(null) }

    var tipos by remember { mutableStateOf<List<AirplaneTypeDto>>(emptyList()) }
    var aerolineas by remember { mutableStateOf<List<AirlineDto>>(emptyList()) }

    var errCapacidad by remember { mutableStateOf<String?>(null) }
    var errTipo by remember { mutableStateOf<String?>(null) }
    var errAerolinea by remember { mutableStateOf<String?>(null) }

    var cargando by remember { mutableStateOf(true) }
    var guardando by remember { mutableStateOf(false) }
    var dialogo by remember { mutableStateOf<String?>(null) }

    // Carga dinámica de los dos catálogos y del avión (si es edición)
    LaunchedEffect(airplaneId) {
        try {
            tipos = RetrofitClient.api.getAirplaneTypes()
            aerolineas = RetrofitClient.api.getAirlines()
            if (esEdicion) {
                val a = RetrofitClient.api.getAirplane(airplaneId)
                capacidad = a.capacity.toString()
                tipoId = a.typeId ?: a.type?.typeId
                aerolineaId = a.airlineId ?: a.airline?.airlineId
            }
        } catch (e: Exception) {
            dialogo = mensajeDeExcepcion(e)
        }
        cargando = false
    }

    fun validar(): Boolean {
        val n = capacidad.toIntOrNull()
        errCapacidad = when {
            capacidad.isBlank() -> "La capacidad es obligatoria"
            n == null -> "Debe ser un número entero"
            n <= 0 -> "Debe ser mayor que cero"
            else -> null
        }
        errTipo = if (tipoId == null) "Seleccione el tipo de avión" else null
        errAerolinea = if (aerolineaId == null) "Seleccione la aerolínea" else null
        return errCapacidad == null && errTipo == null && errAerolinea == null
    }

    fun guardar() {
        if (!validar()) return
        guardando = true
        scope.launch {
            val body = AirplaneRequest(capacity = capacidad.toInt(), typeId = tipoId!!, airlineId = aerolineaId!!)
            val tipoTxt = tipos.firstOrNull { it.typeId == tipoId }?.identifier ?: "Tipo $tipoId"
            val aeroTxt = aerolineas.firstOrNull { it.airlineId == aerolineaId }?.airlinename ?: "Aerolínea $aerolineaId"
            try {
                val r = if (esEdicion) RetrofitClient.api.updateAirplane(airplaneId, body)
                        else RetrofitClient.api.createAirplane(body)
                if (r.isSuccessful) {
                    Bitacora.registrar(
                        context, "Avión",
                        if (esEdicion) Bitacora.ACTUALIZAR else Bitacora.CREAR,
                        (if (esEdicion) "#$airplaneId " else "") + "$tipoTxt - $aeroTxt (${body.capacity} pax)"
                    )
                    Toast.makeText(
                        context, if (esEdicion) "Avión actualizado" else "Avión registrado", Toast.LENGTH_SHORT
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
        topBar = { ZenithTopBar(if (esEdicion) "Editar avión #$airplaneId" else "Nuevo avión", onBack = onTerminar) }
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
                value = capacidad,
                onValueChange = { v -> capacidad = v.filter { it.isDigit() }.take(4); errCapacidad = null },
                label = { Text("Capacidad de pasajeros") },
                placeholder = { Text("186") },
                isError = errCapacidad != null,
                supportingText = { errCapacidad?.let { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            SelectorDropdown(
                etiqueta = "Tipo de avión",
                opciones = tipos.map { t ->
                    t.typeId to listOfNotNull(t.identifier, t.description?.takeIf { it.isNotBlank() }).joinToString(" · ")
                },
                seleccionado = tipoId,
                onSeleccionar = { tipoId = it; errTipo = null },
                isError = errTipo != null,
                modifier = Modifier.fillMaxWidth()
            )
            errTipo?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            SelectorDropdown(
                etiqueta = "Aerolínea",
                opciones = aerolineas.map { it.airlineId to "${it.iata} - ${it.airlinename}" },
                seleccionado = aerolineaId,
                onSeleccionar = { aerolineaId = it; errAerolinea = null },
                isError = errAerolinea != null,
                modifier = Modifier.fillMaxWidth()
            )
            errAerolinea?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            Button(
                onClick = { guardar() },
                enabled = !guardando,
                modifier = Modifier.fillMaxWidth().height(52.dp).padding(top = 4.dp)
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                else Text(if (esEdicion) "Guardar cambios" else "Registrar avión")
            }
        }
    }

    dialogo?.let { MensajeDialog("Atención", it, onDismiss = { dialogo = null }) }
}
