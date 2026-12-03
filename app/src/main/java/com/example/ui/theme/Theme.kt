package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LimaDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = VoidBlack,
    primaryContainer = HoloPanelElevated,
    onPrimaryContainer = NeonCyan,
    secondary = NeonPurple,
    onSecondary = StarlightWhite,
    secondaryContainer = HoloPanel,
    onSecondaryContainer = SoftIce,
    tertiary = NeonPink,
    onTertiary = StarlightWhite,
    tertiaryContainer = HoloPanelElevated,
    onTertiaryContainer = NeonPink,
    background = VoidBlack,
    onBackground = StarlightWhite,
    surface = DeepSpace,
    onSurface = StarlightWhite,
    surfaceVariant = HoloPanel,
    onSurfaceVariant = SoftIce,
    outline = HoloBorder,
    outlineVariant = ElectricBlue.copy(alpha = 0.35f),
    error = EmergencyRed,
    onError = StarlightWhite
)

val LimaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LimaAiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LimaDarkColorScheme,
        typography = LimaTypography,
        shapes = LimaShapes,
        content = content
    )
}
