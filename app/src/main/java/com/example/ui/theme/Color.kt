package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class FenixColorPalette(
    val bg: Color,
    val surface: Color,
    val panelElevated: Color,
    val panelHighest: Color,
    val hairlineBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val radioEmerald: Color,
    val radioEmeraldDim: Color,
    val privateCyan: Color,
    val privateCyanDim: Color,
    val lcdAmber: Color,
    val dangerCoral: Color
)

// FenixTalk Dark Palette — Obsidian Slate + Phoenix Orange + Radio Emerald
val DarkFenixPalette = FenixColorPalette(
    bg = Color(0xFF0E1116),
    surface = Color(0xFF151A22),
    panelElevated = Color(0xFF1C232E),
    panelHighest = Color(0xFF252E3C),
    hairlineBorder = Color(0xFF2D3747),
    textPrimary = Color(0xFFF3F6FA),
    textSecondary = Color(0xFF93A1B5),
    textTertiary = Color(0xFF647287),
    radioEmerald = Color(0xFF10D088),
    radioEmeraldDim = Color(0xFF0B3B2A),
    privateCyan = Color(0xFF38BDF8),
    privateCyanDim = Color(0xFF0C3147),
    lcdAmber = Color(0xFFFFB454),
    dangerCoral = Color(0xFFFF5C5C)
)

// FenixTalk Light Palette — Clean Warm Slate + Phoenix Orange + High-Contrast Accents
val LightFenixPalette = FenixColorPalette(
    bg = Color(0xFFF2F5F9),
    surface = Color(0xFFFFFFFF),
    panelElevated = Color(0xFFE9EEF5),
    panelHighest = Color(0xFFDDE5EF),
    hairlineBorder = Color(0xFFCBD5E1),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textTertiary = Color(0xFF64748B),
    radioEmerald = Color(0xFF059669),
    radioEmeraldDim = Color(0xFFD1FAE5),
    privateCyan = Color(0xFF0284C7),
    privateCyanDim = Color(0xFFE0F2FE),
    lcdAmber = Color(0xFFC2410C),
    dangerCoral = Color(0xFFDC2626)
)

val LocalFenixColors = staticCompositionLocalOf { DarkFenixPalette }

// Constant brand accents
val SignalAmber = Color(0xFFFF6B2C)
val SignalAmberLight = Color(0xFFFF925C)
val SignalAmberDeep = Color(0xFFD94A12)
val SignalLiveRed = Color(0xFFFF3B30)

// Dynamic theme-aware tokens backed by LocalFenixColors
val ObsidianBg: Color
    @Composable @ReadOnlyComposable get() = LocalFenixColors.current.bg
val AnodizedSurface: Color
    @Composable @ReadOnlyComposable get() = LocalFenixColors.current.surface
val PanelElevated: Color
    @Composable @ReadOnlyComposable get() = LocalFenixColors.current.panelElevated
val PanelHighest: Color
    @Composable @ReadOnlyComposable get() = LocalFenixColors.current.panelHighest
val HairlineBorder: Color
    @Composable @ReadOnlyComposable get() = LocalFenixColors.current.hairlineBorder
val RadioEmerald: Color
    @Composable @ReadOnlyComposable get() = LocalFenixColors.current.radioEmerald
val RadioEmeraldDim: Color
    @Composable @ReadOnlyComposable get() = LocalFenixColors.current.radioEmeraldDim
val PrivateCyan: Color
    @Composable @ReadOnlyComposable get() = LocalFenixColors.current.privateCyan
val PrivateCyanDim: Color
    @Composable @ReadOnlyComposable get() = LocalFenixColors.current.privateCyanDim
val TextPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalFenixColors.current.textPrimary
val TextSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalFenixColors.current.textSecondary
val TextTertiary: Color
    @Composable @ReadOnlyComposable get() = LocalFenixColors.current.textTertiary
val LcdAmber: Color
    @Composable @ReadOnlyComposable get() = LocalFenixColors.current.lcdAmber
val DangerCoral: Color
    @Composable @ReadOnlyComposable get() = LocalFenixColors.current.dangerCoral
