package com.example.eltiempo

import com.example.eltiempo.data.remote.NetworkModule
import org.junit.Assert.assertEquals
import org.junit.Test

class LogRedactionTest {

    @Test
    fun lasCoordenadasNoLleganAlLog() {
        val line = "--> GET https://api.open-meteo.com/v1/forecast?latitude=40.4165&longitude=-3.7026&current=temperature_2m"
        assertEquals(
            "--> GET https://api.open-meteo.com/v1/forecast?latitude=***&longitude=***&current=temperature_2m",
            NetworkModule.redactPrivateParams(line)
        )
    }

    @Test
    fun laCiudadBuscadaTampoco() {
        val line = "<-- 200 OK https://geocoding-api.open-meteo.com/v1/search?name=Getafe&count=1&language=es (85ms)"
        assertEquals(
            "<-- 200 OK https://geocoding-api.open-meteo.com/v1/search?name=***&count=1&language=es (85ms)",
            NetworkModule.redactPrivateParams(line)
        )
    }
}
