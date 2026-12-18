package com.example.eltiempo.data.remote

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** Construye el cliente HTTP (OkHttp) y la API (Retrofit). */
object NetworkModule {

    /** Siempre https: Android bloquea el tráfico http sin cifrar por defecto. */
    const val FORECAST_BASE_URL = "https://api.open-meteo.com/"

    /** Ignora los campos del JSON que no usamos (timezone, units…). */
    private val json = Json { ignoreUnknownKeys = true }

    fun okHttpClient(): OkHttpClient = OkHttpClient.Builder().build()

    fun openMeteoApi(client: OkHttpClient, baseUrl: String = FORECAST_BASE_URL): OpenMeteoApi =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(OpenMeteoApi::class.java)
}
