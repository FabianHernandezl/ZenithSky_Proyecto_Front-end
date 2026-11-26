package com.zenithsky.app.data.remote

import com.google.gson.JsonParser
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Cliente Retrofit único para toda la app.
 *
 * BASE_URL:
 *  - Emulador (AVD): 10.0.2.2 es el "localhost" de su computadora.
 *
 */
object RetrofitClient {

    const val BASE_URL = "http://10.0.2.2:5058/"

    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY // ver peticiones en Logcat (filtro: okhttp)
    }

    private val okHttp = OkHttpClient.Builder()
        .addInterceptor(logging)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val api: ZenithApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ZenithApi::class.java)
    }
}


fun mensajeDeError(response: Response<*>): String {
    val raw = try {
        response.errorBody()?.string()
    } catch (e: Exception) {
        null
    }
    if (raw.isNullOrBlank()) return "Error del servidor (HTTP ${response.code()})"

    return try {
        val json = JsonParser.parseString(raw)
        when {
            json.isJsonPrimitive -> json.asString
            json.isJsonObject -> {
                val obj = json.asJsonObject
                val llaves = listOf("message", "mensaje", "detail", "error", "title")
                val directo = llaves.firstNotNullOfOrNull { k ->
                    obj.get(k)?.takeIf { it.isJsonPrimitive }?.asString
                }
                val validaciones = obj.getAsJsonObject("errors")?.entrySet()
                    ?.flatMap { (_, v) ->
                        if (v.isJsonArray) v.asJsonArray.map { it.asString } else listOf(v.toString())
                    }
                    ?.joinToString("\n")
                validaciones?.takeIf { it.isNotBlank() } ?: directo
                ?: "Error del servidor (HTTP ${response.code()})"
            }
            else -> raw
        }
    } catch (e: Exception) {
        raw.trim().removeSurrounding("\"")
    }
}

/** Mensaje amigable para excepciones (sin conexión, JSON inválido, etc.). */
fun mensajeDeExcepcion(e: Exception): String {
    android.util.Log.e("ZenithSky", "Error en llamada a la API", e) // ver en Logcat, filtro: ZenithSky
    val detalle = "\n\nDetalle: ${e.javaClass.simpleName}: ${e.message ?: ""}"
    return when (e) {
        is java.net.ConnectException, is java.net.SocketTimeoutException, is java.net.UnknownHostException ->
            "No se pudo conectar con el servidor. Revise que la API esté corriendo y la BASE_URL.$detalle"
        is IOException -> "Error de comunicación con el servidor.$detalle"
        else -> "Ocurrió un error al procesar la respuesta.$detalle"
    }
}
