package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.local.AppThemeMode

private val FenixDarkColorScheme = darkColorScheme(
    primary = SignalAmber,
    onPrimary = DarkFenixPalette.bg,
    primaryContainer = SignalAmberDeep,
    onPrimaryContainer = DarkFenixPalette.textPrimary,
    secondary = DarkFenixPalette.radioEmerald,
    onSecondary = DarkFenixPalette.bg,
    secondaryContainer = DarkFenixPalette.radioEmeraldDim,
    onSecondaryContainer = DarkFenixPalette.radioEmerald,
    tertiary = DarkFenixPalette.privateCyan,
    onTertiary = DarkFenixPalette.bg,
    tertiaryContainer = DarkFenixPalette.privateCyanDim,
    onTertiaryContainer = DarkFenixPalette.privateCyan,
    background = DarkFenixPalette.bg,
    onBackground = DarkFenixPalette.textPrimary,
    surface = DarkFenixPalette.surface,
    onSurface = DarkFenixPalette.textPrimary,
    surfaceVariant = DarkFenixPalette.panelElevated,
    onSurfaceVariant = DarkFenixPalette.textSecondary,
    surfaceContainerLowest = DarkFenixPalette.bg,
    surfaceContainerLow = DarkFenixPalette.surface,
    surfaceContainer = DarkFenixPalette.panelElevated,
    surfaceContainerHigh = DarkFenixPalette.panelHighest,
    surfaceContainerHighest = DarkFenixPalette.hairlineBorder,
    outline = DarkFenixPalette.hairlineBorder,
    outlineVariant = DarkFenixPalette.hairlineBorder,
    error = DarkFenixPalette.dangerCoral,
    onError = DarkFenixPalette.bg
)

private val FenixLightColorScheme = lightColorScheme(
    primary = SignalAmber,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5D9),
    onPrimaryContainer = SignalAmberDeep,
    secondary = LightFenixPalette.radioEmerald,
    onSecondary = Color.White,
    secondaryContainer = LightFenixPalette.radioEmeraldDim,
    onSecondaryContainer = LightFenixPalette.radioEmerald,
    tertiary = LightFenixPalette.privateCyan,
    onTertiary = Color.White,
    tertiaryContainer = LightFenixPalette.privateCyanDim,
    onTertiaryContainer = LightFenixPalette.privateCyan,
    background = LightFenixPalette.bg,
    onBackground = LightFenixPalette.textPrimary,
    surface = LightFenixPalette.surface,
    onSurface = LightFenixPalette.textPrimary,
    surfaceVariant = LightFenixPalette.panelElevated,
    onSurfaceVariant = LightFenixPalette.textSecondary,
    surfaceContainerLowest = LightFenixPalette.surface,
    surfaceContainerLow = LightFenixPalette.bg,
    surfaceContainer = LightFenixPalette.panelElevated,
    surfaceContainerHigh = LightFenixPalette.panelHighest,
    surfaceContainerHighest = LightFenixPalette.hairlineBorder,
    outline = LightFenixPalette.hairlineBorder,
    outlineVariant = LightFenixPalette.hairlineBorder,
    error = LightFenixPalette.dangerCoral,
    onError = Color.White
)

private val FenixShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FenixTalkTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.AUTO -> isSystemInDarkTheme()
    }
    val palette = if (useDark) DarkFenixPalette else LightFenixPalette
    val colorScheme = if (useDark) FenixDarkColorScheme else FenixLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalFenixColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FenixTalkTypography,
            shapes = FenixShapes,
            content = content
        )
    }
}
