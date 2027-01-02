package com.biek.cycling.ui.theme

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private val DapChieuTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun DapChieuTheme(
    themeMode: String = "light",
    paletteId: String = "sunset",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        "dark" -> true
        "system" -> systemDark
        else -> false
    }

    AppThemeState.apply(dark = useDark, paletteId = paletteId)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.setBackgroundDrawable(ColorDrawable(if (useDark) 0xFF0E1014.toInt() else 0xFFF4F3EF.toInt()))
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = RevoOrange,
            onPrimary = CardWhite,
            secondary = RevoOrangeBright,
            onSecondary = CardWhite,
            tertiary = RevoOrange,
            onTertiary = CardWhite,
            background = SurfaceCream,
            onBackground = InkBlack,
            surface = CardSurface,
            onSurface = InkBlack,
            surfaceVariant = SurfaceSubtle,
            onSurfaceVariant = InkMuted,
            outline = DividerSoft,
            error = SafetyRed,
            onError = CardWhite
        )
    } else {
        lightColorScheme(
            primary = RevoOrange,
            onPrimary = CardWhite,
            secondary = RevoOrangeBright,
            onSecondary = CardWhite,
            tertiary = RevoOrange,
            onTertiary = CardWhite,
            background = SurfaceCream,
            onBackground = InkBlack,
            surface = CardSurface,
            onSurface = InkBlack,
            surfaceVariant = WarmSunMid,
            onSurfaceVariant = InkMuted,
            outline = DividerSoft,
            error = SafetyRed,
            onError = CardWhite
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DapChieuTypography,
        content = content
    )
}
