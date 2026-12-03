package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.LimaAppNavigation
import com.example.ui.theme.LimaAiTheme
import com.example.viewmodel.LimaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val limaViewModel: LimaViewModel = viewModel()
            val settings by limaViewModel.settings.collectAsStateWithLifecycle()
            LimaAiTheme(themePreset = settings.themePreset) {
                LimaAppNavigation(viewModel = limaViewModel)
            }
        }
    }
}
