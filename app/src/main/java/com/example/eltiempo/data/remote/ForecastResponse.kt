package com.example.eltiempo.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Respuesta JSON de https://api.open-meteo.com/v1/forecast con los campos
 * que pedimos. Los nombres siguen la API; @SerialName los traduce a Kotlin.
 */
@Serializable
data class ForecastResponse(
    val latitude: Double,
    val longitude: Double,
    val current: CurrentDto,
    val daily: DailyDto
)

@Serializable
data class CurrentDto(
    @SerialName("temperature_2m") val temperature: Double,
    @SerialName("weather_code") val weatherCode: Int
)

/** Open-Meteo devuelve cada variable diaria como una lista: el índice i es el día i. */
@Serializable
data class DailyDto(
    val time: List<String>,
    @SerialName("weather_code") val weatherCode: List<Int>,
    @SerialName("temperature_2m_max") val maxTemperature: List<Double>,
    @SerialName("temperature_2m_min") val minTemperature: List<Double>,
    @SerialName("precipitation_probability_max") val rainProbability: List<Int?>
)
