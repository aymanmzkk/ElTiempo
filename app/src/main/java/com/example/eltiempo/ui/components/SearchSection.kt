package com.example.eltiempo.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.example.eltiempo.R
import com.example.eltiempo.data.model.TemperatureUnit

/** Buscador de ciudad y botón «Usar mi ubicación». */
@Composable
fun SearchSection(
    query: String,
    @StringRes queryError: Int?,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onUseLocation: () -> Unit,
    unit: TemperatureUnit,
    onUnitChange: (TemperatureUnit) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val search = {
        keyboard?.hide()
        onSearch()
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.espacio_pequeno))
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text(stringResource(R.string.ciudad_label)) },
            placeholder = { Text(stringResource(R.string.ciudad_placeholder)) },
            singleLine = true,
            isError = queryError != null,
            supportingText = queryError?.let { { Text(stringResource(it)) } },
            trailingIcon = {
                IconButton(onClick = search) {
                    Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.cd_buscar))
                }
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(onSearch = { search() }),
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onUseLocation) {
                // Decorativo: el texto del botón ya dice lo que hace
                Icon(
                    Icons.Filled.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize)
                )
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.boton_usar_ubicacion))
            }
            Spacer(Modifier.weight(1f))
            UnitSelector(unit = unit, onUnitChange = onUnitChange)
        }
    }
}

/** Selector °C / °F. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitSelector(unit: TemperatureUnit, onUnitChange: (TemperatureUnit) -> Unit) {
    val description = stringResource(R.string.cd_unidad)
    SingleChoiceSegmentedButtonRow(modifier = Modifier.semantics { contentDescription = description }) {
        TemperatureUnit.entries.forEachIndexed { index, option ->
            SegmentedButton(
                selected = unit == option,
                onClick = { onUnitChange(option) },
                shape = SegmentedButtonDefaults.itemShape(index, TemperatureUnit.entries.size),
                icon = {} // sin la marca de «seleccionado» para que quepa en pantallas pequeñas
            ) {
                Text(stringResource(option.symbol))
            }
        }
    }
}

/** Explica para qué se usa la ubicación antes de que el sistema pida el permiso. */
@Composable
fun LocationRationaleDialog(onContinue: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
        title = { Text(stringResource(R.string.permiso_titulo)) },
        text = { Text(stringResource(R.string.permiso_texto)) },
        confirmButton = {
            TextButton(onClick = onContinue) { Text(stringResource(R.string.permiso_continuar)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.permiso_ahora_no)) }
        }
    )
}
