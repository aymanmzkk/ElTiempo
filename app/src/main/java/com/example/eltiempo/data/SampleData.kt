package com.example.eltiempo.data

import com.example.eltiempo.data.model.CurrentWeather
import com.example.eltiempo.data.model.DailyForecast
import com.example.eltiempo.data.model.Forecast
import com.example.eltiempo.data.model.TemperatureUnit
import com.example.eltiempo.data.model.WeatherCondition
import java.time.LocalDate

/** Datos falsos para las @Preview (y para el esqueleto, antes de tener la API). */
object SampleData {

    fun forecast(city: String, today: LocalDate = LocalDate.now()) = Forecast(
        city = city,
        latitude = 40.4165,
        longitude = -3.7026,
        current = CurrentWeather(temperature = 18.0, condition = WeatherCondition.PARTLY_CLOUDY),
        days = listOf(
            DailyForecast(today, WeatherCondition.PARTLY_CLOUDY, 21.0, 11.0, 10),
            DailyForecast(today.plusDays(1), WeatherCondition.RAIN, 17.0, 10.0, 80),
            DailyForecast(today.plusDays(2), WeatherCondition.RAIN, 15.0, 9.0, 60),
            DailyForecast(today.plusDays(3), WeatherCondition.CLEAR, 19.0, 8.0, 5)
        ),
        unit = TemperatureUnit.CELSIUS,
        updatedAtMillis = System.currentTimeMillis()
    )
}
