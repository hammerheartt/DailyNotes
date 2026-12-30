package com.example.dailynotes

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.dailynotes.ui.MainScreen
import com.example.dailynotes.ui.MainViewModel
import com.example.dailynotes.ui.theme.DailyNotesTheme

class MainActivity : ComponentActivity() {
    // by viewModels: Android creates it once and gives the same one back after a rotation.
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // White clock and battery icons, because the app is always dark.
        val barStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        setContent {
            DailyNotesTheme {
                MainScreen(viewModel)
            }
        }
    }
}
