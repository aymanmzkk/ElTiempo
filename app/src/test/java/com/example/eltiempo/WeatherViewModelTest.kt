package com.example.eltiempo

import com.example.eltiempo.data.WeatherError
import com.example.eltiempo.data.WeatherRepository
import com.example.eltiempo.data.location.Coordinates
import com.example.eltiempo.data.location.LocationSource
import com.example.eltiempo.data.model.TemperatureUnit
import com.example.eltiempo.data.remote.CityDto
import com.example.eltiempo.data.remote.CurrentDto
import com.example.eltiempo.data.remote.DailyDto
import com.example.eltiempo.data.remote.ForecastResponse
import com.example.eltiempo.data.remote.GeocodingApi
import com.example.eltiempo.data.remote.GeocodingResponse
import com.example.eltiempo.data.remote.OpenMeteoApi
import com.example.eltiempo.ui.WeatherUiState
import com.example.eltiempo.ui.WeatherViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.net.UnknownHostException

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelTest {

    // ---------- Dobles de prueba (sin red ni dispositivo) ----------

    private class FakeForecastApi : OpenMeteoApi {
        var failWith: IOException? = null
        var calls = 0
        var lastUnit: String? = null
        override suspend fun getForecast(
            latitude: Double, longitude: Double, current: String, daily: String,
            temperatureUnit: String, timezone: String, forecastDays: Int
        ): ForecastResponse {
            calls++
            lastUnit = temperatureUnit
            failWith?.let { throw it }
            return ForecastResponse(
                latitude, longitude,
                CurrentDto(temperature = 20.0, weatherCode = 0),
                DailyDto(listOf("2026-12-18"), listOf(0), listOf(22.0), listOf(12.0), listOf(5))
            )
        }
    }

    private class FakeGeocodingApi : GeocodingApi {
        var results = listOf(CityDto("Sevilla", 37.38, -5.97))
        var calls = 0
        override suspend fun search(name: String, count: Int, language: String, format: String): GeocodingResponse {
            calls++
            return GeocodingResponse(results)
        }
    }

    private class FakeLocation : LocationSource {
        var granted = true
        var coordinates: Coordinates? = Coordinates(40.0, -3.0)
        var name: String? = null
        override fun hasPermission() = granted
        override suspend fun currentLocation() = coordinates
        override suspend fun placeName(coordinates: Coordinates) = name
    }

    private val forecastApi = FakeForecastApi()
    private val geocodingApi = FakeGeocodingApi()
    private val location = FakeLocation()
    private val dao = FakeCachedForecastDao()
    private val rainAlerts = FakeRainAlerts()
    private val preferences = FakeUserPreferences()
    private val repository = WeatherRepository(forecastApi, geocodingApi, dao)
    private lateinit var viewModel: WeatherViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = WeatherViewModel(repository, location, rainAlerts, preferences)
    }

    /** Simula abrir la app otra vez (ViewModel nuevo con la misma base de datos). */
    private fun reopenApp() = WeatherViewModel(repository, location, rainAlerts, preferences)

    @After
    fun tearDown() = Dispatchers.resetMain()

    // ---------- Pruebas ----------

    @Test
    fun alAbrir_estadoVacioYSinPeticiones() {
        assertEquals(WeatherUiState.Empty, viewModel.uiState.value)
        assertEquals(0, forecastApi.calls)
    }

    @Test
    fun busquedaVacia_muestraErrorDeValidacionYNoLlamaALaApi() {
        viewModel.onQueryChange("  ")
        viewModel.searchCity()
        assertEquals(R.string.validacion_vacia, viewModel.queryError.value)
        assertEquals(0, geocodingApi.calls)
    }

    @Test
    fun escribirDeNuevo_borraElErrorDeValidacion() {
        viewModel.searchCity()
        viewModel.onQueryChange("Se")
        assertNull(viewModel.queryError.value)
    }

    @Test
    fun ciudadValida_muestraSuPrevision() {
        viewModel.onQueryChange("sevilla")
        viewModel.searchCity()
        val state = viewModel.uiState.value as WeatherUiState.Success
        assertEquals("Sevilla", state.forecast.city)
    }

    @Test
    fun ciudadInexistente_errorCiudadNoEncontrada() {
        geocodingApi.results = emptyList()
        viewModel.onQueryChange("Xyzzyqq")
        viewModel.searchCity()
        assertEquals(WeatherUiState.Error(WeatherError.CITY_NOT_FOUND), viewModel.uiState.value)
    }

    @Test
    fun ubicacionSinNombre_usaNullParaQueLaPantallaPongaTuUbicacion() {
        viewModel.useMyLocation()
        val state = viewModel.uiState.value as WeatherUiState.Success
        assertNull(state.forecast.city)
    }

    @Test
    fun ubicacionNoDisponible_errorPropio() {
        location.coordinates = null
        viewModel.useMyLocation()
        assertEquals(WeatherUiState.Error(WeatherError.LOCATION_UNAVAILABLE), viewModel.uiState.value)
    }

    @Test
    fun sinPermiso_noSePideNada() {
        location.granted = false
        viewModel.useMyLocation()
        assertEquals(WeatherUiState.Empty, viewModel.uiState.value)
        assertEquals(0, forecastApi.calls)
    }

    @Test
    fun agitarSinSitioElegido_noHaceNada() {
        assertFalse(viewModel.refresh())
        assertEquals(WeatherUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun agitarConSitio_vuelveAPedirLaPrevision() {
        viewModel.onQueryChange("Sevilla")
        viewModel.searchCity()
        assertTrue(viewModel.refresh())
        assertEquals(2, forecastApi.calls)
    }

    @Test
    fun alAbrirConCache_actualizaYQuitaElAviso() {
        viewModel.onQueryChange("Sevilla")
        viewModel.searchCity()

        val reopened = reopenApp()
        val state = reopened.uiState.value as WeatherUiState.Success
        assertEquals("Sevilla", state.forecast.city)
        assertFalse(state.stale)
        assertEquals(2, forecastApi.calls) // la búsqueda + la actualización al abrir
    }

    @Test
    fun alAbrirConCacheEnModoAvion_seVeLaPrevisionGuardada() {
        viewModel.onQueryChange("Sevilla")
        viewModel.searchCity()
        forecastApi.failWith = UnknownHostException()

        val reopened = reopenApp()
        val state = reopened.uiState.value as WeatherUiState.Success
        assertEquals("Sevilla", state.forecast.city)
        assertTrue(state.stale)
        assertTrue(reopened.refresh()) // y se puede volver a intentar
    }

    @Test
    fun interruptorDelAviso_activaYDesactivaLaTarea() {
        viewModel.setRainAlert(true)
        assertTrue(rainAlerts.enabled.value)
        viewModel.setRainAlert(false)
        assertFalse(rainAlerts.enabled.value)
    }

    @Test
    fun cambiarAFahrenheit_seGuardaYVuelveAPedirEnFahrenheit() {
        viewModel.onQueryChange("Sevilla")
        viewModel.searchCity()
        viewModel.setUnit(TemperatureUnit.FAHRENHEIT)

        assertEquals(TemperatureUnit.FAHRENHEIT, preferences.unit.value)
        assertEquals("fahrenheit", forecastApi.lastUnit)
        val state = viewModel.uiState.value as WeatherUiState.Success
        assertEquals(TemperatureUnit.FAHRENHEIT, state.forecast.unit)
    }

    @Test
    fun ciudadEncontrada_seGuardaComoUltimaYSeRellenaAlVolverAAbrir() {
        viewModel.onQueryChange("sevilla")
        viewModel.searchCity()
        assertEquals("Sevilla", preferences.lastCity.value)
        assertEquals("Sevilla", reopenApp().query.value)
    }

    @Test
    fun ubicacion_noSeGuardaComoUltimaCiudad() {
        location.name = "Getafe"
        viewModel.useMyLocation()
        assertNull(preferences.lastCity.value)
    }

    @Test
    fun reintentar_repiteLaUltimaPeticion() {
        forecastApi.failWith = UnknownHostException()
        viewModel.useMyLocation()
        assertEquals(WeatherUiState.Error(WeatherError.NO_CONNECTION), viewModel.uiState.value)

        forecastApi.failWith = null
        viewModel.retry()
        assertTrue(viewModel.uiState.value is WeatherUiState.Success)
        assertEquals(2, forecastApi.calls)
    }
}
