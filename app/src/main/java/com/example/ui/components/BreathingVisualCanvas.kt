package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BreathingPhase
import com.example.ui.theme.LocalIsDarkSanctuary
import com.example.ui.theme.PhaseColors
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BreathingVisualCanvas(
    phase: BreathingPhase,
    phaseProgress: Float,
    phaseRemainingSec: Float,
    isRunning: Boolean,
    isCompleted: Boolean,
    isBoxVisual: Boolean,
    completedCycles: Int,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkSanctuary.current
    val targetPhaseColor = when (phase) {
        BreathingPhase.INHALE -> if (isDark) PhaseColors.InhaleDark else PhaseColors.InhaleLight
        BreathingPhase.HOLD_IN -> if (isDark) PhaseColors.HoldInDark else PhaseColors.HoldInLight
        BreathingPhase.EXHALE -> if (isDark) PhaseColors.ExhaleDark else PhaseColors.ExhaleLight
        BreathingPhase.HOLD_OUT -> if (isDark) PhaseColors.HoldOutDark else PhaseColors.HoldOutLight
    }
    val accentColor by animateColorAsState(
        targetValue = targetPhaseColor,
        animationSpec = tween(durationMillis = 550),
        label = "breathingPhaseColor",
    )

    val subtleTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.42f else 0.55f)
    val surfaceCenter = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.72f else 0.85f)

    // Smooth organic expansion factor in [0.42f .. 1.0f]
    val easedProgress = smoothStep(phaseProgress.coerceIn(0f, 1f))
    val breathScale = when {
        !isRunning && !isCompleted -> 0.56f
        isCompleted -> 0.62f
        phase == BreathingPhase.INHALE -> 0.44f + 0.56f * easedProgress
        phase == BreathingPhase.HOLD_IN -> 1.0f
        phase == BreathingPhase.EXHALE -> 1.0f - 0.56f * easedProgress
        phase == BreathingPhase.HOLD_OUT -> 0.44f
        else -> 0.56f
    }

    // Gentle ambient rotation for lotus geometry
    val infiniteTransition = rememberInfiniteTransition(label = "lotusDrift")
    val slowAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 48_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "slowRotation",
    )
    val idleBreathPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "idlePulse",
    )

    val effectiveScale = if (!isRunning && !isCompleted) {
        0.54f + 0.05f * sin(idleBreathPulse * PI).toFloat()
    } else {
        breathScale
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 312.dp)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension * 0.46f

            // Ambient halo gradient
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (isDark) 0.24f else 0.16f),
                        accentColor.copy(alpha = if (isDark) 0.07f else 0.04f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = maxRadius * (0.78f + 0.34f * effectiveScale),
                ),
                radius = maxRadius * 1.08f,
                center = center,
            )

            if (isBoxVisual) {
                drawBoxBreathingFrame(
                    center = center,
                    maxRadius = maxRadius,
                    phase = phase,
                    progress = phaseProgress,
                    breathScale = effectiveScale,
                    isRunning = isRunning,
                    accentColor = accentColor,
                    trackColor = subtleTrackColor,
                    surfaceCenter = surfaceCenter,
                )
            } else {
                drawOrganicLotusAura(
                    center = center,
                    maxRadius = maxRadius,
                    phaseProgress = phaseProgress,
                    breathScale = effectiveScale,
                    slowAngle = slowAngle,
                    isRunning = isRunning,
                    accentColor = accentColor,
                    trackColor = subtleTrackColor,
                    surfaceCenter = surfaceCenter,
                    isDark = isDark,
                )
            }
        }

        // Center Typography Readout
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val phaseLabel = when {
                isCompleted -> stringResource(R.string.phase_completed)
                !isRunning && completedCycles == 0 && phaseProgress == 0f -> stringResource(R.string.phase_ready)
                else -> stringResource(phase.labelRes)
            }
            Text(
                text = phaseLabel,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (!isCompleted) {
                val formattedSec = if (isRunning) {
                    String.format(Locale("ru"), "%.1f", phaseRemainingSec.coerceAtLeast(0f))
                } else {
                    String.format(Locale("ru"), "%.1f", phaseRemainingSec)
                }
                Text(
                    text = formattedSec,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 44.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = accentColor,
                    textAlign = TextAlign.Center,
                )
            }
            if (completedCycles > 0) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.breathing_cycles_format, completedCycles),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun DrawScope.drawOrganicLotusAura(
    center: Offset,
    maxRadius: Float,
    phaseProgress: Float,
    breathScale: Float,
    slowAngle: Float,
    isRunning: Boolean,
    accentColor: Color,
    trackColor: Color,
    surfaceCenter: Color,
    isDark: Boolean,
) {
    // Outer calibrated subtle sanctuary ring
    drawCircle(
        color = trackColor.copy(alpha = 0.38f),
        radius = maxRadius,
        center = center,
        style = Stroke(width = 1.5.dp.toPx()),
    )

    // Fine compass ticks along outer circle
    val tickCount = 36
    for (i in 0 until tickCount) {
        val deg = i * (360f / tickCount)
        val rad = Math.toRadians(deg.toDouble())
        val isMajor = i % 9 == 0
        val innerR = maxRadius - (if (isMajor) 7.dp.toPx() else 3.5.dp.toPx())
        val start = Offset(
            center.x + (innerR * cos(rad)).toFloat(),
            center.y + (innerR * sin(rad)).toFloat(),
        )
        val end = Offset(
            center.x + (maxRadius * cos(rad)).toFloat(),
            center.y + (maxRadius * sin(rad)).toFloat(),
        )
        drawLine(
            color = if (isMajor) accentColor.copy(alpha = 0.55f) else trackColor.copy(alpha = 0.35f),
            start = start,
            end = end,
            strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    // Active phase progress arc on outer ring
    if (isRunning) {
        drawArc(
            color = accentColor,
            startAngle = -90f,
            sweepAngle = 360f * phaseProgress.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = Offset(center.x - maxRadius, center.y - maxRadius),
            size = Size(maxRadius * 2f, maxRadius * 2f),
            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
        )
    }

    // Rotating sacred lotus geometry petals that bloom & soften with breathScale
    val petalRadius = maxRadius * (0.48f + 0.36f * breathScale)
    val petalCount = 8
    rotate(degrees = slowAngle, pivot = center) {
        for (i in 0 until petalCount) {
            val angleRad = (2.0 * PI * i / petalCount)
            val offsetDist = petalRadius * (0.14f + 0.14f * breathScale)
            val petalCenter = Offset(
                center.x + (offsetDist * cos(angleRad)).toFloat(),
                center.y + (offsetDist * sin(angleRad)).toFloat(),
            )
            drawCircle(
                color = accentColor.copy(alpha = if (isDark) 0.10f else 0.08f),
                radius = petalRadius * 0.62f,
                center = petalCenter,
            )
            drawCircle(
                color = accentColor.copy(alpha = if (isDark) 0.28f else 0.22f),
                radius = petalRadius * 0.62f,
                center = petalCenter,
                style = Stroke(width = 1.dp.toPx()),
            )
        }
    }

    // Core luminous sanctuary orb
    val coreRadius = maxRadius * (0.44f + 0.28f * breathScale)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                surfaceCenter,
                accentColor.copy(alpha = if (isDark) 0.20f else 0.14f),
            ),
            center = center,
            radius = coreRadius,
        ),
        radius = coreRadius,
        center = center,
    )
    drawCircle(
        color = accentColor.copy(alpha = 0.72f),
        radius = coreRadius,
        center = center,
        style = Stroke(width = 1.6.dp.toPx()),
    )
}

private fun DrawScope.drawBoxBreathingFrame(
    center: Offset,
    maxRadius: Float,
    phase: BreathingPhase,
    progress: Float,
    breathScale: Float,
    isRunning: Boolean,
    accentColor: Color,
    trackColor: Color,
    surfaceCenter: Color,
) {
    val boxHalf = maxRadius * 0.86f
    val topLeft = Offset(center.x - boxHalf, center.y - boxHalf)
    val boxSize = Size(boxHalf * 2f, boxHalf * 2f)
    val cornerRad = 22.dp.toPx()

    // Inner breathing aura inside the square
    val innerRadius = boxHalf * (0.48f + 0.32f * breathScale)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                surfaceCenter,
                accentColor.copy(alpha = 0.22f),
                Color.Transparent,
            ),
            center = center,
            radius = innerRadius * 1.25f,
        ),
        radius = innerRadius * 1.25f,
        center = center,
    )

    // Base square frame
    drawRoundRect(
        color = trackColor.copy(alpha = 0.50f),
        topLeft = topLeft,
        size = boxSize,
        cornerRadius = CornerRadius(cornerRad, cornerRad),
        style = Stroke(width = 2.5.dp.toPx()),
    )

    // 4 Corner sanctuary markers
    val bl = Offset(center.x - boxHalf, center.y + boxHalf)
    val tl = Offset(center.x - boxHalf, center.y - boxHalf)
    val tr = Offset(center.x + boxHalf, center.y - boxHalf)
    val br = Offset(center.x + boxHalf, center.y + boxHalf)

    // Highlight active edge & traveling luminous bead
    val p = progress.coerceIn(0f, 1f)
    val (edgeStart, edgeEnd) = when (phase) {
        BreathingPhase.INHALE -> bl to tl       // Up left side
        BreathingPhase.HOLD_IN -> tl to tr      // Across top
        BreathingPhase.EXHALE -> tr to br       // Down right side
        BreathingPhase.HOLD_OUT -> br to bl     // Across bottom
    }

    val traveler = Offset(
        x = edgeStart.x + (edgeEnd.x - edgeStart.x) * (if (isRunning) p else 0f),
        y = edgeStart.y + (edgeEnd.y - edgeStart.y) * (if (isRunning) p else 0f),
    )

    if (isRunning) {
        val activePath = Path().apply {
            moveTo(edgeStart.x, edgeStart.y)
            lineTo(traveler.x, traveler.y)
        }
        drawPath(
            path = activePath,
            color = accentColor,
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
        )
    }

    // Glowing bead at traveler position
    drawCircle(
        color = accentColor.copy(alpha = 0.30f),
        radius = 14.dp.toPx(),
        center = traveler,
    )
    drawCircle(
        color = accentColor,
        radius = 6.dp.toPx(),
        center = traveler,
    )
}

private fun smoothStep(t: Float): Float = t * t * (3f - 2f * t)
