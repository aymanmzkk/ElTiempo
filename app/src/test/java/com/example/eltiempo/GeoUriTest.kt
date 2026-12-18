package com.example.eltiempo

import com.example.eltiempo.ui.Intents
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class GeoUriTest {

    private val original = Locale.getDefault()

    @After
    fun tearDown() = Locale.setDefault(original)

    @Test
    fun coordenadasRedondeadasYConPuntoDecimalAunqueElIdiomaSeaEspanol() {
        Locale.setDefault(Locale.forLanguageTag("es-ES"))
        val uri = Intents.geoUri(40.416512, -3.702563, "Madrid centro")
        assertEquals("geo:0,0?q=40.42,-3.70(Madrid%20centro)", uri.toString())
    }
}
