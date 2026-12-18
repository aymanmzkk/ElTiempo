package com.example.eltiempo

import com.example.eltiempo.data.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherConditionTest {

    @Test
    fun codigosWmo_seAgrupanEnSuEstadoDelCielo() {
        assertEquals(WeatherCondition.CLEAR, WeatherCondition.fromWmoCode(0))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCondition.fromWmoCode(2))
        assertEquals(WeatherCondition.CLOUDY, WeatherCondition.fromWmoCode(3))
        assertEquals(WeatherCondition.FOG, WeatherCondition.fromWmoCode(48))
        assertEquals(WeatherCondition.RAIN, WeatherCondition.fromWmoCode(53))
        assertEquals(WeatherCondition.RAIN, WeatherCondition.fromWmoCode(61))
        assertEquals(WeatherCondition.RAIN, WeatherCondition.fromWmoCode(81))
        assertEquals(WeatherCondition.SNOW, WeatherCondition.fromWmoCode(75))
        assertEquals(WeatherCondition.SNOW, WeatherCondition.fromWmoCode(86))
        assertEquals(WeatherCondition.STORM, WeatherCondition.fromWmoCode(95))
    }

    @Test
    fun codigoDesconocido_noRompeLaApp() {
        assertEquals(WeatherCondition.UNKNOWN, WeatherCondition.fromWmoCode(42))
        assertEquals(WeatherCondition.UNKNOWN, WeatherCondition.fromWmoCode(-1))
    }
}
