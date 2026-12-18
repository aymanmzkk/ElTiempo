package com.example.eltiempo.data

import com.example.eltiempo.data.model.CurrentWeather
import com.example.eltiempo.data.model.DailyForecast
import com.example.eltiempo.data.model.Forecast
import com.example.eltiempo.data.model.WeatherCondition
import com.example.eltiempo.data.remote.ForecastResponse
import com.example.eltiempo.data.remote.GeocodingApi
import com.example.eltiempo.data.remote.OpenMeteoApi
import java.time.LocalDate

/**
 * Única puerta de entrada a los datos del tiempo. El ViewModel solo conoce
 * este repositorio; no sabe nada de Retrofit ni del JSON de la API.
 */
class WeatherRepository(
    private val api: OpenMeteoApi,
    private val geocodingApi: GeocodingApi
) {

    suspend fun getForecast(city: String?, latitude: Double, longitude: Double): WeatherResult<Forecast> =
        safeApiCall { api.getForecast(latitude, longitude).toForecast(city) }

    /** Busca la ciudad por nombre y, si existe, pide su previsión. */
    suspend fun getForecastForCity(name: String, language: String): WeatherResult<Forecast> {
        val search = safeApiCall { geocodingApi.search(name = name, language = language) }
        val city = when (search) {
            is WeatherResult.Failure -> return search
            is WeatherResult.Success -> search.data.results.firstOrNull()
                ?: return WeatherResult.Failure(WeatherError.CITY_NOT_FOUND)
        }
        return getForecast(city.name, city.latitude, city.longitude)
    }
}

/** Convierte la respuesta de la API (DTO) al modelo propio de la app. */
fun ForecastResponse.toForecast(city: String?): Forecast = Forecast(
    city = city,
    latitude = latitude,
    longitude = longitude,
    current = CurrentWeather(
        temperature = current.temperature,
        condition = WeatherCondition.fromWmoCode(current.weatherCode)
    ),
    days = daily.time.indices.map { i ->
        DailyForecast(
            date = LocalDate.parse(daily.time[i]),
            condition = WeatherCondition.fromWmoCode(daily.weatherCode[i]),
            maxTemperature = daily.maxTemperature[i],
            minTemperature = daily.minTemperature[i],
            rainProbability = daily.rainProbability[i] ?: 0
        )
    }
)
