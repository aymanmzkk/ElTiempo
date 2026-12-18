package com.example.eltiempo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.eltiempo.ui.screens.WeatherScreen
import com.example.eltiempo.ui.theme.ElTiempoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ElTiempoTheme {
                WeatherScreen()
            }
        }
    }
}
