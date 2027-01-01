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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val CoapLightColorScheme = lightColorScheme(
    primary = CoapTeal,
    onPrimary = Color.White,
    primaryContainer = CoapTealSoft,
    onPrimaryContainer = CoapTealDeep,
    secondary = CoapEmerald,
    onSecondary = Color.White,
    secondaryContainer = CoapEmeraldSoft,
    onSecondaryContainer = CoapEmeraldDeep,
    tertiary = CoapGold,
    onTertiary = CoapNavyDeep,
    tertiaryContainer = CoapGoldSoft,
    onTertiaryContainer = CoapGoldDeep,
    background = IvoryBackground,
    onBackground = InkPrimary,
    surface = IvorySurface,
    onSurface = InkPrimary,
    surfaceVariant = IvorySurfaceLow,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = IvorySurfaceLow,
    surfaceContainer = Color(0xFFECEAE3),
    surfaceContainerHigh = IvorySurfaceHigh,
    surfaceContainerHighest = Color(0xFFE1DDD4),
    outline = IvoryOutline,
    outlineVariant = IvoryOutlineVariant,
    error = CoapError,
    onError = Color.White,
    errorContainer = CoapErrorLight,
    onErrorContainer = Color(0xFF69120D),
)

private val CoapDarkColorScheme = darkColorScheme(
    primary = CoapTealBright,
    onPrimary = CoapNavyDeep,
    primaryContainer = Color(0xFF103F43),
    onPrimaryContainer = Color(0xFFB7ECEE),
    secondary = CoapEmeraldBright,
    onSecondary = CoapNavyDeep,
    secondaryContainer = Color(0xFF133E2F),
    onSecondaryContainer = Color(0xFFC0F0DC),
    tertiary = CoapGoldBright,
    onTertiary = CoapNavyDeep,
    tertiaryContainer = Color(0xFF3E3010),
    onTertiaryContainer = Color(0xFFFBE5A8),
    background = CoapNavyDeep,
    onBackground = DarkInkPrimary,
    surface = CoapNavySurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = CoapNavyElevated,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLowest = Color(0xFF050E19),
    surfaceContainerLow = Color(0xFF0B1A2B),
    surfaceContainer = CoapNavySurface,
    surfaceContainerHigh = CoapNavyElevated,
    surfaceContainerHighest = Color(0xFF1E3757),
    outline = CoapNavyOutline,
    outlineVariant = Color(0xFF1A314C),
    error = CoapErrorDark,
    onError = Color(0xFF601410),
    errorContainer = CoapErrorContainerDark,
    onErrorContainer = CoapErrorLight,
)

val CoapShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CoapTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isRtl: Boolean = false,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) CoapDarkColorScheme else CoapLightColorScheme
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildCoapTypography(fontScale = fontScale, isArabic = isRtl),
            shapes = CoapShapes,
            content = content,
        )
    }
}
