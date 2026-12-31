package com.biek.cycling.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

data class AccentPalette(
    val id: String,
    val label: String,
    val primary: Color,
    val bright: Color,
    val softLight: Color,
    val softDark: Color
)

val AppColorPalettes: List<AccentPalette> = listOf(
    AccentPalette(
        id = "sunset",
        label = "Cam Hoàng Hôn",
        primary = Color(0xFFF15A1C),
        bright = Color(0xFFFF6B2B),
        softLight = Color(0xFFFFEDE5),
        softDark = Color(0xFF331D14)
    ),
    AccentPalette(
        id = "ocean",
        label = "Xanh Đại Dương",
        primary = Color(0xFF0EA5E9),
        bright = Color(0xFF38BDF8),
        softLight = Color(0xFFE0F2FE),
        softDark = Color(0xFF102A3A)
    ),
    AccentPalette(
        id = "emerald",
        label = "Xanh Rừng Chiều",
        primary = Color(0xFF10B981),
        bright = Color(0xFF34D399),
        softLight = Color(0xFFD1FAE5),
        softDark = Color(0xFF102E24)
    ),
    AccentPalette(
        id = "violet",
        label = "Tím Năng Lượng",
        primary = Color(0xFF8B5CF6),
        bright = Color(0xFFA78BFA),
        softLight = Color(0xFFEDE9FE),
        softDark = Color(0xFF251B3D)
    ),
    AccentPalette(
        id = "crimson",
        label = "Đỏ Đua Xe",
        primary = Color(0xFFE11D48),
        bright = Color(0xFFFB7185),
        softLight = Color(0xFFFFE4E6),
        softDark = Color(0xFF381620)
    )
)

fun findPalette(id: String): AccentPalette =
    AppColorPalettes.firstOrNull { it.id == id } ?: AppColorPalettes.first()

/**
 * Live Compose-observable theme state so switching Dark Mode or Color Palette
 * updates every screen instantaneously at 120fps with zero boilerplate.
 */
object AppThemeState {
    var isDark by mutableStateOf(false)
    var palette by mutableStateOf(AppColorPalettes.first())

    fun apply(dark: Boolean, paletteId: String) {
        isDark = dark
        palette = findPalette(paletteId)
    }
}

// Dynamic Accent Colors (updates live with selected palette & Dark Mode)
val RevoOrange: Color get() = AppThemeState.palette.primary
val RevoOrangeBright: Color get() = AppThemeState.palette.bright
val RevoOrangeSoft: Color get() = if (AppThemeState.isDark) AppThemeState.palette.softDark else AppThemeState.palette.softLight

// Dynamic Surface & Card Colors
val WarmSunTop: Color get() = if (AppThemeState.isDark) Color(0xFF0E1014) else Color(0xFFF6F2EC)
val WarmSunMid: Color get() = if (AppThemeState.isDark) Color(0xFF0E1014) else Color(0xFFF4F3EF)
val SurfaceCream: Color get() = if (AppThemeState.isDark) Color(0xFF0E1014) else Color(0xFFF4F3EF)
val SurfaceSubtle: Color get() = if (AppThemeState.isDark) Color(0xFF22252F) else Color(0xFFECEAE4)
val CardSurface: Color get() = if (AppThemeState.isDark) Color(0xFF191B22) else Color(0xFFFFFFFF)

// Pure white kept constant for crisp white text/icons on solid colored buttons
val CardWhite = Color(0xFFFFFFFF)

// Primary & Secondary Ink
val InkBlack: Color get() = if (AppThemeState.isDark) Color(0xFFF5F6F8) else Color(0xFF141518)
val InkDark: Color get() = if (AppThemeState.isDark) Color(0xFFD5D8E0) else Color(0xFF2B2E35)
val InkMuted: Color get() = if (AppThemeState.isDark) Color(0xFF8E93A2) else Color(0xFF7E818A)
val DividerSoft: Color get() = if (AppThemeState.isDark) Color(0xFF2A2E39) else Color(0xFFE6E4DE)

// Supporting accents
val SkyPill: Color get() = RevoOrange
val SkyPillSoft: Color get() = RevoOrangeSoft
val SkyRouteCore: Color get() = RevoOrange
val SkyRouteGlow: Color get() = RevoOrangeBright.copy(alpha = 0.33f)

val SunYellow: Color get() = RevoOrange
val SunYellowSoft: Color get() = RevoOrangeSoft

val LimeGreen = Color(0xFFCBF08B)
val LimeGreenSoft: Color get() = if (AppThemeState.isDark) Color(0xFF1E2D1A) else Color(0xFFEBF8D5)
val BikeFrameSage = Color(0xFF9AB87A)

// Safety SOS accents
val SafetyRed = Color(0xFFE53935)
val SafetyRedSoft: Color get() = if (AppThemeState.isDark) Color(0xFF35191A) else Color(0xFFFFE6E6)
