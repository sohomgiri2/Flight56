package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainViewModel
import com.example.ui.screens.Flight56RootApp
import com.example.ui.theme.Flight56Theme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val preset by viewModel.activePreset.collectAsStateWithLifecycle()

            Flight56Theme(
                darkTheme = settings.darkTheme,
                highContrast = settings.highContrast,
                accentHex = preset.uiAccentHex,
                secondaryHex = preset.uiSecondaryHex,
                fontPreset = preset.fontPreset,
                fontScale = preset.uiScale
            ) {
                Flight56RootApp(viewModel = viewModel)
            }
        }
    }
}
