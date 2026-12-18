package com.example.eltiempo.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.eltiempo.R
import com.example.eltiempo.data.model.DailyForecast
import com.example.eltiempo.data.model.Forecast
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import kotlin.math.roundToInt

/** A partir de esta probabilidad el día se resalta como «lluvioso». */
private const val UMBRAL_LLUVIA_RESALTADA = 50

/**
 * Estado «éxito»: cabecera con el tiempo actual y la lista de los próximos días.
 * [stale] avisa de que es la previsión guardada porque no se ha podido actualizar.
 * [showShakeHint] muestra la pista «Agita el móvil para actualizar».
 */
@Composable
fun ForecastContent(
    forecast: Forecast,
    modifier: Modifier = Modifier,
    stale: Boolean = false,
    showShakeHint: Boolean = false,
    rainAlertEnabled: Boolean = false,
    onRainAlertChange: (Boolean) -> Unit = {}
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(dimensionResource(R.dimen.margen_pantalla)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.espacio_pequeno))
    ) {
        if (stale) {
            item { StaleBanner() }
        }
        item { CurrentWeatherHeader(forecast) }
        item {
            Text(
                text = stringResource(R.string.proximos_dias),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = dimensionResource(R.dimen.espacio_mediano))
            )
        }
        itemsIndexed(forecast.days, key = { _, day -> day.date.toEpochDay() }) { index, day ->
            DayRow(day = day, isToday = index == 0)
        }
        item { RainAlertRow(checked = rainAlertEnabled, onCheckedChange = onRainAlertChange) }
        if (showShakeHint) {
            item {
                Text(
                    text = stringResource(R.string.agitar_pista),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = dimensionResource(R.dimen.espacio_mediano))
                )
            }
        }
        item {
            // Open-Meteo pide citar la fuente de los datos (licencia CC BY 4.0)
            Text(
                text = stringResource(R.string.atribucion),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = dimensionResource(R.dimen.espacio_mediano))
            )
        }
    }
}

@Composable
private fun CurrentWeatherHeader(forecast: Forecast) {
    val condition = forecast.current.condition
    Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.espacio_pequeno))) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = stringResource(R.string.cd_ubicacion),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = forecast.city ?: stringResource(R.string.tu_ubicacion),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(
                    R.string.temperatura_con_unidad,
                    forecast.current.temperature.roundToInt(),
                    stringResource(forecast.unit.symbol)
                ),
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold
            )
            Image(
                painter = painterResource(condition.icon),
                contentDescription = stringResource(R.string.cd_estado_cielo, stringResource(condition.label)),
                modifier = Modifier.size(dimensionResource(R.dimen.icono_cielo_grande))
            )
        }
        Text(
            text = stringResource(condition.label),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(R.string.actualizado, formatDateTime(forecast.updatedAtMillis)),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Fecha y hora cortas en el idioma del dispositivo (p. ej. «18/12/26, 22:15»). */
@Composable
private fun formatDateTime(millis: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    return DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
        .withLocale(locale)
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
}

@Composable
private fun StaleBanner() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        )
    ) {
        Text(
            text = stringResource(R.string.datos_guardados),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(dimensionResource(R.dimen.padding_tarjeta))
        )
    }
}

/** Interruptor del aviso de lluvia. Toda la fila es pulsable (más fácil de tocar). */
@Composable
private fun RainAlertRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Card(
        modifier = Modifier.padding(top = dimensionResource(R.dimen.espacio_mediano)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                .padding(dimensionResource(R.dimen.padding_tarjeta)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.aviso_lluvia_titulo),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.aviso_lluvia_texto),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = null, // lo gestiona la fila
                modifier = Modifier.padding(start = dimensionResource(R.dimen.espacio_mediano))
            )
        }
    }
}

@Composable
private fun DayRow(day: DailyForecast, isToday: Boolean) {
    val locale = LocalConfiguration.current.locales[0]
    val dayName = if (isToday) {
        stringResource(R.string.hoy)
    } else {
        day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).replaceFirstChar { it.titlecase(locale) }
    }
    val rainy = day.rainProbability >= UMBRAL_LLUVIA_RESALTADA
    val rainDescription = stringResource(R.string.cd_probabilidad_lluvia, day.rainProbability)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(dimensionResource(R.dimen.padding_tarjeta)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(dimensionResource(R.dimen.ancho_dia))
            )
            Image(
                painter = painterResource(day.condition.icon),
                contentDescription = stringResource(R.string.cd_estado_cielo, stringResource(day.condition.label)),
                modifier = Modifier.size(dimensionResource(R.dimen.icono_cielo_pequeno))
            )
            Text(
                text = stringResource(R.string.probabilidad_lluvia, day.rainProbability),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (rainy) FontWeight.Bold else FontWeight.Normal,
                color = if (rainy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = dimensionResource(R.dimen.espacio_mediano))
                    .semantics { contentDescription = rainDescription }
            )
            Text(
                text = stringResource(
                    R.string.max_min,
                    day.maxTemperature.roundToInt(),
                    day.minTemperature.roundToInt()
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
