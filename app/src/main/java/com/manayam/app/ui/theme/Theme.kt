package com.manayam.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.manayam.app.core.model.AppThemeMode

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimaryLight,
    onPrimary = OnTerracottaPrimaryLight,
    primaryContainer = TerracottaContainerLight,
    onPrimaryContainer = OnTerracottaContainerLight,
    secondary = TurmericSecondaryLight,
    onSecondary = OnTurmericSecondaryLight,
    secondaryContainer = TurmericContainerLight,
    onSecondaryContainer = OnTurmericContainerLight,
    tertiary = KemangiTertiaryLight,
    onTertiary = OnKemangiTertiaryLight,
    tertiaryContainer = KemangiContainerLight,
    onTertiaryContainer = OnKemangiContainerLight,
    background = WarmBackgroundLight,
    onBackground = OnWarmBackgroundLight,
    surface = WarmSurfaceLight,
    onSurface = OnWarmSurfaceLight,
    surfaceVariant = WarmSurfaceVariantLight,
    onSurfaceVariant = OnWarmSurfaceVariantLight,
    outline = WarmOutlineLight,
    outlineVariant = WarmOutlineVariantLight,
    error = LossRed,
    onError = Color.White,
    errorContainer = LossRedContainer,
    onErrorContainer = Color(0xFF410002)
)

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaPrimaryDark,
    onPrimary = OnTerracottaPrimaryDark,
    primaryContainer = TerracottaContainerDark,
    onPrimaryContainer = OnTerracottaContainerDark,
    secondary = TurmericSecondaryDark,
    onSecondary = OnTurmericSecondaryDark,
    secondaryContainer = TurmericContainerDark,
    onSecondaryContainer = OnTurmericContainerDark,
    tertiary = KemangiTertiaryDark,
    onTertiary = OnKemangiTertiaryDark,
    tertiaryContainer = KemangiContainerDark,
    onTertiaryContainer = OnKemangiContainerDark,
    background = WarmBackgroundDark,
    onBackground = OnWarmBackgroundDark,
    surface = WarmSurfaceDark,
    onSurface = OnWarmSurfaceDark,
    surfaceVariant = WarmSurfaceVariantDark,
    onSurfaceVariant = OnWarmSurfaceVariantDark,
    outline = WarmOutlineDark,
    outlineVariant = WarmOutlineVariantDark,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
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

    CompositionLocalProvider(LocalAdaptiveLayout provides adaptiveInfo) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ManaYamTypography,
            content = content
        )
    }
}
