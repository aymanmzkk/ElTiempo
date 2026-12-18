package com.example.eltiempo.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.net.toUri
import java.util.Locale

/**
 * Intents implícitos: la app dice QUÉ quiere hacer (compartir, ver un mapa)
 * y el sistema elige qué app lo hace. Si no hay ninguna, startActivity lanza
 * ActivityNotFoundException, así que cada función devuelve si ha funcionado.
 */
object Intents {

    /** Comparte un texto. El selector (chooser) deja elegir la app cada vez. */
    fun share(context: Context, text: String, chooserTitle: String): Boolean {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        return start(context, Intent.createChooser(send, chooserTitle))
    }

    /** Abre el sitio en una app de mapas con un URI geo: (coordenadas redondeadas). */
    fun openMap(context: Context, latitude: Double, longitude: Double, label: String): Boolean =
        start(context, Intent(Intent.ACTION_VIEW, geoUri(latitude, longitude, label)))

    /** Pantalla de información de la app en Ajustes, donde se pueden cambiar los permisos. */
    fun openAppSettings(context: Context): Boolean = start(
        context,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    )

    /**
     * geo:0,0?q=lat,lon(etiqueta) pone una chincheta en el sitio. Las coordenadas se
     * redondean a 2 decimales (~1 km) y se formatean con Locale.US: en español
     * String.format usaría coma decimal («40,42») y el URI dejaría de ser válido.
     */
    fun geoUri(latitude: Double, longitude: Double, label: String): Uri {
        val coordinates = String.format(Locale.US, "%.2f,%.2f", latitude, longitude)
        return "geo:0,0?q=$coordinates(${Uri.encode(label)})".toUri()
    }

    private fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}
