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
import com.zenithsky.app.data.remote.AirportRequest
import com.zenithsky.app.data.remote.RetrofitClient
import com.zenithsky.app.data.remote.mensajeDeError
import com.zenithsky.app.data.remote.mensajeDeExcepcion
import com.zenithsky.app.ui.Cargando
import com.zenithsky.app.ui.EXTRA_ID
import com.zenithsky.app.ui.MensajeDialog
import com.zenithsky.app.ui.ZenithTopBar
import com.zenithsky.app.ui.theme.ZenithSkyTheme
import kotlinx.coroutines.launch

/**
 * 3. Formulario de creación / edición de aeropuerto.
 * POST /api/airports (crear)  ·  PUT /api/airports/{id} (editar)
 */
class AirportFormActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id = intent.getIntExtra(EXTRA_ID, -1)
        setContent {
            ZenithSkyTheme {
                AirportFormScreen(airportId = id, onTerminar = { finish() })
            }
        }
    }
}

@Composable
fun AirportFormScreen(airportId: Int, onTerminar: () -> Unit) {
    val esEdicion = airportId != -1
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var iata by remember { mutableStateOf("") }
    var icao by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }

    var errIata by remember { mutableStateOf<String?>(null) }
    var errIcao by remember { mutableStateOf<String?>(null) }
    var errNombre by remember { mutableStateOf<String?>(null) }

    var cargando by remember { mutableStateOf(esEdicion) }
    var guardando by remember { mutableStateOf(false) }
    var dialogo by remember { mutableStateOf<String?>(null) }

    // En modo edición se cargan los datos actuales
    LaunchedEffect(airportId) {
        if (esEdicion) {
            try {
                val a = RetrofitClient.api.getAirport(airportId)
                iata = a.iata.orEmpty().trim()
                icao = a.icao.orEmpty().trim()
                nombre = a.name.orEmpty()
            } catch (e: Exception) {
                dialogo = mensajeDeExcepcion(e)
            }
            cargando = false
        }
    }

    fun validar(): Boolean {
        errIata = when {
            iata.isBlank() -> "El código IATA es obligatorio"
            iata.length != 3 -> "Debe tener exactamente 3 letras"
            else -> null
        }
        errIcao = when {
            icao.isBlank() -> "El código ICAO es obligatorio"
            icao.length != 4 -> "Debe tener exactamente 4 letras"
            else -> null
        }
        errNombre = when {
            nombre.isBlank() -> "El nombre es obligatorio"
            nombre.length > 100 -> "Máximo 100 caracteres"
            else -> null
        }
        return errIata == null && errIcao == null && errNombre == null
    }

    fun guardar() {
        if (!validar()) return
        guardando = true
        scope.launch {
            val body = AirportRequest(iata = iata, icao = icao, name = nombre.trim())
            try {
                val r = if (esEdicion) RetrofitClient.api.updateAirport(airportId, body)
                        else RetrofitClient.api.createAirport(body)
                if (r.isSuccessful) {
                    Bitacora.registrar(
                        context, "Aeropuerto",
                        if (esEdicion) Bitacora.ACTUALIZAR else Bitacora.CREAR,
                        "$iata - ${nombre.trim()}"
                    )
                    Toast.makeText(
                        context, if (esEdicion) "Aeropuerto actualizado" else "Aeropuerto creado", Toast.LENGTH_SHORT
                    ).show()
                    onTerminar()
                } else {
                    // 400 (validación) o 409 (IATA/ICAO duplicado)
                    dialogo = mensajeDeError(r)
                }
            } catch (e: Exception) {
                dialogo = mensajeDeExcepcion(e)
            }
            guardando = false
        }
    }

    Scaffold(
        topBar = { ZenithTopBar(if (esEdicion) "Editar aeropuerto" else "Nuevo aeropuerto", onBack = onTerminar) }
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
                onValueChange = { v -> iata = v.uppercase().filter { it.isLetter() }.take(3); errIata = null },
                label = { Text("Código IATA (3 letras)") },
                placeholder = { Text("SJO") },
                isError = errIata != null,
                supportingText = { Text(errIata ?: "${iata.length}/3") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = icao,
                onValueChange = { v -> icao = v.uppercase().filter { it.isLetter() }.take(4); errIcao = null },
                label = { Text("Código ICAO (4 letras)") },
                placeholder = { Text("MROC") },
                isError = errIcao != null,
                supportingText = { Text(errIcao ?: "${icao.length}/4") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it.take(100); errNombre = null },
                label = { Text("Nombre oficial") },
                placeholder = { Text("Aeropuerto Internacional Juan Santamaría") },
                isError = errNombre != null,
                supportingText = { errNombre?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { guardar() },
                enabled = !guardando,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (guardando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                else Text(if (esEdicion) "Guardar cambios" else "Crear aeropuerto")
            }
        }
    }

    dialogo?.let { MensajeDialog("No se pudo guardar", it, onDismiss = { dialogo = null }) }
}
