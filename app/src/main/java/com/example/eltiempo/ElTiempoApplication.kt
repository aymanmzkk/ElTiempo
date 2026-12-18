package com.example.eltiempo

import android.app.Application
import com.example.eltiempo.data.WeatherRepository
import com.example.eltiempo.data.remote.NetworkModule

/**
 * Contenedor de dependencias manual: crea una sola vez el cliente HTTP y el
 * repositorio, y los comparte con los ViewModel.
 */
class AppContainer {
    private val okHttpClient by lazy { NetworkModule.okHttpClient() }
    val weatherRepository by lazy { WeatherRepository(NetworkModule.openMeteoApi(okHttpClient)) }
}

class ElTiempoApplication : Application() {
    val container: AppContainer by lazy { AppContainer() }
}
