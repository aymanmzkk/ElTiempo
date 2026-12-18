package com.example.eltiempo

import com.example.eltiempo.data.WeatherError
import com.example.eltiempo.data.WeatherRepository
import com.example.eltiempo.data.WeatherResult
import com.example.eltiempo.data.model.TemperatureUnit
import com.example.eltiempo.data.remote.NetworkModule
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Comprueba que cada fallo de red acaba en su WeatherError (servidor falso con MockWebServer). */
class NetworkErrorsTest {

    private val server = MockWebServer()
    private val dao = FakeCachedForecastDao()

    @After
    fun tearDown() = server.shutdown()

    private fun repository(baseUrl: String = server.url("/").toString()): WeatherRepository {
        val client = NetworkModule.okHttpClient(connectTimeoutSeconds = 1, readTimeoutSeconds = 1)
        return WeatherRepository(
            NetworkModule.openMeteoApi(client, baseUrl),
            NetworkModule.geocodingApi(client, baseUrl),
            dao,
            now = { 1_000L }
        )
    }

    private fun result(repo: WeatherRepository = repository()) =
        runBlocking { repo.getForecast("Madrid", 40.4, -3.7, TemperatureUnit.CELSIUS) }

    private fun assertFailure(expected: WeatherError, actual: WeatherResult<*>) =
        assertEquals(WeatherResult.Failure(expected), actual)

    @Test
    fun respuestaCorrecta_esExito() {
        server.enqueue(MockResponse().setBody(VALID_JSON))
        assertTrue(result() is WeatherResult.Success)
    }

    @Test
    fun respuestaCorrecta_seGuardaEnCacheYSePuedeLeerSinRed() {
        server.enqueue(MockResponse().setBody(VALID_JSON))
        val online = result() as WeatherResult.Success
        server.shutdown() // a partir de aquí no hay servidor

        val cached = runBlocking { repository().cachedForecast() }!!
        assertEquals(online.data, cached.forecast)
        assertEquals(40.4, cached.latitude, 0.0)
        assertEquals(1_000L, cached.forecast.updatedAtMillis)
    }

    @Test
    fun fahrenheit_sePideALaApiYSeGuardaConLaPrevision() {
        server.enqueue(MockResponse().setBody(VALID_JSON))
        runBlocking { repository().getForecast("Madrid", 40.4, -3.7, TemperatureUnit.FAHRENHEIT) }

        assertTrue(server.takeRequest().path!!.contains("temperature_unit=fahrenheit"))
        val cached = runBlocking { repository().cachedForecast() }!!
        assertEquals(TemperatureUnit.FAHRENHEIT, cached.forecast.unit)
    }

    @Test
    fun error_noBorraLaCacheAnterior() {
        server.enqueue(MockResponse().setBody(VALID_JSON))
        result()
        server.enqueue(MockResponse().setResponseCode(500))
        result()
        assertTrue(runBlocking { repository().cachedForecast() } != null)
    }

    @Test
    fun cacheConJsonEstropeado_seIgnora() {
        dao.stored = com.example.eltiempo.data.local.CachedForecastEntity(
            city = "X", latitude = 0.0, longitude = 0.0, responseJson = "{roto", updatedAtMillis = 0,
            unit = "celsius"
        )
        assertEquals(null, runBlocking { repository().cachedForecast() })
    }

    @Test
    fun error500_esErrorDelServidor() {
        server.enqueue(MockResponse().setResponseCode(503))
        assertFailure(WeatherError.SERVER, result())
    }

    @Test
    fun jsonRoto_esRespuestaMalFormada() {
        server.enqueue(MockResponse().setBody("{ esto no es json"))
        assertFailure(WeatherError.MALFORMED, result())
    }

    @Test
    fun faltaUnCampo_esRespuestaMalFormada() {
        server.enqueue(MockResponse().setBody("""{"latitude":1.0,"longitude":2.0}"""))
        assertFailure(WeatherError.MALFORMED, result())
    }

    @Test
    fun servidorQueNoContesta_esTiempoAgotado() {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        assertFailure(WeatherError.TIMEOUT, result())
    }

    @Test
    fun hostQueNoExiste_esSinConexion() {
        assertFailure(WeatherError.NO_CONNECTION, result(repository("https://no-existe.invalid/")))
    }

    @Test
    fun conexionRechazada_esSinConexion() {
        val url = server.url("/").toString()
        server.shutdown() // nadie escucha en ese puerto: ConnectException
        assertFailure(WeatherError.NO_CONNECTION, result(repository(url)))
    }

    @Test
    fun ciudadQueNoExiste_esCiudadNoEncontrada() {
        server.enqueue(MockResponse().setBody("""{"generationtime_ms":0.5}""")) // sin "results"
        val result = runBlocking { repository().getForecastForCity("Xyzzyqq", "es", TemperatureUnit.CELSIUS) }
        assertFailure(WeatherError.CITY_NOT_FOUND, result)
    }

    @Test
    fun ciudadEncontrada_pideLaPrevisionDeSusCoordenadas() {
        server.enqueue(MockResponse().setBody("""{"results":[{"name":"Sevilla","latitude":37.38,"longitude":-5.97}]}"""))
        server.enqueue(MockResponse().setBody(VALID_JSON))
        val result = runBlocking { repository().getForecastForCity("sevilla", "es", TemperatureUnit.CELSIUS) }

        assertEquals("Sevilla", (result as WeatherResult.Success).data.city)
        assertTrue(server.takeRequest().path!!.startsWith("/v1/search?name=sevilla"))
        assertTrue(server.takeRequest().path!!.contains("latitude=37.38&longitude=-5.97"))
    }

    private companion object {
        const val VALID_JSON = """
            {"latitude":40.4,"longitude":-3.7,
             "current":{"temperature_2m":10.4,"weather_code":3},
             "daily":{"time":["2026-12-18"],"weather_code":[61],"temperature_2m_max":[10.7],
                      "temperature_2m_min":[6.0],"precipitation_probability_max":[95]}}
        """
    }
}
