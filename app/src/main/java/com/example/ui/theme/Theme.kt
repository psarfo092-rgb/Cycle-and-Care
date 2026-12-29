package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = RosePrimary,
    onPrimary = RoseOnPrimary,
    primaryContainer = RoseContainer,
    onPrimaryContainer = RoseOnContainer,
    secondary = LavenderSecondary,
    onSecondary = LavenderOnSecondary,
    secondaryContainer = LavenderContainer,
    onSecondaryContainer = LavenderOnContainer,
    tertiary = SageTertiary,
    onTertiary = SageOnTertiary,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = SageOnContainer,
    background = PearlBackground,
    onBackground = PlumOnSurface,
    surface = PearlSurface,
    onSurface = PlumOnSurface,
    surfaceVariant = PearlSurfaceHigh,
    onSurfaceVariant = PlumOnSurfaceVariant,
    surfaceContainerLowest = PearlSurface,
    surfaceContainerLow = PearlSurfaceLow,
    surfaceContainer = PearlSurfaceHigh,
    surfaceContainerHigh = PearlSurfaceHighest,
    outline = PlumOutline,
    outlineVariant = PlumOutlineVariant,
    error = DeepBerryError,
    errorContainer = DeepBerryErrorContainer,
    onErrorContainer = DeepBerryOnErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = RosePrimaryDark,
    onPrimary = RoseOnPrimaryDark,
    primaryContainer = RoseContainerDark,
    onPrimaryContainer = RoseOnContainerDark,
    secondary = LavenderSecondaryDark,
    onSecondary = LavenderOnSecondaryDark,
    secondaryContainer = LavenderContainerDark,
    onSecondaryContainer = LavenderOnContainerDark,
    tertiary = SageTertiaryDark,
    onTertiary = SageOnTertiaryDark,
    tertiaryContainer = SageContainerDark,
    onTertiaryContainer = SageOnContainerDark,
    background = MidnightPlumBackground,
    onBackground = MidnightOnSurface,
    surface = MidnightPlumSurface,
    onSurface = MidnightOnSurface,
    surfaceVariant = MidnightPlumSurfaceHigh,
    onSurfaceVariant = MidnightOnSurfaceVariant,
    surfaceContainerLowest = MidnightPlumBackground,
    surfaceContainerLow = MidnightPlumSurfaceLow,
    surfaceContainer = MidnightPlumSurface,
    surfaceContainerHigh = MidnightPlumSurfaceHigh,
    surfaceContainerHighest = MidnightPlumSurfaceHighest,
    outline = MidnightOutline,
    outlineVariant = MidnightOutlineVariant,
    error = RosePrimaryDark,
    errorContainer = RoseContainerDark,
    onErrorContainer = RoseOnContainerDark
)

val CycleCareShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun CycleCareTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CycleCareTypography,
        shapes = CycleCareShapes,
        content = content
    )
}
