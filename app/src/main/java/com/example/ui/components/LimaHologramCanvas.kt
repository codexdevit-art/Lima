package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.example.model.AssistantMood
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.MatrixGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.StarlightWhite
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private enum class BodyZone {
    HEAD,
    HAIR,
    CORE_REACTOR,
    TORSO,
    ARMS,
    LEGS
}

private data class RobotDot(
    val x: Float,
    val y: Float,
    val z: Float,
    val zone: BodyZone,
    val sizeScale: Float,
    val phase: Float,
    val colorMix: Float
)

private data class AmbientParticle(
    val angle: Float,
    val radiusFactor: Float,
    val yFraction: Float,
    val speed: Float,
    val size: Float,
    val colorIdx: Int
)

/**
 * Full-body 3D particle hologram of LIMA — a futuristic female humanoid AI constructed
 * from ~2,000+ glowing neon dots with breathing, facial expressions, blinking eyes,
 * sound-reactive core & waveform aura, and rotating JARVIS orbital rings.
 */
@Composable
fun LimaHologramCanvas(
    mood: AssistantMood,
    voiceAmplitude: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "lima_hologram")

    val continuousTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat() * 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "time"
    )

    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rotation"
    )

    val breathCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "breathing"
    )

    var userYawOffset by remember { mutableFloatStateOf(0f) }

    val robotDots = remember { generateFemaleHumanoidDotCloud() }
    val ambientParticles = remember { generateAmbientParticles(140) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    userYawOffset = (userYawOffset + dragAmount.x * 0.008f)
                        .coerceIn(-1.2f, 1.2f)
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val minDim = minOf(w, h)

        val breath = sin(breathCycle)
        val hoverY = sin(breathCycle * 0.5f) * (h * 0.008f)
        val reactiveBoost = when (mood) {
            AssistantMood.LISTENING -> 0.45f + voiceAmplitude * 0.7f
            AssistantMood.SPEAKING -> 0.35f + voiceAmplitude * 0.85f
            AssistantMood.THINKING -> 0.5f + 0.25f * sin(continuousTime * 4f)
            AssistantMood.EMERGENCY_STOPPED -> 0.1f
            AssistantMood.IDLE -> 0.15f
        }

        val primaryColor = when (mood) {
            AssistantMood.EMERGENCY_STOPPED -> EmergencyRed
            AssistantMood.LISTENING -> NeonCyan
            AssistantMood.SPEAKING -> NeonPink
            AssistantMood.THINKING -> NeonPurple
            AssistantMood.IDLE -> NeonCyan
        }

        // 1. Deep radial holographic atmosphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = 0.22f + reactiveBoost * 0.12f),
                    NeonPurple.copy(alpha = 0.12f),
                    ElectricBlue.copy(alpha = 0.05f),
                    Color.Transparent
                ),
                center = Offset(cx, cy * 0.92f),
                radius = minDim * 0.62f
            ),
            radius = minDim * 0.62f,
            center = Offset(cx, cy * 0.92f)
        )

        // 2. Holographic JARVIS circular HUD rings behind the humanoid
        drawJarvisHudRings(
            cx = cx,
            cy = cy * 0.94f,
            baseRadius = minDim * 0.41f,
            rotation = ringRotation,
            mood = mood,
            reactiveBoost = reactiveBoost
        )

        // 3. Hologram projector pedestal base beneath feet
        val pedestalY = h * 0.89f
        drawHologramPedestal(
            cx = cx,
            pedestalY = pedestalY,
            width = minDim * 0.52f,
            primaryColor = primaryColor,
            reactiveBoost = reactiveBoost,
            ringRotation = ringRotation
        )

        // 4. Floating ambient upward energy particles
        drawAmbientParticles(
            particles = ambientParticles,
            cx = cx,
            topY = h * 0.08f,
            bottomY = pedestalY,
            spreadWidth = minDim * 0.46f,
            time = continuousTime,
            mood = mood
        )

        // 5. 3D Projected Full-Body Humanoid Dot Cloud
        val bodyHeight = h * 0.77f
        val bodyCenterY = h * 0.495f + hoverY
        val autoYaw = sin(continuousTime * 0.35f) * 0.24f
        val yaw = autoYaw + userYawOffset
        val cosY = cos(yaw)
        val sinY = sin(yaw)
        val fov = 3.2f

        for (dot in robotDots) {
            // Apply subtle breathing expansion to torso & chest reactor
            var lx = dot.x
            var ly = dot.y
            var lz = dot.z

            when (dot.zone) {
                BodyZone.TORSO -> {
                    val chestFactor = ((0.15f - ly).coerceIn(0f, 0.3f)) * 3.3f
                    val expand = 1f + breath * 0.032f * chestFactor
                    lx *= expand
                    lz *= expand
                }
                BodyZone.CORE_REACTOR -> {
                    val pulse = 1f + breath * 0.06f + reactiveBoost * 0.14f
                    lx *= pulse
                    lz *= pulse
                }
                BodyZone.ARMS -> {
                    // Subtle alive sway
                    val armLift = breath * 0.008f
                    ly -= armLift
                }
                else -> {}
            }

            // 3D Y-axis rotation
            val rx = lx * cosY - lz * sinY
            val rz = lx * sinY + lz * cosY

            val perspective = fov / (fov - rz)
            val screenX = cx + rx * bodyHeight * 0.52f * perspective
            val screenY = bodyCenterY + ly * bodyHeight * perspective

            val baseDotColor = when {
                mood == AssistantMood.EMERGENCY_STOPPED -> {
                    if (dot.zone == BodyZone.CORE_REACTOR) EmergencyRed else EmergencyRed.copy(alpha = 0.55f)
                }
                dot.zone == BodyZone.CORE_REACTOR -> {
                    lerpColor(NeonCyan, StarlightWhite, 0.45f + reactiveBoost * 0.35f)
                }
                dot.zone == BodyZone.HAIR -> {
                    lerpColor(NeonPurple, NeonPink, dot.colorMix)
                }
                dot.zone == BodyZone.HEAD -> {
                    lerpColor(NeonCyan, ElectricBlue, dot.colorMix * 0.6f)
                }
                dot.zone == BodyZone.TORSO -> {
                    lerpColor(ElectricBlue, NeonPurple, dot.colorMix)
                }
                dot.zone == BodyZone.ARMS -> {
                    lerpColor(NeonCyan, NeonPink, dot.colorMix)
                }
                else -> {
                    lerpColor(ElectricBlue, NeonCyan, dot.colorMix)
                }
            }

            val depthAlpha = ((rz + 0.35f) / 0.7f).coerceIn(0.32f, 1f)
            val shimmer = 0.72f + 0.28f * sin(continuousTime * 3.5f + dot.phase)
            val alpha = (depthAlpha * shimmer).coerceIn(0.2f, 1f)

            val dotRadius = (minDim * 0.0026f * dot.sizeScale * perspective)
                .coerceIn(1.1f, 4.4f)

            if (dot.zone == BodyZone.CORE_REACTOR) {
                drawCircle(
                    color = baseDotColor.copy(alpha = alpha * 0.28f),
                    radius = dotRadius * 2.8f,
                    center = Offset(screenX, screenY)
                )
            }
            drawCircle(
                color = baseDotColor.copy(alpha = alpha),
                radius = dotRadius,
                center = Offset(screenX, screenY)
            )
        }

        // 6. Animated Facial Features: Eyes, Eyebrows & Expressive Voice Mouth
        drawAnimatedFace(
            cx = cx,
            bodyCenterY = bodyCenterY,
            bodyHeight = bodyHeight,
            yaw = yaw,
            fov = fov,
            continuousTime = continuousTime,
            mood = mood,
            voiceAmplitude = voiceAmplitude
        )

        // 7. Reactive Sound / Energy Ripple around Chest Core when Listening or Speaking
        if (mood == AssistantMood.LISTENING || mood == AssistantMood.SPEAKING) {
            val corePerspective = fov / (fov - 0.08f)
            val coreX = cx - 0.08f * sinY * bodyHeight * 0.52f * corePerspective
            val coreY = bodyCenterY - 0.165f * bodyHeight * corePerspective
            val pulsePhase = (continuousTime * 1.4f) % 1f
            val rippleRadius = minDim * (0.04f + pulsePhase * (0.14f + voiceAmplitude * 0.12f))
            drawCircle(
                color = primaryColor.copy(alpha = (1f - pulsePhase) * 0.65f),
                radius = rippleRadius,
                center = Offset(coreX, coreY),
                style = Stroke(width = 2.2f)
            )
        }
    }
}

private fun DrawScope.drawJarvisHudRings(
    cx: Float,
    cy: Float,
    baseRadius: Float,
    rotation: Float,
    mood: AssistantMood,
    reactiveBoost: Float
) {
    val ringColorA = if (mood == AssistantMood.EMERGENCY_STOPPED) EmergencyRed else NeonCyan
    val ringColorB = if (mood == AssistantMood.EMERGENCY_STOPPED) EmergencyRed else NeonPurple
    val ringColorC = if (mood == AssistantMood.EMERGENCY_STOPPED) EmergencyRed else NeonPink

    // Outer dashed orbital ring
    drawCircle(
        color = ringColorA.copy(alpha = 0.28f + reactiveBoost * 0.2f),
        radius = baseRadius * 1.12f,
        center = Offset(cx, cy),
        style = Stroke(
            width = 1.6f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 16f), rotation * 2f)
        )
    )

    // Counter-rotating segmented arc ring
    val r2 = baseRadius * 0.96f
    for (i in 0 until 4) {
        val start = rotation + i * 90f
        drawArc(
            color = ringColorB.copy(alpha = 0.45f),
            startAngle = start,
            sweepAngle = 58f,
            useCenter = false,
            topLeft = Offset(cx - r2, cy - r2),
            size = Size(r2 * 2f, r2 * 2f),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
        )
    }

    // Inner pink/blue high-speed telemetry arcs
    val r3 = baseRadius * (0.78f + reactiveBoost * 0.04f)
    for (i in 0 until 3) {
        val start = -rotation * 1.8f + i * 120f
        drawArc(
            color = ringColorC.copy(alpha = 0.5f),
            startAngle = start,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = Offset(cx - r3, cy - r3),
            size = Size(r3 * 2f, r3 * 2f),
            style = Stroke(width = 2.4f, cap = StrokeCap.Round)
        )
    }

    // Degree tick marks around outer circumference
    val tickOuter = baseRadius * 1.18f
    val tickInner = baseRadius * 1.13f
    for (deg in 0 until 360 step 10) {
        val rad = Math.toRadians((deg + rotation * 0.35).toDouble())
        val isMajor = deg % 30 == 0
        val inner = if (isMajor) tickInner * 0.98f else tickInner
        val sx = cx + cos(rad).toFloat() * inner
        val sy = cy + sin(rad).toFloat() * inner
        val ex = cx + cos(rad).toFloat() * tickOuter
        val ey = cy + sin(rad).toFloat() * tickOuter
        drawLine(
            color = ElectricBlue.copy(alpha = if (isMajor) 0.55f else 0.25f),
            start = Offset(sx, sy),
            end = Offset(ex, ey),
            strokeWidth = if (isMajor) 2f else 1f
        )
    }
}

private fun DrawScope.drawHologramPedestal(
    cx: Float,
    pedestalY: Float,
    width: Float,
    primaryColor: Color,
    reactiveBoost: Float,
    ringRotation: Float
) {
    val h1 = width * 0.22f
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                primaryColor.copy(alpha = 0.42f + reactiveBoost * 0.2f),
                NeonPurple.copy(alpha = 0.18f),
                Color.Transparent
            ),
            center = Offset(cx, pedestalY),
            radius = width * 0.55f
        ),
        topLeft = Offset(cx - width * 0.55f, pedestalY - h1 * 0.6f),
        size = Size(width * 1.1f, h1 * 1.2f)
    )

    drawOval(
        color = primaryColor.copy(alpha = 0.65f),
        topLeft = Offset(cx - width * 0.44f, pedestalY - h1 * 0.36f),
        size = Size(width * 0.88f, h1 * 0.72f),
        style = Stroke(
            width = 2.4f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 10f), ringRotation)
        )
    )

    drawOval(
        color = NeonPink.copy(alpha = 0.55f),
        topLeft = Offset(cx - width * 0.28f, pedestalY - h1 * 0.22f),
        size = Size(width * 0.56f, h1 * 0.44f),
        style = Stroke(width = 1.8f)
    )
}

private fun DrawScope.drawAmbientParticles(
    particles: List<AmbientParticle>,
    cx: Float,
    topY: Float,
    bottomY: Float,
    spreadWidth: Float,
    time: Float,
    mood: AssistantMood
) {
    val span = bottomY - topY
    for (p in particles) {
        val progress = ((p.yFraction + time * p.speed * 0.08f) % 1f)
        val py = bottomY - progress * span
        val orbitAngle = p.angle + time * p.speed * 0.5f
        val px = cx + cos(orbitAngle) * spreadWidth * p.radiusFactor
        val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
        val color = when {
            mood == AssistantMood.EMERGENCY_STOPPED -> EmergencyRed
            p.colorIdx == 0 -> NeonCyan
            p.colorIdx == 1 -> NeonPurple
            p.colorIdx == 2 -> NeonPink
            else -> ElectricBlue
        }
        drawCircle(
            color = color.copy(alpha = fade * 0.65f),
            radius = p.size,
            center = Offset(px, py)
        )
    }
}

private fun DrawScope.drawAnimatedFace(
    cx: Float,
    bodyCenterY: Float,
    bodyHeight: Float,
    yaw: Float,
    fov: Float,
    continuousTime: Float,
    mood: AssistantMood,
    voiceAmplitude: Float
) {
    val cosY = cos(yaw)
    val sinY = sin(yaw)

    fun projectFacePoint(lx: Float, ly: Float, lz: Float): Offset {
        val rx = lx * cosY - lz * sinY
        val rz = lx * sinY + lz * cosY
        val perspective = fov / (fov - rz)
        return Offset(
            cx + rx * bodyHeight * 0.52f * perspective,
            bodyCenterY + ly * bodyHeight * perspective
        )
    }

    // Smooth periodic blink every ~3.8 seconds
    val blinkCycle = (continuousTime * 0.8f) % 3.8f
    val blinkOpenness = if (blinkCycle > 3.62f) {
        val t = (blinkCycle - 3.62f) / 0.18f
        abs(cos(t * PI.toFloat())).coerceIn(0.12f, 1f)
    } else {
        1f
    }

    val eyeColor = when (mood) {
        AssistantMood.EMERGENCY_STOPPED -> EmergencyRed
        AssistantMood.LISTENING -> NeonCyan
        AssistantMood.SPEAKING -> StarlightWhite
        AssistantMood.THINKING -> NeonPurple
        AssistantMood.IDLE -> NeonCyan
    }

    val eyeGlow = when (mood) {
        AssistantMood.LISTENING -> 1f
        AssistantMood.SPEAKING -> 0.95f
        AssistantMood.THINKING -> 0.8f
        AssistantMood.EMERGENCY_STOPPED -> 0.6f
        AssistantMood.IDLE -> 0.85f
    }

    // Subtle eye gaze tracking during thinking
    val gazeShift = if (mood == AssistantMood.THINKING) sin(continuousTime * 3.2f) * 0.006f else 0f

    val eyeY = -0.378f
    val eyeZ = 0.088f
    val eyeOffsets = listOf(-0.036f, 0.036f)

    for (ex in eyeOffsets) {
        val eyeCenter = projectFacePoint(ex + gazeShift, eyeY, eyeZ)
        val eyeRadiusX = bodyHeight * 0.014f
        val eyeRadiusY = bodyHeight * 0.0085f * blinkOpenness *
            if (mood == AssistantMood.LISTENING) 1.2f else 1f

        // Eye halo
        drawOval(
            color = eyeColor.copy(alpha = 0.35f * eyeGlow),
            topLeft = Offset(eyeCenter.x - eyeRadiusX * 1.8f, eyeCenter.y - eyeRadiusY * 2.0f),
            size = Size(eyeRadiusX * 3.6f, eyeRadiusY * 4.0f)
        )
        // Bright iris core
        drawOval(
            color = eyeColor.copy(alpha = eyeGlow),
            topLeft = Offset(eyeCenter.x - eyeRadiusX, eyeCenter.y - eyeRadiusY),
            size = Size(eyeRadiusX * 2f, eyeRadiusY * 2f)
        )
        // Pinpoint pupil highlight
        if (blinkOpenness > 0.35f) {
            drawCircle(
                color = StarlightWhite.copy(alpha = 0.95f),
                radius = eyeRadiusX * 0.38f,
                center = eyeCenter
            )
        }

        // Expressive holographic brow dots
        val browLift = when (mood) {
            AssistantMood.LISTENING -> -0.005f
            AssistantMood.THINKING -> if (ex < 0) -0.004f else 0.003f
            AssistantMood.EMERGENCY_STOPPED -> 0.004f
            else -> 0f
        }
        for (i in -2..2) {
            val bx = ex + i * 0.007f
            val by = eyeY - 0.019f + browLift + abs(i) * 0.0012f
            val pt = projectFacePoint(bx, by, eyeZ - 0.002f)
            drawCircle(
                color = NeonPurple.copy(alpha = 0.85f),
                radius = 1.6f,
                center = pt
            )
        }
    }

    // Expressive glowing mouth / voice lip-sync arc
    val mouthY = -0.338f
    val mouthZ = 0.086f
    val mouthOpen = when (mood) {
        AssistantMood.SPEAKING -> (0.003f + voiceAmplitude * 0.011f)
        AssistantMood.LISTENING -> 0.0025f
        else -> 0.001f
    }
    val smileCurve = when (mood) {
        AssistantMood.EMERGENCY_STOPPED -> 0.0035f
        AssistantMood.SPEAKING, AssistantMood.LISTENING -> -0.003f
        else -> -0.002f
    }
    val mouthColor = when (mood) {
        AssistantMood.SPEAKING -> NeonPink
        AssistantMood.LISTENING -> NeonCyan
        AssistantMood.EMERGENCY_STOPPED -> EmergencyRed
        else -> MatrixGreen.copy(alpha = 0.8f)
    }

    for (i in -4..4) {
        val nx = i / 4f
        val mx = nx * 0.022f
        val curve = smileCurve * (1f - nx * nx)
        val topLip = projectFacePoint(mx, mouthY + curve - mouthOpen * (1f - nx * nx), mouthZ)
        val botLip = projectFacePoint(mx, mouthY + curve + mouthOpen * (1f - nx * nx), mouthZ)
        drawCircle(color = mouthColor, radius = 1.7f, center = topLip)
        if (mouthOpen > 0.002f) {
            drawCircle(color = NeonCyan.copy(alpha = 0.85f), radius = 1.5f, center = botLip)
        }
    }
}

private fun generateFemaleHumanoidDotCloud(): List<RobotDot> {
    val dots = mutableListOf<RobotDot>()
    val rng = Random(2026)

    fun addEllipsoidRing(
        y: Float,
        rx: Float,
        rz: Float,
        count: Int,
        zone: BodyZone,
        centerX: Float = 0f,
        centerZ: Float = 0f,
        sizeScale: Float = 1f
    ) {
        for (i in 0 until count) {
            val angle = (2f * PI * i / count).toFloat() + rng.nextFloat() * 0.06f
            val x = centerX + cos(angle) * rx
            val z = centerZ + sin(angle) * rz
            dots += RobotDot(
                x = x,
                y = y,
                z = z,
                zone = zone,
                sizeScale = sizeScale,
                phase = rng.nextFloat() * 6.28f,
                colorMix = rng.nextFloat()
            )
        }
    }

    // 1. HEAD (y from -0.44 to -0.31)
    val headSlices = 14
    for (s in 0..headSlices) {
        val t = s.toFloat() / headSlices
        val y = -0.44f + t * 0.13f
        val profile = sin(t * PI.toFloat()).coerceAtLeast(0.22f)
        val taperJaw = if (t > 0.65f) 1f - (t - 0.65f) * 0.9f else 1f
        val rx = 0.072f * profile * taperJaw
        val rz = 0.082f * profile * taperJaw
        addEllipsoidRing(y, rx, rz, count = (18 + profile * 16).toInt(), zone = BodyZone.HEAD)
    }

    // 2. FUTURISTIC HOLOGRAPHIC HAIR / CROWN CREST & FLOWING STRANDS
    for (strand in 0 until 26) {
        val side = if (strand % 2 == 0) 1f else -1f
        val angleBase = (strand / 26f) * PI.toFloat() * 0.85f
        for (step in 0 until 14) {
            val st = step / 13f
            val y = -0.445f + st * 0.24f
            val flare = 0.082f + sin(st * PI.toFloat() * 0.8f) * 0.048f
            val x = side * sin(angleBase) * flare
            val z = -cos(angleBase) * flare * 0.78f - st * 0.03f
            dots += RobotDot(
                x = x,
                y = y,
                z = z,
                zone = BodyZone.HAIR,
                sizeScale = 0.92f,
                phase = rng.nextFloat() * 6.28f,
                colorMix = st
            )
        }
    }

    // 3. NECK & COLLARBONE (y from -0.305 to -0.255)
    for (s in 0..5) {
        val t = s / 5f
        val y = -0.305f + t * 0.05f
        addEllipsoidRing(y, 0.034f + t * 0.012f, 0.036f + t * 0.01f, 14, BodyZone.HEAD, sizeScale = 0.9f)
    }

    // 4. TORSO: SHOULDERS -> BUST -> SCULPTED WAIST -> HIPS (y from -0.25 to +0.09)
    val torsoSlices = 28
    for (s in 0..torsoSlices) {
        val t = s.toFloat() / torsoSlices
        val y = -0.25f + t * 0.34f
        // Female silhouette curve: wide shoulders/bust, narrow waist at t=0.58, curved hips at t=0.9
        val rx = when {
            t < 0.2f -> 0.075f + (t / 0.2f) * 0.07f // Clavicle to shoulders
            t < 0.58f -> 0.145f - ((t - 0.2f) / 0.38f) * 0.068f // Taper to slender waist
            else -> 0.077f + ((t - 0.58f) / 0.42f) * 0.055f // Expand to hips
        }
        val rz = when {
            t < 0.32f -> 0.055f + (t / 0.32f) * 0.036f // Chest depth
            t < 0.6f -> 0.091f - ((t - 0.32f) / 0.28f) * 0.035f // Waist depth
            else -> 0.056f + ((t - 0.6f) / 0.4f) * 0.032f // Hip depth
        }
        val count = (24 + rx * 120).toInt()
        addEllipsoidRing(y, rx, rz, count = count, zone = BodyZone.TORSO)
    }

    // 5. GLOWING ARC REACTOR CORE AT CHEST (y = -0.165, z = +0.088)
    for (ring in 1..4) {
        val r = ring * 0.0085f
        val n = ring * 8
        for (i in 0 until n) {
            val a = (2f * PI * i / n).toFloat()
            dots += RobotDot(
                x = cos(a) * r,
                y = -0.165f + sin(a) * r,
                z = 0.088f + (4 - ring) * 0.004f,
                zone = BodyZone.CORE_REACTOR,
                sizeScale = 1.35f,
                phase = ring * 0.8f,
                colorMix = ring / 4f
            )
        }
    }

    // 6. ARMS, FOREARMS & HANDS (Left & Right)
    for (side in listOf(-1f, 1f)) {
        val armSteps = 26
        for (s in 0..armSteps) {
            val t = s.toFloat() / armSteps
            val y = -0.225f + t * 0.35f
            val centerX = side * (0.148f + sin(t * PI.toFloat() * 0.7f) * 0.065f + t * 0.035f)
            val centerZ = -0.01f + sin(t * PI.toFloat()) * 0.035f
            val radius = when {
                t < 0.45f -> 0.034f - t * 0.014f // Upper arm
                t < 0.85f -> 0.028f - (t - 0.45f) * 0.022f // Forearm
                else -> 0.022f // Wrist / palm
            }
            addEllipsoidRing(
                y = y,
                rx = radius,
                rz = radius,
                count = 10,
                zone = BodyZone.ARMS,
                centerX = centerX,
                centerZ = centerZ,
                sizeScale = 0.88f
            )
        }
        // Holographic fingers
        for (f in 0 until 5) {
            val fxOffset = (f - 2) * 0.007f * side
            for (k in 1..4) {
                dots += RobotDot(
                    x = side * 0.205f + fxOffset,
                    y = 0.128f + k * 0.013f,
                    z = 0.015f + (2 - abs(f - 2)) * 0.004f,
                    zone = BodyZone.ARMS,
                    sizeScale = 0.75f,
                    phase = f.toFloat(),
                    colorMix = k / 4f
                )
            }
        }
    }

    // 7. LEGS: THIGHS -> KNEES -> CALVES -> FEET (y from +0.08 to +0.47)
    for (side in listOf(-1f, 1f)) {
        val legSteps = 32
        for (s in 0..legSteps) {
            val t = s.toFloat() / legSteps
            val y = 0.08f + t * 0.39f
            val centerX = side * (0.066f - t * 0.012f + sin(t * PI.toFloat()) * 0.008f)
            val centerZ = if (t > 0.88f) (t - 0.88f) * 0.25f else 0f
            val rx = when {
                t < 0.45f -> 0.056f - (t / 0.45f) * 0.021f // Sculpted thigh to knee
                t < 0.72f -> 0.035f + sin(((t - 0.45f) / 0.27f) * PI.toFloat()) * 0.01f // Calf curve
                t < 0.92f -> 0.035f - ((t - 0.72f) / 0.2f) * 0.015f // Taper to ankle
                else -> 0.028f // Foot
            }
            val rz = if (t > 0.92f) 0.052f else rx * 1.05f
            addEllipsoidRing(
                y = y,
                rx = rx,
                rz = rz,
                count = 14,
                zone = BodyZone.LEGS,
                centerX = centerX,
                centerZ = centerZ,
                sizeScale = 0.95f
            )
        }
    }

    return dots
}

private fun generateAmbientParticles(count: Int): List<AmbientParticle> {
    val rng = Random(991)
    return List(count) {
        AmbientParticle(
            angle = rng.nextFloat() * (2f * PI).toFloat(),
            radiusFactor = 0.35f + rng.nextFloat() * 0.72f,
            yFraction = rng.nextFloat(),
            speed = 0.35f + rng.nextFloat() * 0.9f,
            size = 1.2f + rng.nextFloat() * 2.3f,
            colorIdx = rng.nextInt(4)
        )
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha + (b.alpha - a.alpha) * f
    )
}
