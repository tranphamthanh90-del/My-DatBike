package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DatBikeDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnElectricCyan,
    primaryContainer = DeepTealContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = ElectricCyanDim,
    onSecondary = OnElectricCyan,
    secondaryContainer = SurfaceCardElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldSignal,
    onTertiary = OnElectricCyan,
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCardElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = SurfaceCard,
    surfaceContainer = SurfaceCardElevated,
    surfaceContainerHigh = SurfacePill,
    surfaceContainerHighest = TrackBackground,
    outline = CardBorder,
    outlineVariant = TrackBackground,
    error = CrimsonAlert,
    onError = TextPrimary,
)

val DatBikeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DatBikeTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DatBikeDarkColorScheme,
        typography = DatBikeTypography,
        shapes = DatBikeShapes,
        content = content,
    )
}
