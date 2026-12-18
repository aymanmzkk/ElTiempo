package com.example.eltiempo.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.eltiempo.R
import com.example.eltiempo.data.SampleData
import com.example.eltiempo.data.WeatherError
import com.example.eltiempo.data.model.Forecast
import com.example.eltiempo.data.model.TemperatureUnit
import com.example.eltiempo.ui.Intents
import com.example.eltiempo.ui.WeatherUiState
import com.example.eltiempo.ui.WeatherViewModel
import com.example.eltiempo.ui.components.EmptyContent
import com.example.eltiempo.ui.components.ErrorContent
import com.example.eltiempo.ui.components.ForecastContent
import com.example.eltiempo.ui.components.LoadingContent
import com.example.eltiempo.ui.components.LocationRationaleDialog
import com.example.eltiempo.ui.components.SearchSection
import com.example.eltiempo.sensors.ShakeEffect
import com.example.eltiempo.sensors.hasAccelerometer
import com.example.eltiempo.ui.theme.ElTiempoTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val LOCATION_PERMISSION = Manifest.permission.ACCESS_COARSE_LOCATION

/** Pantalla con estado: observa el ViewModel y gestiona el permiso de ubicación. */
@Composable
fun WeatherScreen(viewModel: WeatherViewModel = viewModel(factory = WeatherViewModel.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val queryError by viewModel.queryError.collectAsStateWithLifecycle()
    val rainAlertEnabled by viewModel.rainAlertEnabled.collectAsStateWithLifecycle()
    val unit by viewModel.unit.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = LocalActivity.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showRationale by rememberSaveable { mutableStateOf(false) }

    val deniedMessage = stringResource(R.string.permiso_denegado)
    val blockedMessage = stringResource(R.string.permiso_denegado_siempre)
    val settingsLabel = stringResource(R.string.boton_ajustes)
    val noMapsMessage = stringResource(R.string.error_sin_app_mapas)
    val noShareMessage = stringResource(R.string.error_sin_app_compartir)
    val shareTitle = stringResource(R.string.compartir_titulo)
    val shareText = (uiState as? WeatherUiState.Success)?.forecast?.let { shareText(it) }
    val placeLabel = (uiState as? WeatherUiState.Success)?.forecast?.city ?: stringResource(R.string.tu_ubicacion)
    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss() // el mensaje nuevo sustituye al anterior
            snackbarHostState.showSnackbar(message)
        }
    }

    // Agitar el móvil = actualizar, con vibración corta y un mensaje como respuesta
    val haptics = LocalHapticFeedback.current
    val updatingMessage = stringResource(R.string.agitar_actualizando)
    val noPlaceMessage = stringResource(R.string.agitar_sin_sitio)
    val canShake = remember(context) { hasAccelerometer(context) }
    ShakeEffect {
        if (viewModel.refresh()) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            showMessage(updatingMessage)
        } else {
            showMessage(noPlaceMessage)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.useMyLocation()
        } else {
            // Si tras denegar el sistema ya no muestra la explicación, el usuario
            // marcó «No volver a preguntar» (o lo denegó dos veces): está bloqueado.
            val blocked = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, LOCATION_PERMISSION)
            scope.launch {
                if (blocked) {
                    // Desde aquí solo se puede activar en Ajustes: se ofrece el atajo
                    val result = snackbarHostState.showSnackbar(blockedMessage, actionLabel = settingsLabel)
                    if (result == SnackbarResult.ActionPerformed) Intents.openAppSettings(context)
                } else {
                    snackbarHostState.showSnackbar(deniedMessage)
                }
            }
        }
    }

    // Aviso de lluvia: en Android 13+ hace falta el permiso de notificaciones.
    // Se pide al activar el interruptor, que es cuando el usuario entiende para qué es.
    val notificationDeniedMessage = stringResource(R.string.notif_permiso_denegado)
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setRainAlert(true)
        } else {
            scope.launch {
                val result = snackbarHostState.showSnackbar(notificationDeniedMessage, actionLabel = settingsLabel)
                if (result == SnackbarResult.ActionPerformed) Intents.openAppSettings(context)
            }
        }
    }
    val onRainAlertChange: (Boolean) -> Unit = { enable ->
        val needsPermission = enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setRainAlert(enable)
        }
    }

    // El permiso se pide solo cuando el usuario pulsa el botón, nunca al abrir la app
    val onUseLocation = {
        val granted = ContextCompat.checkSelfPermission(context, LOCATION_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) viewModel.useMyLocation() else showRationale = true
    }

    if (showRationale) {
        LocationRationaleDialog(
            onContinue = {
                showRationale = false
                permissionLauncher.launch(LOCATION_PERMISSION)
            },
            onDismiss = { showRationale = false }
        )
    }

    WeatherContent(
        uiState = uiState,
        query = query,
        queryError = queryError,
        onQueryChange = viewModel::onQueryChange,
        onSearch = viewModel::searchCity,
        onUseLocation = onUseLocation,
        unit = unit,
        onUnitChange = viewModel::setUnit,
        onRetry = viewModel::retry,
        showShakeHint = canShake,
        rainAlertEnabled = rainAlertEnabled,
        onRainAlertChange = onRainAlertChange,
        onShare = {
            if (shareText != null && !Intents.share(context, shareText, shareTitle)) showMessage(noShareMessage)
        },
        onOpenMap = {
            val forecast = (uiState as? WeatherUiState.Success)?.forecast
            if (forecast != null &&
                !Intents.openMap(context, forecast.latitude, forecast.longitude, placeLabel)
            ) showMessage(noMapsMessage)
        },
        snackbarHostState = snackbarHostState
    )
}

/** Texto para compartir: sitio, tiempo actual y resumen de hoy. Sin coordenadas. */
@Composable
private fun shareText(forecast: Forecast): String {
    val today = forecast.days.first()
    return stringResource(
        R.string.compartir_texto,
        forecast.city ?: stringResource(R.string.tu_ubicacion),
        stringResource(
            R.string.temperatura_con_unidad,
            forecast.current.temperature.roundToInt(),
            stringResource(forecast.unit.symbol)
        ),
        stringResource(forecast.current.condition.label).lowercase(),
        today.maxTemperature.roundToInt(),
        today.minTemperature.roundToInt(),
        today.rainProbability
    )
}

/** Pantalla sin estado: buscador arriba y debajo uno de los cuatro estados. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherContent(
    uiState: WeatherUiState,
    query: String = "",
    @StringRes queryError: Int? = null,
    onQueryChange: (String) -> Unit = {},
    onSearch: () -> Unit = {},
    onUseLocation: () -> Unit = {},
    unit: TemperatureUnit = TemperatureUnit.CELSIUS,
    onUnitChange: (TemperatureUnit) -> Unit = {},
    onRetry: () -> Unit = {},
    onShare: () -> Unit = {},
    onOpenMap: () -> Unit = {},
    showShakeHint: Boolean = false,
    rainAlertEnabled: Boolean = false,
    onRainAlertChange: (Boolean) -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    // Solo tiene sentido compartir o ver en el mapa cuando hay previsión
                    if (uiState is WeatherUiState.Success) {
                        IconButton(onClick = onOpenMap) {
                            Icon(Icons.Filled.Place, contentDescription = stringResource(R.string.cd_ver_mapa))
                        }
                        IconButton(onClick = onShare) {
                            Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.cd_compartir))
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SearchSection(
                query = query,
                queryError = queryError,
                onQueryChange = onQueryChange,
                onSearch = onSearch,
                onUseLocation = onUseLocation,
                unit = unit,
                onUnitChange = onUnitChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = dimensionResource(R.dimen.margen_pantalla))
            )
            Box(modifier = Modifier.weight(1f)) {
                val modifier = Modifier.fillMaxSize()
                when (uiState) {
                    WeatherUiState.Loading -> LoadingContent(modifier)
                    WeatherUiState.Empty -> EmptyContent(
                        title = stringResource(R.string.vacio_titulo),
                        text = stringResource(R.string.vacio_texto),
                        modifier = modifier
                    )
                    is WeatherUiState.Error -> ErrorContent(
                        message = stringResource(uiState.error.message),
                        onRetry = onRetry,
                        modifier = modifier
                    )
                    is WeatherUiState.Success -> ForecastContent(
                        forecast = uiState.forecast,
                        modifier = modifier,
                        stale = uiState.stale,
                        showShakeHint = showShakeHint,
                        rainAlertEnabled = rainAlertEnabled,
                        onRainAlertChange = onRainAlertChange
                    )
                }
            }
        }
    }
}

// ---------- Previsualizaciones de los cuatro estados ----------

@Preview(name = "Éxito")
@Preview(name = "Éxito oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SuccessPreview() = ElTiempoTheme {
    WeatherContent(WeatherUiState.Success(SampleData.forecast(stringResource(R.string.ciudad_ejemplo))))
}

@Preview(name = "Cargando")
@Composable
private fun LoadingPreview() = ElTiempoTheme { WeatherContent(WeatherUiState.Loading) }

@Preview(name = "Vacío")
@Composable
private fun EmptyPreview() = ElTiempoTheme { WeatherContent(WeatherUiState.Empty) }

@Preview(name = "Error y validación")
@Composable
private fun ErrorPreview() = ElTiempoTheme {
    WeatherContent(
        uiState = WeatherUiState.Error(WeatherError.CITY_NOT_FOUND),
        query = "x",
        queryError = R.string.validacion_corta
    )
}
