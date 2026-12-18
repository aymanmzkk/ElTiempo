package com.example.eltiempo.ui

import androidx.annotation.StringRes
import com.example.eltiempo.R

/** Resultado de validar lo que el usuario escribe en el buscador. */
sealed interface CityQuery {
    data class Valid(val name: String) : CityQuery
    data class Invalid(@StringRes val message: Int) : CityQuery
}

/** Valida el texto antes de llamar a la API: así no se gastan peticiones inútiles. */
object CityQueryValidator {
    const val MIN_LENGTH = 2
    const val MAX_LENGTH = 60

    fun validate(raw: String): CityQuery {
        val name = raw.trim()
        return when {
            name.isEmpty() -> CityQuery.Invalid(R.string.validacion_vacia)
            name.length < MIN_LENGTH -> CityQuery.Invalid(R.string.validacion_corta)
            name.length > MAX_LENGTH -> CityQuery.Invalid(R.string.validacion_larga)
            else -> CityQuery.Valid(name)
        }
    }
}
