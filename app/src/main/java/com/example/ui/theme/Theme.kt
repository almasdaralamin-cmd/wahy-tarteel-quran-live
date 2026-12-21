package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DayColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = GoldAccent,
    onSecondary = Color.White,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = InkDark,
    background = ParchmentBg,
    onBackground = InkDark,
    surface = ParchmentSurface,
    onSurface = InkDark,
    surfaceVariant = ParchmentElevated,
    onSurfaceVariant = InkMuted,
    outline = ParchmentBorder,
    outlineVariant = ParchmentBorder,
    error = MistakeRed,
    onError = Color.White
)

private val NightColorScheme = darkColorScheme(
    primary = NightEmeraldPrimary,
    onPrimary = NightBg,
    primaryContainer = NightEmeraldContainer,
    onPrimaryContainer = NightEmeraldOnContainer,
    secondary = NightGoldAccent,
    onSecondary = NightBg,
    secondaryContainer = NightGoldSoft,
    onSecondaryContainer = NightInk,
    background = NightBg,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightElevated,
    onSurfaceVariant = NightInkMuted,
    outline = NightBorder,
    outlineVariant = NightBorder,
    error = Color(0xFFEF6F61),
    onError = NightBg
)

val LocalTajweedColors = staticCompositionLocalOf { DayTajweedColors }

val WahyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object WahyThemeExtras {
    val tajweed: TajweedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalTajweedColors.current
}

@Composable
fun WahyTarteelTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) NightColorScheme else DayColorScheme
    val tajweedColors = if (darkTheme) NightTajweedColors else DayTajweedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalTajweedColors provides tajweedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WahyTypography,
            shapes = WahyShapes,
            content = content
        )
    }
}
