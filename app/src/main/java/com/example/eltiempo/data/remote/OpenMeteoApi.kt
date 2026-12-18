package com.example.eltiempo.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Endpoint de previsión de Open-Meteo (gratis y sin clave).
 * Documentación de los parámetros: https://open-meteo.com/en/docs
 */
interface OpenMeteoApi {

    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,weather_code",
        @Query("daily") daily: String =
            "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max",
        @Query("temperature_unit") temperatureUnit: String = "celsius",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7
    ): ForecastResponse
}
