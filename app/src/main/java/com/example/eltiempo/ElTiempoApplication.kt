package com.example.eltiempo

import android.app.Application
import android.content.Context
import com.example.eltiempo.data.WeatherRepository
import com.example.eltiempo.data.location.LocationProvider
import com.example.eltiempo.data.location.LocationSource
import com.example.eltiempo.data.remote.NetworkModule

/**
 * Contenedor de dependencias manual: crea una sola vez el cliente HTTP y el
 * repositorio, y los comparte con los ViewModel.
 */
class AppContainer(context: Context) {
    private val okHttpClient by lazy { NetworkModule.okHttpClient() }
    val weatherRepository by lazy {
        WeatherRepository(NetworkModule.openMeteoApi(okHttpClient), NetworkModule.geocodingApi(okHttpClient))
    }
    val locationSource: LocationSource by lazy { LocationProvider(context) }
}

class ElTiempoApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
