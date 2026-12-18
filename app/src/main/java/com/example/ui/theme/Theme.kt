package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ApogeeDarkColorScheme = darkColorScheme(
    primary = InternationalOrange,
    onPrimary = ApolloBone,
    primaryContainer = InternationalOrangeDim,
    onPrimaryContainer = ApolloBone,
    secondary = TelemetryCyan,
    onSecondary = VoidSlateDeep,
    secondaryContainer = TelemetryCyanDim,
    onSecondaryContainer = TelemetryCyan,
    tertiary = NominalMint,
    onTertiary = VoidSlateDeep,
    tertiaryContainer = NominalMintDim,
    onTertiaryContainer = NominalMint,
    background = VoidSlate,
    onBackground = ApolloBone,
    surface = PanelCharcoal,
    onSurface = ApolloBone,
    surfaceVariant = PanelElevated,
    onSurfaceVariant = MutedTelemetry,
    outline = PanelOutline,
    outlineVariant = HairlineSlate,
    error = CriticalCoral,
    onError = VoidSlateDeep,
    errorContainer = CriticalCoralDim,
    onErrorContainer = CriticalCoral
)

val ApogeeShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ApogeeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ApogeeDarkColorScheme,
        typography = ApogeeTypography,
        shapes = ApogeeShapes,
        content = content
    )
}
