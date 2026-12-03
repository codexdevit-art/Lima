package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.example.model.AssistantMood
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.LimaThemeColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun VoiceWaveformBar(
    mood: AssistantMood,
    amplitude: Float,
    modifier: Modifier = Modifier
) {
    val palette = LimaThemeColors.current
    val smoothAmp by animateFloatAsState(
        targetValue = amplitude.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "wave_amp"
    )
    val transition = rememberInfiniteTransition(label = "waveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        val barCount = 36
        val spacing = size.width / barCount
        val barWidth = (spacing * 0.54f).coerceAtLeast(3f)
        val centerY = size.height * 0.5f
        val maxHalfHeight = size.height * 0.45f

        val energy = when (mood) {
            AssistantMood.LISTENING -> (0.35f + smoothAmp * 0.65f).coerceIn(0.25f, 1f)
            AssistantMood.SPEAKING -> (0.4f + smoothAmp * 0.6f).coerceIn(0.3f, 1f)
            AssistantMood.THINKING -> 0.42f
            AssistantMood.EMERGENCY_STOPPED -> 0.08f
            AssistantMood.IDLE -> 0.16f
        }

        val brush = when (mood) {
            AssistantMood.EMERGENCY_STOPPED -> Brush.horizontalGradient(listOf(EmergencyRed, EmergencyRed))
            AssistantMood.SPEAKING -> Brush.horizontalGradient(listOf(palette.secondaryGlow, palette.tertiaryAccent, palette.primaryGlow))
            AssistantMood.LISTENING -> Brush.horizontalGradient(listOf(palette.primaryGlow, palette.electricAccent, palette.tertiaryAccent))
            AssistantMood.THINKING -> Brush.horizontalGradient(listOf(palette.electricAccent, palette.secondaryGlow, palette.primaryGlow))
            AssistantMood.IDLE -> Brush.horizontalGradient(listOf(palette.electricAccent.copy(alpha = 0.6f), palette.primaryGlow.copy(alpha = 0.6f)))
        }

        for (i in 0 until barCount) {
            val norm = i.toFloat() / (barCount - 1)
            val envelope = sin(norm * PI.toFloat()).coerceAtLeast(0.15f)
            val wave1 = abs(sin(phase + norm * 7.5f))
            val wave2 = abs(sin(-phase * 1.4f + norm * 12f))
            val hRatio = (0.14f + energy * envelope * (0.55f * wave1 + 0.45f * wave2))
                .coerceIn(0.1f, 1f)
            val halfH = maxHalfHeight * hRatio
            val x = i * spacing + (spacing - barWidth) * 0.5f

            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, centerY - halfH),
                size = Size(barWidth, halfH * 2f),
                cornerRadius = CornerRadius(barWidth * 0.5f, barWidth * 0.5f)
            )
        }
    }
}
