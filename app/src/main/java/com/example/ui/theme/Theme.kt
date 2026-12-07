package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val AdatyLightColorScheme = lightColorScheme(
    primary = AmberGoldPrimary,
    onPrimary = EspressoInk,
    primaryContainer = HoneySoftContainer,
    onPrimaryContainer = EspressoInk,
    secondary = AmberGoldDeep,
    onSecondary = Color.White,
    secondaryContainer = HoneyGlowLight,
    onSecondaryContainer = EspressoInk,
    tertiary = OliveSuccess,
    onTertiary = Color.White,
    tertiaryContainer = OliveSuccessContainer,
    onTertiaryContainer = EspressoInk,
    background = ButtercreamBg,
    onBackground = EspressoInk,
    surface = PureCardWhite,
    onSurface = EspressoInk,
    surfaceVariant = ButtercreamSoft,
    onSurfaceVariant = BronzeMuted,
    outline = WarmOutline,
    outlineVariant = HoneyTrack,
)

private val AdatyDarkColorScheme = darkColorScheme(
    primary = SunlitGoldDark,
    onPrimary = DarkEspressoBg,
    primaryContainer = DarkAmberSurfaceElevated,
    onPrimaryContainer = WarmCreamText,
    secondary = AmberGoldPrimary,
    onSecondary = DarkEspressoBg,
    secondaryContainer = DarkGoldTrack,
    onSecondaryContainer = WarmCreamText,
    tertiary = Color(0xFF6FC288),
    onTertiary = DarkEspressoBg,
    tertiaryContainer = Color(0xFF1F3827),
    onTertiaryContainer = Color(0xFFCBEFD5),
    background = DarkEspressoBg,
    onBackground = WarmCreamText,
    surface = DarkAmberSurface,
    onSurface = WarmCreamText,
    surfaceVariant = DarkAmberSurfaceElevated,
    onSurfaceVariant = MutedSandText,
    outline = DarkOutline,
    outlineVariant = DarkGoldTrack,
)

private val AdatyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun AdatyTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) AdatyDarkColorScheme else AdatyLightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AdatyTypography,
            shapes = AdatyShapes,
        ) {
            ProvideTextStyle(value = AdatyTypography.bodyLarge, content = content)
        }
    }
}
