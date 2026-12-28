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

private val NexDarkColorScheme = darkColorScheme(
    primary = NexPrimary,
    onPrimary = Color.White,
    primaryContainer = NexPrimaryContainer,
    onPrimaryContainer = NexPrimaryBright,
    secondary = NexCyan,
    onSecondary = NexBackground,
    secondaryContainer = NexSurfaceElevated,
    onSecondaryContainer = NexWhite,
    tertiary = NexPrimaryBright,
    onTertiary = NexBackground,
    background = NexBackground,
    onBackground = NexWhite,
    surface = NexSurface,
    onSurface = NexWhite,
    surfaceVariant = NexSurfaceCard,
    onSurfaceVariant = NexTextSecondary,
    surfaceContainerLowest = NexBackground,
    surfaceContainerLow = NexSurface,
    surfaceContainer = NexSurfaceCard,
    surfaceContainerHigh = NexSurfaceElevated,
    surfaceContainerHighest = Color(0xFF1F3257),
    outline = NexSurfaceBorder,
    outlineVariant = Color(0xFF182845),
    error = NexError,
    onError = Color.White,
    errorContainer = NexErrorContainer,
    onErrorContainer = Color(0xFFFFB4BE),
)

private val NexShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun NexAiTheme(
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = NexDarkColorScheme,
        typography = NexTypography,
        shapes = NexShapes,
        content = content,
    )
}
