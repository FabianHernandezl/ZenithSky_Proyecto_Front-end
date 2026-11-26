package com.zenithsky.app.data.remote

import com.google.gson.annotations.SerializedName

// ---------- AEROPUERTO ----------
data class AirportDto(
    @SerializedName(value = "airportId", alternate = ["airport_id", "id"])
    val airportId: Int,
    val iata: String?,
    val icao: String?,
    val name: String?
)

/** Cuerpo para POST /api/airports y PUT /api/airports/{id} */
data class AirportRequest(
    val iata: String,
    val icao: String,
    val name: String
)

// ---------- AEROLÍNEA ----------
data class AirlineDto(
    @SerializedName(value = "airlineId", alternate = ["airline_id", "id"])
    val airlineId: Int,
    val iata: String?,
    @SerializedName(value = "airlinename", alternate = ["airline_name", "airlineName", "name"])
    val airlinename: String?,
    @SerializedName(value = "baseAirport", alternate = ["base_airport", "baseAirportId"])
    val baseAirport: Int?,
    // Datos del aeropuerto base si el backend los manda "planos"...
    @SerializedName(value = "baseAirportName", alternate = ["base_airport_name", "airportName"])
    val baseAirportName: String?,
    @SerializedName(value = "baseAirportIata", alternate = ["base_airport_iata", "airportIata"])
    val baseAirportIata: String?,
    // ...o como objeto anidado (por ejemplo la propiedad de navegación de EF Core)
    @SerializedName(
        value = "airport",
        alternate = ["base_airport_info", "baseAirportInfo", "baseAirportNavigation", "baseAirportData"]
    )
    val airport: AirportDto?
) {
    val nombreAeropuertoBase: String
        get() = baseAirportName ?: airport?.name ?: "Sin aeropuerto base"

    val iataAeropuertoBase: String
        get() = baseAirportIata ?: airport?.iata ?: ""
}

/** Cuerpo para POST /api/airlines y PUT /api/airlines/{id} */
data class AirlineRequest(
    val iata: String,
    val airlinename: String,
    @SerializedName("base_airport") val baseAirport: Int
)

// ---------- TIPO DE AVIÓN ----------
data class AirplaneTypeDto(
    @SerializedName(value = "typeId", alternate = ["type_id", "id"])
    val typeId: Int,
    val identifier: String?,
    val description: String?
)

// ---------- AVIÓN ----------
data class AirplaneDto(
    @SerializedName(value = "airplaneId", alternate = ["airplane_id", "id"])
    val airplaneId: Int,
    val capacity: Int,
    @SerializedName(value = "typeId", alternate = ["type_id"])
    val typeId: Int?,
    @SerializedName(value = "airlineId", alternate = ["airline_id"])
    val airlineId: Int?,
    // Campos "planos"
    @SerializedName(value = "airlineName", alternate = ["airline_name", "airlinename"])
    val airlineName: String?,
    @SerializedName(value = "typeIdentifier", alternate = ["type_identifier", "identifier"])
    val typeIdentifier: String?,
    @SerializedName(value = "typeDescription", alternate = ["type_description", "description"])
    val typeDescription: String?,
    // Objetos anidados
    @SerializedName(value = "airline")
    val airline: AirlineDto?,
    @SerializedName(value = "type", alternate = ["airplane_type", "airplaneType"])
    val type: AirplaneTypeDto?
) {
    val nombreAerolinea: String
        get() = airlineName ?: airline?.airlinename ?: "Aerolínea #${airlineId ?: "?"}"

    val identificadorTipo: String
        get() = typeIdentifier ?: type?.identifier ?: "Tipo #${typeId ?: "?"}"

    val descripcionTipo: String
        get() = typeDescription ?: type?.description ?: ""
}

/** Cuerpo para POST /api/airplanes y PUT /api/airplanes/{id} */
data class AirplaneRequest(
    val capacity: Int,
    @SerializedName("type_id") val typeId: Int,
    @SerializedName("airline_id") val airlineId: Int
)
