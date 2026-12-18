package com.example.eltiempo.data

import androidx.annotation.StringRes
import com.example.eltiempo.R
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Qué ha fallado, con el mensaje que verá el usuario. */
enum class WeatherError(@StringRes val message: Int) {
    /** No hay red: el DNS no resuelve el servidor o no se puede abrir la conexión. */
    NO_CONNECTION(R.string.error_sin_conexion),

    /** Hay red, pero el servidor no contesta a tiempo (timeouts de OkHttp). */
    TIMEOUT(R.string.error_tiempo_agotado),

    /** El servidor contesta con un código HTTP que no es 2xx (4xx, 5xx). */
    SERVER(R.string.error_servidor),

    /** Llega una respuesta, pero el JSON no tiene el formato esperado. */
    MALFORMED(R.string.error_respuesta),

    /** Otro fallo de E/S: TLS, tráfico http sin cifrar bloqueado, conexión cortada… */
    CONNECTION(R.string.error_conexion),

    /** La búsqueda no ha devuelto ninguna ciudad. */
    CITY_NOT_FOUND(R.string.error_ciudad_no_encontrada),

    /** Hay permiso, pero el sistema no da ninguna ubicación (GPS/ubicación desactivados). */
    LOCATION_UNAVAILABLE(R.string.error_ubicacion_no_disponible)
}

/** Resultado de una operación del repositorio: o los datos, o el error concreto. */
sealed interface WeatherResult<out T> {
    data class Success<T>(val data: T) : WeatherResult<T>
    data class Failure(val error: WeatherError) : WeatherResult<Nothing>
}

/**
 * Ejecuta una llamada de red y traduce cada excepción a su [WeatherError].
 * El orden importa: SocketTimeoutException y UnknownHostException también son
 * IOException, así que van antes que el caso general.
 * Las CancellationException (corrutina cancelada) no se capturan: deben propagarse.
 */
suspend fun <T> safeApiCall(call: suspend () -> T): WeatherResult<T> = try {
    WeatherResult.Success(call())
} catch (e: SocketTimeoutException) {
    WeatherResult.Failure(WeatherError.TIMEOUT)
} catch (e: UnknownHostException) {
    WeatherResult.Failure(WeatherError.NO_CONNECTION)
} catch (e: ConnectException) {
    WeatherResult.Failure(WeatherError.NO_CONNECTION)
} catch (e: NoRouteToHostException) {
    WeatherResult.Failure(WeatherError.NO_CONNECTION)
} catch (e: HttpException) {
    WeatherResult.Failure(WeatherError.SERVER)
} catch (e: SerializationException) {
    WeatherResult.Failure(WeatherError.MALFORMED)
} catch (e: IOException) {
    WeatherResult.Failure(WeatherError.CONNECTION)
}
