package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val OpticDarkColorScheme = darkColorScheme(
    primary = OpticPrimary,
    onPrimary = OpticOnPrimary,
    primaryContainer = OpticPrimaryContainer,
    onPrimaryContainer = OpticOnPrimaryContainer,
    secondary = OpticSecondary,
    onSecondary = OpticOnSecondary,
    secondaryContainer = OpticSecondaryContainer,
    onSecondaryContainer = OpticOnSecondaryContainer,
    tertiary = OpticTertiary,
    onTertiary = OpticOnTertiary,
    tertiaryContainer = OpticTertiaryContainer,
    onTertiaryContainer = OpticOnTertiaryContainer,
    error = OpticError,
    onError = OpticOnError,
    background = OpticBackground,
    onBackground = OpticOnBackground,
    surface = OpticSurface,
    onSurface = OpticOnSurface,
    onSurfaceVariant = OpticOnSurfaceVariant,
    surfaceContainerLowest = OpticSurfaceContainerLowest,
    surfaceContainerLow = OpticSurfaceContainerLow,
    surfaceContainer = OpticSurfaceContainer,
    surfaceContainerHigh = OpticSurfaceContainerHigh,
    surfaceContainerHighest = OpticSurfaceContainerHighest,
    outline = OpticOutline,
    outlineVariant = OpticOutlineVariant,
    scrim = OpticScrim,
)

val OpticShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun OpticCameraTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = OpticDarkColorScheme,
        typography = OpticTypography,
        shapes = OpticShapes,
        content = content,
    )
}
