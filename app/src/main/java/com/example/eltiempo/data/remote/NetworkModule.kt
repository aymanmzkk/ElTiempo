package com.example.eltiempo.data.remote

import android.util.Log
import com.example.eltiempo.BuildConfig
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/** Construye el cliente HTTP (OkHttp) y la API (Retrofit). */
object NetworkModule {

    /** Siempre https: Android bloquea el tráfico http sin cifrar por defecto. */
    const val FORECAST_BASE_URL = "https://api.open-meteo.com/"
    const val GEOCODING_BASE_URL = "https://geocoding-api.open-meteo.com/"

    /**
     * Las coordenadas y la ciudad buscada van en la URL: se ocultan antes de
     * escribir el log para que no aparezcan en Logcat.
     */
    private val privateParamsInUrl = Regex("(latitude|longitude|name)=[^&\\s]+")

    /** Ignora los campos del JSON que no usamos (timezone, units…). */
    val json = Json { ignoreUnknownKeys = true }

    /**
     * @param connectTimeoutSeconds tiempo máximo para abrir la conexión.
     * @param readTimeoutSeconds tiempo máximo esperando datos del servidor.
     */
    fun okHttpClient(
        connectTimeoutSeconds: Long = 10,
        readTimeoutSeconds: Long = 15
    ): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(connectTimeoutSeconds, TimeUnit.SECONDS)
            .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
            .writeTimeout(readTimeoutSeconds, TimeUnit.SECONDS)

        // Logs de red solo en debug: en release no se añade el interceptor
        if (BuildConfig.DEBUG) {
            val logger = HttpLoggingInterceptor { message ->
                Log.d("OkHttp", redactPrivateParams(message))
            }
            builder.addInterceptor(logger.apply { level = HttpLoggingInterceptor.Level.BASIC })
        }
        return builder.build()
    }

    /** Sustituye por *** el valor de latitude, longitude y name en un texto de log. */
    fun redactPrivateParams(message: String): String = message.replace(privateParamsInUrl, "\$1=***")

    fun openMeteoApi(client: OkHttpClient, baseUrl: String = FORECAST_BASE_URL): OpenMeteoApi =
        retrofit(client, baseUrl).create(OpenMeteoApi::class.java)

    fun geocodingApi(client: OkHttpClient, baseUrl: String = GEOCODING_BASE_URL): GeocodingApi =
        retrofit(client, baseUrl).create(GeocodingApi::class.java)

    private fun retrofit(client: OkHttpClient, baseUrl: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
}
