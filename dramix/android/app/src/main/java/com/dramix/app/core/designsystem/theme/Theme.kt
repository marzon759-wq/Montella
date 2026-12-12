package com.dramix.app.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private val DramixColorScheme = darkColorScheme(
    primary = DramixColors.Accent,
    onPrimary = DramixColors.TextPrimary,
    primaryContainer = DramixColors.AccentDeep,
    onPrimaryContainer = DramixColors.TextPrimary,
    secondary = DramixColors.Gold,
    onSecondary = DramixColors.Black,
    background = DramixColors.Black,
    onBackground = DramixColors.TextPrimary,
    surface = DramixColors.Surface,
    onSurface = DramixColors.TextPrimary,
    surfaceVariant = DramixColors.SurfaceHigh,
    onSurfaceVariant = DramixColors.TextSecondary,
    surfaceContainer = DramixColors.Surface,
    surfaceContainerHigh = DramixColors.SurfaceHigh,
    surfaceContainerHighest = DramixColors.SurfaceHighest,
    surfaceContainerLow = DramixColors.Surface,
    outline = DramixColors.Outline,
    outlineVariant = DramixColors.Outline,
    error = DramixColors.Error,
    scrim = DramixColors.Scrim,
)

private val DramixShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DramixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DramixColorScheme,
        typography = DramixTypography,
        shapes = DramixShapes,
    ) {
        // Text and icons outside a Surface/Scaffold default to light, never black.
        CompositionLocalProvider(LocalContentColor provides DramixColors.TextPrimary, content = content)
    }
}
