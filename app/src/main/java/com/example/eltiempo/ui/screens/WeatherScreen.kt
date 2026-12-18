package com.example.eltiempo.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalContext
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
import com.example.eltiempo.ui.WeatherUiState
import com.example.eltiempo.ui.WeatherViewModel
import com.example.eltiempo.ui.components.EmptyContent
import com.example.eltiempo.ui.components.ErrorContent
import com.example.eltiempo.ui.components.ForecastContent
import com.example.eltiempo.ui.components.LoadingContent
import com.example.eltiempo.ui.components.LocationRationaleDialog
import com.example.eltiempo.ui.components.SearchSection
import com.example.eltiempo.ui.theme.ElTiempoTheme
import kotlinx.coroutines.launch

private const val LOCATION_PERMISSION = Manifest.permission.ACCESS_COARSE_LOCATION

/** Pantalla con estado: observa el ViewModel y gestiona el permiso de ubicación. */
@Composable
fun WeatherScreen(viewModel: WeatherViewModel = viewModel(factory = WeatherViewModel.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val queryError by viewModel.queryError.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = LocalActivity.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showRationale by rememberSaveable { mutableStateOf(false) }

    val deniedMessage = stringResource(R.string.permiso_denegado)
    val blockedMessage = stringResource(R.string.permiso_denegado_siempre)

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
            scope.launch { snackbarHostState.showSnackbar(if (blocked) blockedMessage else deniedMessage) }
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
        onRetry = viewModel::retry,
        snackbarHostState = snackbarHostState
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
    onRetry: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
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
                    is WeatherUiState.Success -> ForecastContent(uiState.forecast, modifier)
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
