package com.example.eltiempo.data.model

import java.time.LocalDate

/**
 * Previsión completa de un sitio: el tiempo de ahora y el de los próximos días.
 * [city] es null cuando no se sabe el nombre del sitio (la pantalla pone «Tu ubicación»).
 */
data class Forecast(
    val city: String?,
    val latitude: Double,
    val longitude: Double,
    val current: CurrentWeather,
    val days: List<DailyForecast>,
    /** Unidad en la que vienen todas las temperaturas. */
    val unit: TemperatureUnit,
    /** Cuándo se descargó (milisegundos desde 1970). */
    val updatedAtMillis: Long
)

/** El tiempo en este momento. */
data class CurrentWeather(
    val temperature: Double,
    val condition: WeatherCondition
)

/** Resumen de un día. [rainProbability] va de 0 a 100. */
data class DailyForecast(
    val date: LocalDate,
    val condition: WeatherCondition,
    val maxTemperature: Double,
    val minTemperature: Double,
    val rainProbability: Int
)
