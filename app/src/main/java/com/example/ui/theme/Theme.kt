package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val BlueprintColorScheme = darkColorScheme(
    primary = BpLineCyan,
    onPrimary = BpNavyDeep,
    primaryContainer = BpNavySurfaceHigh,
    onPrimaryContainer = BpInkIce,
    secondary = BpStatusOk,
    onSecondary = BpNavyDeep,
    secondaryContainer = BpNavySurface,
    onSecondaryContainer = BpInkIce,
    tertiary = BpStatusWarn,
    background = BpNavyBg,
    onBackground = BpInkIce,
    surface = BpNavySurface,
    onSurface = BpInkIce,
    surfaceVariant = BpNavySurfaceHigh,
    onSurfaceVariant = BpMutedBlue,
    outline = BpLineCyan,
    outlineVariant = BpLineSoft,
    error = BpStatusError,
)

private val BlueprintShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

@Composable
fun BlueprintWidgetLabTheme(content: @Composable () -> Unit) {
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
        colorScheme = BlueprintColorScheme,
        typography = BlueprintTypography,
        shapes = BlueprintShapes,
        content = content,
    )
}
