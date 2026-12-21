package com.manayam.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.manayam.app.core.model.AppThemeMode

val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

private val LightColorScheme = lightColorScheme(
    primary = AccentPrimaryLight,
    onPrimary = TextOnAccentLight,
    primaryContainer = StatusSuccessBgLight,
    onPrimaryContainer = AccentPrimaryHoverLight,
    secondary = StatusInfo,
    onSecondary = Color.White,
    secondaryContainer = StatusInfoBgLight,
    onSecondaryContainer = StatusInfoTextLight,
    tertiary = AccentPrimaryHoverLight,
    onTertiary = Color.White,
    tertiaryContainer = StatusSuccessBgLight,
    onTertiaryContainer = StatusSuccessTextLight,
    background = BgBaseLight,
    onBackground = TextPrimaryLight,
    surface = BgSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = BgSubtleLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = BgSurfaceLight,
    surfaceContainerLow = BgSurfaceLight,
    surfaceContainer = BgBaseLight,
    surfaceContainerHigh = BgSubtleLight,
    surfaceContainerHighest = BorderDefaultLight,
    outline = OutlineStrongLight,
    outlineVariant = BorderDefaultLight,
    error = StatusDanger,
    onError = Color.White,
    errorContainer = StatusDangerBgLight,
    onErrorContainer = StatusDangerTextLight
)

private val DarkColorScheme = darkColorScheme(
    primary = AccentPrimaryDark,
    onPrimary = TextOnAccentDark,
    primaryContainer = StatusWarningBgDark,
    onPrimaryContainer = AccentPrimaryDark,
    secondary = StatusInfo,
    onSecondary = Color.White,
    secondaryContainer = StatusInfoBgDark,
    onSecondaryContainer = StatusInfo,
    tertiary = StatusSuccess,
    onTertiary = TextOnAccentDark,
    tertiaryContainer = StatusSuccessBgDark,
    onTertiaryContainer = StatusSuccess,
    background = BgBaseDark,
    onBackground = TextPrimaryDark,
    surface = BgSurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = BgSubtleDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = BgBaseDark,
    surfaceContainerLow = BgSurfaceLowDark,
    surfaceContainer = BgSurfaceDark,
    surfaceContainerHigh = BgSubtleDark,
    surfaceContainerHighest = BorderDefaultDark,
    outline = OutlineStrongDark,
    outlineVariant = BorderDefaultDark,
    error = StatusDanger,
    onError = Color.White,
    errorContainer = StatusDangerBgDark,
    onErrorContainer = StatusDanger
)

@Composable
fun ManaYamTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    darkTheme: Boolean = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    },
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val statusColors = if (darkTheme) DarkStatusColors else LightStatusColors
    val adaptiveInfo = rememberAdaptiveLayoutInfo()

    val view = LocalView.current
    if (!LocalInspectionMode.current && !view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalAdaptiveLayout provides adaptiveInfo,
        LocalStatusColors provides statusColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ManaYamTypography,
            content = content
        )
    }
}
