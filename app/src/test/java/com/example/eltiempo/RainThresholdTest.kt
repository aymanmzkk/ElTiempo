package com.example.eltiempo

import com.example.eltiempo.data.SampleData
import com.example.eltiempo.work.RainCheckWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RainThresholdTest {

    private fun forecastWithTomorrowRain(probability: Int) = SampleData.forecast("Madrid").let { f ->
        f.copy(days = f.days.mapIndexed { i, d -> if (i == 1) d.copy(rainProbability = probability) else d })
    }

    @Test
    fun mananaConMuchaLluvia_avisa() {
        assertEquals(80, RainCheckWorker.rainyTomorrow(forecastWithTomorrowRain(80))?.rainProbability)
        assertEquals(60, RainCheckWorker.rainyTomorrow(forecastWithTomorrowRain(60))?.rainProbability)
    }

    @Test
    fun mananaConPocaLluvia_noAvisa() {
        assertNull(RainCheckWorker.rainyTomorrow(forecastWithTomorrowRain(59)))
    }

    @Test
    fun soloSeMiraMananaNoHoy() {
        val f = SampleData.forecast("Madrid")
        val onlyTodayRainy = f.copy(days = listOf(f.days[0].copy(rainProbability = 100)))
        assertNull(RainCheckWorker.rainyTomorrow(onlyTodayRainy))
    }
}
