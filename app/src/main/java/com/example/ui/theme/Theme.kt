package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.preferences.PreferenceManager
import com.materialkolor.DynamicMaterialExpressiveTheme
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicMaterialThemeState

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
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val dynamicThemeState = rememberDynamicMaterialThemeState(
        isDark = useDarkTheme,
        style = PaletteStyle.Expressive,
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
        seedColor = seedColor
    )

    CompositionLocalProvider(LocalFlashDarkTheme provides useDarkTheme) {
        DynamicMaterialExpressiveTheme(
            state = dynamicThemeState,
            motionScheme = MotionScheme.expressive(),
            shapes = FlashShapes,
            typography = FlashTypography,
            animate = true,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    FlashTheme(
        themeMode = if (darkTheme) AppThemeMode.DARK else AppThemeMode.LIGHT,
        seedColor = FlashDefaultSeedColor,
        content = content
    )
}
