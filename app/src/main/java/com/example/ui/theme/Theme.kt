package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val BroadcastDarkColorScheme = darkColorScheme(
    primary = TvAccent,
    onPrimary = Color(0xFF021A0E),
    primaryContainer = TvAccentContainer,
    onPrimaryContainer = TvAccent,
    secondary = TvBlue,
    onSecondary = Color.White,
    secondaryContainer = TvBlueContainer,
    onSecondaryContainer = Color(0xFF93C5FD),
    tertiary = TvWarningAmber,
    onTertiary = Color(0xFF1E1302),
    background = TvBg,
    onBackground = TvTextPrimary,
    surface = TvSurface,
    onSurface = TvTextPrimary,
    surfaceVariant = TvCard,
    onSurfaceVariant = TvTextSecondary,
    surfaceContainerLowest = TvBg,
    surfaceContainerLow = TvSurface,
    surfaceContainer = TvCard,
    surfaceContainerHigh = TvCardElevated,
    surfaceContainerHighest = TvHover,
    outline = TvBorder,
    outlineVariant = Color(0xFF1B2333),
    error = TvLiveRed,
    onError = Color.White
)

private val BroadcastShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun BrasilTvTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = BroadcastDarkColorScheme,
        typography = AppTypography,
        shapes = BroadcastShapes,
        content = content
    )
}
