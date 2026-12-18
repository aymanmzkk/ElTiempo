package com.example.eltiempo.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

/** Buscador de ciudades de Open-Meteo: https://open-meteo.com/en/docs/geocoding-api */
interface GeocodingApi {

    @GET("v1/search")
    suspend fun search(
        @Query("name") name: String,
        @Query("count") count: Int = 1,
        @Query("language") language: String,
        @Query("format") format: String = "json"
    ): GeocodingResponse
}

/** Si no encuentra nada, la API no manda el campo "results". */
@Serializable
data class GeocodingResponse(val results: List<CityDto> = emptyList())

@Serializable
data class CityDto(
    val name: String,
    val latitude: Double,
    val longitude: Double
)
