package com.example.eltiempo.data

import com.example.eltiempo.data.local.CachedForecastDao
import com.example.eltiempo.data.local.CachedForecastEntity
import com.example.eltiempo.data.model.CurrentWeather
import com.example.eltiempo.data.model.DailyForecast
import com.example.eltiempo.data.model.Forecast
import com.example.eltiempo.data.model.TemperatureUnit
import com.example.eltiempo.data.model.WeatherCondition
import com.example.eltiempo.data.remote.ForecastResponse
import com.example.eltiempo.data.remote.GeocodingApi
import com.example.eltiempo.data.remote.NetworkModule
import com.example.eltiempo.data.remote.OpenMeteoApi
import kotlinx.serialization.SerializationException
import java.time.LocalDate

/**
 * Única puerta de entrada a los datos del tiempo. El ViewModel solo conoce
 * este repositorio; no sabe nada de Retrofit, del JSON ni de Room.
 */
class WeatherRepository(
    private val api: OpenMeteoApi,
    private val geocodingApi: GeocodingApi,
    private val cache: CachedForecastDao,
    private val now: () -> Long = System::currentTimeMillis
) {

    /** Pide la previsión a la API y, si llega bien, la guarda como última previsión. */
    suspend fun getForecast(
        city: String?,
        latitude: Double,
        longitude: Double,
        unit: TemperatureUnit
    ): WeatherResult<Forecast> =
        safeApiCall {
            val response = api.getForecast(latitude, longitude, temperatureUnit = unit.apiValue)
            val updatedAt = now()
            cache.save(
                CachedForecastEntity(
                    city = city,
                    latitude = latitude,
                    longitude = longitude,
                    responseJson = NetworkModule.json.encodeToString(response),
                    updatedAtMillis = updatedAt,
                    unit = unit.apiValue
                )
            )
            response.toForecast(city, updatedAt, unit)
        }

    /** Busca la ciudad por nombre y, si existe, pide su previsión. */
    suspend fun getForecastForCity(name: String, language: String, unit: TemperatureUnit): WeatherResult<Forecast> {
        val search = safeApiCall { geocodingApi.search(name = name, language = language) }
        val city = when (search) {
            is WeatherResult.Failure -> return search
            is WeatherResult.Success -> search.data.results.firstOrNull()
                ?: return WeatherResult.Failure(WeatherError.CITY_NOT_FOUND)
        }
        return getForecast(city.name, city.latitude, city.longitude, unit)
    }

    /** Última previsión guardada (no usa la red). null si no hay o no se puede leer. */
    suspend fun cachedForecast(): CachedPlace? {
        val entity = cache.get() ?: return null
        return try {
            val response = NetworkModule.json.decodeFromString<ForecastResponse>(entity.responseJson)
            CachedPlace(
                city = entity.city,
                latitude = entity.latitude,
                longitude = entity.longitude,
                forecast = response.toForecast(
                    entity.city, entity.updatedAtMillis, TemperatureUnit.fromApiValue(entity.unit)
                )
            )
        } catch (e: SerializationException) {
            null // formato antiguo o dañado: como si no hubiera caché
        } catch (e: IllegalArgumentException) {
            null
        }
    }
}

/**
 * Previsión guardada junto con las coordenadas que se pidieron (las de la
 * respuesta de la API se ajustan a su rejilla y no son exactamente las mismas).
 */
data class CachedPlace(
    val city: String?,
    val latitude: Double,
    val longitude: Double,
    val forecast: Forecast
)

/** Convierte la respuesta de la API (DTO) al modelo propio de la app. */
fun ForecastResponse.toForecast(
    city: String?,
    updatedAtMillis: Long,
    unit: TemperatureUnit = TemperatureUnit.CELSIUS
): Forecast = Forecast(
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
    },
    unit = unit,
    updatedAtMillis = updatedAtMillis
)
