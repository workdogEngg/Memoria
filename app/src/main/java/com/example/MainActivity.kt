package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.MainAppScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.FlashDefaultSeedColor
import com.example.ui.theme.FlashTheme
import com.example.ui.theme.WallpaperSeedExtractor
import com.example.ui.viewmodel.FlashCardViewModel

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: FlashCardViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            val themeMode = AppThemeMode.fromPref(uiState.themeMode)
            val isDark = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            // Keep Android 12+ status/navigation bar icon contrast matched to Light/Dark mode
            DisposableEffect(isDark) {
                val style = if (isDark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }

            // Extract dynamic M3 Expressive seed color whenever Flash's wallpaper changes
            LaunchedEffect(uiState.backgroundImageUrl) {
                val extracted = WallpaperSeedExtractor.extractSeedColor(
                    context = applicationContext,
                    urlOrPath = uiState.backgroundImageUrl
                )
                viewModel.updateWallpaperSeedArgb(extracted.toArgb())
            }

            val activeSeedColor = if (uiState.wallpaperSeedArgb != 0) {
                Color(uiState.wallpaperSeedArgb)
            } else {
                FlashDefaultSeedColor
            }

            FlashTheme(
                themeMode = themeMode,
                seedColor = activeSeedColor
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainAppScreen(viewModel = viewModel)
                }
            }
        }
    }
}
