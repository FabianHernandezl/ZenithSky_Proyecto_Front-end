package com.zenithsky.app.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints del backend. Todas son funciones suspend (se llaman dentro de una corrutina).
 *
 * Las que modifican datos devuelven Response<...> para poder leer el código HTTP
 * (por ejemplo 409 Conflict al eliminar) y el mensaje de error del servidor.
 */
interface ZenithApi {

    // ---------- AEROPUERTOS ----------
    @GET("api/airports")
    suspend fun getAirports(@Query("search") search: String? = null): List<AirportDto>

    @GET("api/airports/{id}")
    suspend fun getAirport(@Path("id") id: Int): AirportDto

    @POST("api/airports")
    suspend fun createAirport(@Body body: AirportRequest): Response<Unit>

    @PUT("api/airports/{id}")
    suspend fun updateAirport(@Path("id") id: Int, @Body body: AirportRequest): Response<Unit>

    @DELETE("api/airports/{id}")
    suspend fun deleteAirport(@Path("id") id: Int): Response<Unit>

    // ---------- AEROLÍNEAS ----------
    @GET("api/airlines")
    suspend fun getAirlines(): List<AirlineDto>

    @GET("api/airlines/{id}")
    suspend fun getAirline(@Path("id") id: Int): AirlineDto

    @POST("api/airlines")
    suspend fun createAirline(@Body body: AirlineRequest): Response<Unit>

    @PUT("api/airlines/{id}")
    suspend fun updateAirline(@Path("id") id: Int, @Body body: AirlineRequest): Response<Unit>

    @DELETE("api/airlines/{id}")
    suspend fun deleteAirline(@Path("id") id: Int): Response<Unit>

    // ---------- AVIONES ----------
    @GET("api/airplanes")
    suspend fun getAirplanes(
        @Query("typeId") typeId: Int? = null,
        @Query("airlineId") airlineId: Int? = null
    ): List<AirplaneDto>

    @GET("api/airplanes/{id}")
    suspend fun getAirplane(@Path("id") id: Int): AirplaneDto

    @POST("api/airplanes")
    suspend fun createAirplane(@Body body: AirplaneRequest): Response<Unit>

    @PUT("api/airplanes/{id}")
    suspend fun updateAirplane(@Path("id") id: Int, @Body body: AirplaneRequest): Response<Unit>

    @DELETE("api/airplanes/{id}")
    suspend fun deleteAirplane(@Path("id") id: Int): Response<Unit>

    // ---------- CATÁLOGO TIPOS DE AVIÓN ----------
    @GET("api/airplane-types")
    suspend fun getAirplaneTypes(): List<AirplaneTypeDto>
}
