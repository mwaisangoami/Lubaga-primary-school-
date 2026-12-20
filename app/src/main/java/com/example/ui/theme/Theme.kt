package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val CampusLightColorScheme = lightColorScheme(
    primary = OxfordIndigo,
    onPrimary = Color.White,
    primaryContainer = OxfordContainerLight,
    onPrimaryContainer = OnOxfordContainerLight,
    secondary = EmeraldSage,
    onSecondary = Color.White,
    secondaryContainer = EmeraldSageSoft,
    onSecondaryContainer = OnEmeraldContainer,
    tertiary = TerracottaAmber,
    onTertiary = Color.White,
    tertiaryContainer = TerracottaAmberSoft,
    onTertiaryContainer = OnTerracottaContainer,
    background = IvoryBackground,
    onBackground = SlateInk,
    surface = ParchmentSurface,
    onSurface = SlateInk,
    surfaceVariant = ParchmentSurfaceAlt,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F4EE),
    surfaceContainer = ParchmentSurfaceAlt,
    surfaceContainerHigh = Color(0xFFECE7DD),
    surfaceContainerHighest = Color(0xFFE4DDD1),
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorSoft,
    onErrorContainer = Color(0xFF601410)
)

private val CampusDarkColorScheme = darkColorScheme(
    primary = SkyIndigoDark,
    onPrimary = OxfordIndigoDark,
    primaryContainer = DarkOxfordContainer,
    onPrimaryContainer = Color(0xFFD6E4FA),
    secondary = Color(0xFF6DD3BA),
    onSecondary = Color(0xFF00382C),
    secondaryContainer = Color(0xFF174A3F),
    onSecondaryContainer = Color(0xFFBEF2E4),
    tertiary = Color(0xFFFFB68B),
    onTertiary = Color(0xFF532200),
    tertiaryContainer = Color(0xFF6D3310),
    onTertiaryContainer = Color(0xFFFFDCC7),
    background = MidnightBackground,
    onBackground = DarkInk,
    surface = MidnightSurface,
    onSurface = DarkInk,
    surfaceVariant = MidnightSurfaceHigh,
    onSurfaceVariant = DarkMuted,
    surfaceContainerLowest = Color(0xFF0B111B),
    surfaceContainerLow = Color(0xFF131C2B),
    surfaceContainer = MidnightSurface,
    surfaceContainerHigh = MidnightSurfaceHigh,
    surfaceContainerHighest = Color(0xFF263651),
    outline = DarkOutline,
    outlineVariant = Color(0xFF223047),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

val CampusShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Composable
fun CampusHubTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) CampusDarkColorScheme else CampusLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CampusTypography,
        shapes = CampusShapes,
        content = content
    )
}
