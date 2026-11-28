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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.ThemeMode

private val SanctuaryDarkColorScheme = darkColorScheme(
    primary = BrassGold,
    onPrimary = BrassGoldDark,
    primaryContainer = BrassGoldContainer,
    onPrimaryContainer = BrassGoldBright,
    secondary = MistJade,
    onSecondary = MistJadeDeep,
    secondaryContainer = MistJadeDeep,
    onSecondaryContainer = MistJade,
    tertiary = TwilightLavender,
    onTertiary = TwilightLavenderDeep,
    tertiaryContainer = TwilightLavenderDeep,
    onTertiaryContainer = TwilightLavender,
    background = SanctuaryVoid,
    onBackground = WarmIvory,
    surface = SanctuarySurface,
    onSurface = WarmIvory,
    surfaceVariant = SanctuarySurfaceContainer,
    onSurfaceVariant = MutedMist,
    surfaceContainerLowest = SanctuaryVoid,
    surfaceContainerLow = SanctuarySurface,
    surfaceContainer = SanctuarySurfaceContainer,
    surfaceContainerHigh = SanctuarySurfaceHigh,
    surfaceContainerHighest = Color(0xFF2B3A4A),
    outline = SanctuaryBorder,
    outlineVariant = Color(0xFF212E3A),
    error = SoftCoralError,
    onError = Color(0xFF3A1210),
)

private val MorningWashiLightColorScheme = lightColorScheme(
    primary = BronzePrimary,
    onPrimary = Color.White,
    primaryContainer = BronzeContainer,
    onPrimaryContainer = Color(0xFF3A2509),
    secondary = DeepZenJade,
    onSecondary = Color.White,
    secondaryContainer = DeepZenJadeContainer,
    onSecondaryContainer = Color(0xFF103831),
    tertiary = DeepTwilightPlum,
    onTertiary = Color.White,
    tertiaryContainer = DeepTwilightPlumContainer,
    onTertiaryContainer = Color(0xFF291D42),
    background = WashiPaper,
    onBackground = SumiInk,
    surface = WashiPaper,
    onSurface = SumiInk,
    surfaceVariant = WashiSurface,
    onSurfaceVariant = WarmSlate,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = WashiCard,
    surfaceContainer = WashiSurface,
    surfaceContainerHigh = WashiSurfaceHigh,
    surfaceContainerHighest = Color(0xFFDCD3BE),
    outline = WashiBorder,
    outlineVariant = Color(0xFFE5DCCB),
    error = ClayError,
    onError = Color.White,
)

val SanctuaryShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

val LocalIsDarkSanctuary = staticCompositionLocalOf { true }

@Composable
fun DykhanieTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val colorScheme = if (useDark) SanctuaryDarkColorScheme else MorningWashiLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDark
                    isAppearanceLightNavigationBars = !useDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalIsDarkSanctuary provides useDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = SanctuaryShapes,
            content = content,
        )
    }
}
