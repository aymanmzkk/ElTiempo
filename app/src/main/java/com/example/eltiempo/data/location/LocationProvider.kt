package com.example.eltiempo.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import kotlin.coroutines.resume

data class Coordinates(val latitude: Double, val longitude: Double)

/** Lo que el ViewModel necesita de la ubicación (interfaz para poder probarlo sin dispositivo). */
interface LocationSource {
    fun hasPermission(): Boolean
    suspend fun currentLocation(): Coordinates?
    suspend fun placeName(coordinates: Coordinates): String?
}

/**
 * Obtiene la ubicación aproximada con el Fused Location Provider.
 * No escribe la ubicación en ningún log.
 */
class LocationProvider(private val context: Context) : LocationSource {

    private val client = LocationServices.getFusedLocationProviderClient(context)

    override fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** Ubicación actual o, si el sistema no la da, la última conocida. null si no hay ninguna. */
    @SuppressLint("MissingPermission") // el permiso se comprueba con hasPermission()
    override suspend fun currentLocation(): Coordinates? {
        if (!hasPermission()) return null
        val location = currentLocationOrNull() ?: lastLocationOrNull()
        return location?.let { Coordinates(it.latitude, it.longitude) }
    }

    @SuppressLint("MissingPermission")
    private suspend fun currentLocationOrNull(): Location? = suspendCancellableCoroutine { cont ->
        val cancellation = CancellationTokenSource()
        // Precisión equilibrada: suficiente para el tiempo y gasta menos batería
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token)
            .addOnSuccessListener { cont.resume(it) }
            .addOnFailureListener { cont.resume(null) }
        cont.invokeOnCancellation { cancellation.cancel() }
    }

    @SuppressLint("MissingPermission")
    private suspend fun lastLocationOrNull(): Location? = suspendCancellableCoroutine { cont ->
        client.lastLocation
            .addOnSuccessListener { cont.resume(it) }
            .addOnFailureListener { cont.resume(null) }
    }

    /** Nombre de la localidad para unas coordenadas (Geocoder del sistema). null si no se sabe. */
    override suspend fun placeName(coordinates: Coordinates): String? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        val geocoder = Geocoder(context, Locale.getDefault())
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(
                        coordinates.latitude, coordinates.longitude, 1,
                        object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<android.location.Address>) {
                                cont.resume(addresses.firstOrNull()?.locality)
                            }

                            override fun onError(errorMessage: String?) {
                                cont.resume(null)
                            }
                        }
                    )
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(coordinates.latitude, coordinates.longitude, 1)
                    ?.firstOrNull()?.locality
            }
        } catch (e: IOException) {
            null // sin red el Geocoder falla: se mostrará «Tu ubicación»
        }
    }
}
