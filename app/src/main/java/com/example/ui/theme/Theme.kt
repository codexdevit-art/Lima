package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.LimaThemePreset

@Immutable
data class LimaPalette(
    val voidBg: Color,
    val deepSurface: Color,
    val panelBg: Color,
    val panelElevated: Color,
    val border: Color,
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val tertiaryAccent: Color,
    val electricAccent: Color,
    val successGlow: Color
)

fun paletteForPreset(preset: LimaThemePreset): LimaPalette = when (preset) {
    LimaThemePreset.JARVIS_CYAN -> LimaPalette(
        voidBg = Color(0xFF040714),
        deepSurface = Color(0xFF080E24),
        panelBg = Color(0xFF0E1636),
        panelElevated = Color(0xFF15204B),
        border = Color(0xFF253778),
        primaryGlow = Color(0xFF00F0FF),
        secondaryGlow = Color(0xFF9D4EDD),
        tertiaryAccent = Color(0xFFFF2E93),
        electricAccent = Color(0xFF2D7BFF),
        successGlow = Color(0xFF00FFA3)
    )
    LimaThemePreset.CYBER_ROSE -> LimaPalette(
        voidBg = Color(0xFF0A0412),
        deepSurface = Color(0xFF130820),
        panelBg = Color(0xFF1C0E30),
        panelElevated = Color(0xFF291445),
        border = Color(0xFF562578),
        primaryGlow = Color(0xFFFF2E93),
        secondaryGlow = Color(0xFFC77DFF),
        tertiaryAccent = Color(0xFF00E5FF),
        electricAccent = Color(0xFFFF6EC7),
        successGlow = Color(0xFF00FFA3)
    )
    LimaThemePreset.QUANTUM_EMERALD -> LimaPalette(
        voidBg = Color(0xFF030F0C),
        deepSurface = Color(0xFF061914),
        panelBg = Color(0xFF0B2620),
        panelElevated = Color(0xFF11372E),
        border = Color(0xFF1E5C4D),
        primaryGlow = Color(0xFF00FFA3),
        secondaryGlow = Color(0xFF00D2FF),
        tertiaryAccent = Color(0xFF69F0AE),
        electricAccent = Color(0xFF00BFA5),
        successGlow = Color(0xFF64FFDA)
    )
    LimaThemePreset.STARK_MARK -> LimaPalette(
        voidBg = Color(0xFF100608),
        deepSurface = Color(0xFF1A0B0E),
        panelBg = Color(0xFF281216),
        panelElevated = Color(0xFF381920),
        border = Color(0xFF6B2D38),
        primaryGlow = Color(0xFFFFD166),
        secondaryGlow = Color(0xFFFF9F1C),
        tertiaryAccent = Color(0xFFFF3B5C),
        electricAccent = Color(0xFFFF6B35),
        successGlow = Color(0xFF00FFA3)
    )
    LimaThemePreset.SOLARIS_VIOLET -> LimaPalette(
        voidBg = Color(0xFF060516),
        deepSurface = Color(0xFF0D0B28),
        panelBg = Color(0xFF16133D),
        panelElevated = Color(0xFF201C57),
        border = Color(0xFF3F3794),
        primaryGlow = Color(0xFFB388FF),
        secondaryGlow = Color(0xFF536DFE),
        tertiaryAccent = Color(0xFFFF6EC7),
        electricAccent = Color(0xFF00E5FF),
        successGlow = Color(0xFF00FFA3)
    )
}

val LocalLimaPalette = staticCompositionLocalOf {
    paletteForPreset(LimaThemePreset.JARVIS_CYAN)
}

object LimaThemeColors {
    val current: LimaPalette
        @Composable
        get() = LocalLimaPalette.current
}

val LimaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LimaAiTheme(
    themePreset: LimaThemePreset = LimaThemePreset.JARVIS_CYAN,
    content: @Composable () -> Unit
) {
    val target = paletteForPreset(themePreset)
    val animSpec = tween<Color>(durationMillis = 520)

    val voidBg by animateColorAsState(target.voidBg, animSpec, label = "voidBg")
    val deepSurface by animateColorAsState(target.deepSurface, animSpec, label = "deepSurface")
    val panelBg by animateColorAsState(target.panelBg, animSpec, label = "panelBg")
    val panelElevated by animateColorAsState(target.panelElevated, animSpec, label = "panelElevated")
    val border by animateColorAsState(target.border, animSpec, label = "border")
    val primaryGlow by animateColorAsState(target.primaryGlow, animSpec, label = "primaryGlow")
    val secondaryGlow by animateColorAsState(target.secondaryGlow, animSpec, label = "secondaryGlow")
    val tertiaryAccent by animateColorAsState(target.tertiaryAccent, animSpec, label = "tertiaryAccent")
    val electricAccent by animateColorAsState(target.electricAccent, animSpec, label = "electricAccent")
    val successGlow by animateColorAsState(target.successGlow, animSpec, label = "successGlow")

    val animatedPalette = LimaPalette(
        voidBg = voidBg,
        deepSurface = deepSurface,
        panelBg = panelBg,
        panelElevated = panelElevated,
        border = border,
        primaryGlow = primaryGlow,
        secondaryGlow = secondaryGlow,
        tertiaryAccent = tertiaryAccent,
        electricAccent = electricAccent,
        successGlow = successGlow
    )

    val colorScheme = darkColorScheme(
        primary = primaryGlow,
        onPrimary = voidBg,
        primaryContainer = panelElevated,
        onPrimaryContainer = primaryGlow,
        secondary = secondaryGlow,
        onSecondary = StarlightWhite,
        secondaryContainer = panelBg,
        onSecondaryContainer = SoftIce,
        tertiary = tertiaryAccent,
        onTertiary = StarlightWhite,
        tertiaryContainer = panelElevated,
        onTertiaryContainer = tertiaryAccent,
        background = voidBg,
        onBackground = StarlightWhite,
        surface = deepSurface,
        onSurface = StarlightWhite,
        surfaceVariant = panelBg,
        onSurfaceVariant = SoftIce,
        outline = border,
        outlineVariant = electricAccent.copy(alpha = 0.35f),
        error = EmergencyRed,
        onError = StarlightWhite
    )

    CompositionLocalProvider(LocalLimaPalette provides animatedPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LimaTypography,
            shapes = LimaShapes,
            content = content
        )
    }
}
