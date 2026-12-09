package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.preferences.PreferenceManager
import com.materialkolor.material3.DynamicMaterialExpressiveTheme

enum class AppThemeMode(val prefValue: String, val label: String) {
    SYSTEM(PreferenceManager.THEME_SYSTEM, "System"),
    LIGHT(PreferenceManager.THEME_LIGHT, "Light"),
    DARK(PreferenceManager.THEME_DARK, "Dark");

    companion object {
        fun fromPref(value: String?): AppThemeMode =
            entries.firstOrNull { it.prefValue.equals(value, ignoreCase = true) } ?: SYSTEM
    }
}

val LocalFlashDarkTheme = staticCompositionLocalOf { true }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FlashTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    seedColor: Color = FlashDefaultSeedColor,
    animate: Boolean = true,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    CompositionLocalProvider(LocalFlashDarkTheme provides useDarkTheme) {
        DynamicMaterialExpressiveTheme(
            seedColor = seedColor,
            motionScheme = MotionScheme.expressive(),
            isDark = useDarkTheme,
            shapes = FlashShapes,
            typography = FlashTypography,
            animate = animate,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    FlashTheme(
        themeMode = if (darkTheme) AppThemeMode.DARK else AppThemeMode.LIGHT,
        seedColor = FlashDefaultSeedColor,
        animate = false,
        content = content
    )
}
