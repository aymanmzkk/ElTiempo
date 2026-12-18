package com.example.eltiempo

import com.example.eltiempo.ui.CityQuery
import com.example.eltiempo.ui.CityQueryValidator
import org.junit.Assert.assertEquals
import org.junit.Test

class CityQueryValidatorTest {

    @Test
    fun textoVacioOSoloEspacios_noEsValido() {
        assertEquals(CityQuery.Invalid(R.string.validacion_vacia), CityQueryValidator.validate(""))
        assertEquals(CityQuery.Invalid(R.string.validacion_vacia), CityQueryValidator.validate("   "))
    }

    @Test
    fun textoDemasiadoCortoOLargo_noEsValido() {
        assertEquals(CityQuery.Invalid(R.string.validacion_corta), CityQueryValidator.validate("a"))
        assertEquals(CityQuery.Invalid(R.string.validacion_larga), CityQueryValidator.validate("a".repeat(61)))
    }

    @Test
    fun ciudadValida_seQuitanLosEspaciosDeLosLados() {
        assertEquals(CityQuery.Valid("San Sebastián"), CityQueryValidator.validate("  San Sebastián "))
    }
}
