package com.example.eltiempo

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.example.eltiempo.data.WeatherRepository
import com.example.eltiempo.data.local.ElTiempoDatabase
import com.example.eltiempo.data.local.MIGRATION_1_2
import com.example.eltiempo.data.location.LocationProvider
import com.example.eltiempo.data.location.LocationSource
import com.example.eltiempo.data.preferences.DataStoreUserPreferences
import com.example.eltiempo.data.preferences.UserPreferences
import com.example.eltiempo.data.remote.NetworkModule
import com.example.eltiempo.work.RainAlerts
import com.example.eltiempo.work.RainCheckWorker
import com.example.eltiempo.work.WorkManagerRainAlerts

/**
 * Contenedor de dependencias manual: crea una sola vez el cliente HTTP, la base
 * de datos y el repositorio, y los comparte con los ViewModel y el Worker.
 */
class AppContainer(context: Context) {
    private val okHttpClient by lazy { NetworkModule.okHttpClient() }
    private val database by lazy {
        Room.databaseBuilder(context, ElTiempoDatabase::class.java, "eltiempo.db")
            .addMigrations(MIGRATION_1_2)
            .build()
    }
    val weatherRepository by lazy {
        WeatherRepository(
            NetworkModule.openMeteoApi(okHttpClient),
            NetworkModule.geocodingApi(okHttpClient),
            database.cachedForecastDao()
        )
    }
    val locationSource: LocationSource by lazy { LocationProvider(context) }
    val rainAlerts: RainAlerts by lazy { WorkManagerRainAlerts(context) }
    val preferences: UserPreferences by lazy { DataStoreUserPreferences(context) }
}

class ElTiempoApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        RainCheckWorker.createChannel(this)
    }
}
