package com.example.eltiempo

import com.example.eltiempo.data.model.WeatherCondition
import com.example.eltiempo.data.remote.ForecastResponse
import com.example.eltiempo.data.toForecast
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ForecastMappingTest {

    // Respuesta real de Open-Meteo (recortada) con un campo extra que debemos ignorar
    private val body = """
        {"latitude":40.39599,"longitude":-3.6793447,"timezone":"Europe/Madrid",
         "current":{"time":"2026-12-18T22:15","interval":900,"temperature_2m":10.4,"weather_code":3},
         "daily":{"time":["2026-12-18","2026-12-19"],"weather_code":[61,80],
                  "temperature_2m_max":[10.7,13.0],"temperature_2m_min":[6.0,5.5],
                  "precipitation_probability_max":[95,null]}}
    """.trimIndent()

    @Test
    fun jsonDeOpenMeteo_seConvierteAlModeloDeLaApp() {
        val response = Json { ignoreUnknownKeys = true }.decodeFromString<ForecastResponse>(body)
        val forecast = response.toForecast(city = "Madrid", updatedAtMillis = 1234L)

        assertEquals("Madrid", forecast.city)
        assertEquals(10.4, forecast.current.temperature, 0.0)
        assertEquals(WeatherCondition.CLOUDY, forecast.current.condition)
        assertEquals(2, forecast.days.size)
        assertEquals(LocalDate.of(2026, 12, 18), forecast.days[0].date)
        assertEquals(WeatherCondition.RAIN, forecast.days[0].condition)
        assertEquals(95, forecast.days[0].rainProbability)
        assertEquals(0, forecast.days[1].rainProbability) // null en la API -> 0
        assertEquals(1234L, forecast.updatedAtMillis)
    }
}
