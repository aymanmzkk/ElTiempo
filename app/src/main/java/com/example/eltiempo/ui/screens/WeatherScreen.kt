package com.example.eltiempo.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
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
import com.example.eltiempo.ui.theme.ElTiempoTheme

/** Pantalla con estado: observa el ViewModel. */
@Composable
fun WeatherScreen(viewModel: WeatherViewModel = viewModel(factory = WeatherViewModel.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    WeatherContent(uiState = uiState, onRetry = viewModel::load)
}

/** Pantalla sin estado: pinta uno de los cuatro estados. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherContent(uiState: WeatherUiState, onRetry: () -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) }
    ) { innerPadding ->
        val modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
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

// ---------- Previsualizaciones de los cuatro estados ----------

@Preview(name = "Éxito")
@Preview(name = "Éxito oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SuccessPreview() = ElTiempoTheme {
    WeatherContent(WeatherUiState.Success(SampleData.forecast(stringResource(R.string.ciudad_ejemplo))), onRetry = {})
}

@Preview(name = "Cargando")
@Composable
private fun LoadingPreview() = ElTiempoTheme { WeatherContent(WeatherUiState.Loading, onRetry = {}) }

@Preview(name = "Vacío")
@Composable
private fun EmptyPreview() = ElTiempoTheme { WeatherContent(WeatherUiState.Empty, onRetry = {}) }

@Preview(name = "Error")
@Composable
private fun ErrorPreview() = ElTiempoTheme {
    WeatherContent(WeatherUiState.Error(WeatherError.NO_CONNECTION), onRetry = {})
}
