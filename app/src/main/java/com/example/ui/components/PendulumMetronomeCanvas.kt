package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalIsDarkSanctuary
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Sculptural mechanical-zen pendulum metronome drawn on Jetpack Compose Canvas.
 * - Calibrated arched brass scale (-38° .. +38°) with apex glow ripples on each beat.
 * - Movable trapezoidal brass counterweight sliding along the pendulum rod according to BPM
 *   (higher up at slow meditation tempos 10-30 BPM, lower near pivot at faster tempos).
 * - Measure accent orbs above the arc highlighting beat 1.
 */
@Composable
fun PendulumMetronomeCanvas(
    pendulumAngleNormalized: Float, // -1f (left) .. +1f (right)
    bpm: Int,
    isRunning: Boolean,
    beatPulseStrength: Float,
    lastBeatWasAccent: Boolean,
    accentEvery: Int,
    currentBeatIndex: Int,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkSanctuary.current
    val primaryBrass = MaterialTheme.colorScheme.primary
    val accentJade = MaterialTheme.colorScheme.secondary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val mutedOutline = MaterialTheme.colorScheme.outline
    val surfaceContainer = MaterialTheme.colorScheme.surfaceContainer

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(276.dp),
    ) {
        val w = size.width
        val h = size.height
        val pivot = Offset(w / 2f, h * 0.88f)
        val rodLength = (h * 0.68f).coerceAtMost(w * 0.44f)
        val maxSweepDeg = 38f

        // 1. Measure Beat Accent Orbs at top
        val dotCount = if (accentEvery > 0) accentEvery else 1
        val dotSpacing = 22.dp.toPx()
        val totalDotsW = (dotCount - 1) * dotSpacing
        val dotsY = h * 0.085f
        for (i in 0 until dotCount) {
            val dotX = (w - totalDotsW) / 2f + i * dotSpacing
            val isCurrent = isRunning && (accentEvery == 0 || i == currentBeatIndex)
            val isFirstAccent = accentEvery > 0 && i == 0
            val dotColor = when {
                isCurrent && isFirstAccent -> primaryBrass
                isCurrent -> accentJade
                isFirstAccent -> primaryBrass.copy(alpha = 0.35f)
                else -> mutedOutline.copy(alpha = 0.45f)
            }
            val baseRad = if (isFirstAccent) 5.5.dp.toPx() else 4.dp.toPx()
            if (isCurrent) {
                drawCircle(
                    color = dotColor.copy(alpha = 0.25f + 0.25f * beatPulseStrength),
                    radius = baseRad * (2.1f + 0.5f * beatPulseStrength),
                    center = Offset(dotX, dotsY),
                )
            }
            drawCircle(
                color = dotColor,
                radius = baseRad,
                center = Offset(dotX, dotsY),
            )
        }

        // 2. Decorative temple arch backdrop & calibrated scale arc
        val scaleRadius = rodLength * 1.03f
        val arcTopLeft = Offset(pivot.x - scaleRadius, pivot.y - scaleRadius)
        val arcSize = Size(scaleRadius * 2f, scaleRadius * 2f)

        // Subtle fan glow inside pendulum swing range
        drawArc(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryBrass.copy(alpha = if (isDark) 0.14f else 0.10f),
                    Color.Transparent,
                ),
                center = pivot,
                radius = scaleRadius * 1.08f,
            ),
            startAngle = -90f - maxSweepDeg,
            sweepAngle = maxSweepDeg * 2f,
            useCenter = true,
            topLeft = arcTopLeft,
            size = arcSize,
        )

        // Outer subtle scale arc
        drawArc(
            color = mutedOutline.copy(alpha = if (isDark) 0.55f else 0.70f),
            startAngle = -90f - maxSweepDeg,
            sweepAngle = maxSweepDeg * 2f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
        )

        // Inner concentric reference arc
        val innerRadius = rodLength * 0.62f
        drawArc(
            color = mutedOutline.copy(alpha = 0.24f),
            startAngle = -90f - maxSweepDeg,
            sweepAngle = maxSweepDeg * 2f,
            useCenter = false,
            topLeft = Offset(pivot.x - innerRadius, pivot.y - innerRadius),
            size = Size(innerRadius * 2f, innerRadius * 2f),
            style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
        )

        // Scale degree tick marks along the brass arc
        val totalTicks = 16
        for (i in 0..totalTicks) {
            val frac = (i.toFloat() / totalTicks) * 2f - 1f // -1..+1
            val angleDeg = -90.0 + (frac * maxSweepDeg)
            val rad = Math.toRadians(angleDeg)
            val isApexOrCenter = i == 0 || i == totalTicks || i == totalTicks / 2
            val isMidMajor = i % 4 == 0
            val tickLen = when {
                isApexOrCenter -> 12.dp.toPx()
                isMidMajor -> 8.dp.toPx()
                else -> 4.5.dp.toPx()
            }
            val outerPt = Offset(
                pivot.x + ((scaleRadius + 2.dp.toPx()) * cos(rad)).toFloat(),
                pivot.y + ((scaleRadius + 2.dp.toPx()) * sin(rad)).toFloat(),
            )
            val innerPt = Offset(
                pivot.x + ((scaleRadius - tickLen) * cos(rad)).toFloat(),
                pivot.y + ((scaleRadius - tickLen) * sin(rad)).toFloat(),
            )
            drawLine(
                color = if (isApexOrCenter) primaryBrass.copy(alpha = 0.85f) else mutedOutline.copy(alpha = 0.5f),
                start = innerPt,
                end = outerPt,
                strokeWidth = if (isApexOrCenter) 2.2.dp.toPx() else 1.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // 3. Luminous beat impact ripple at Left or Right apex
        val currentDeg = pendulumAngleNormalized.coerceIn(-1f, 1f) * maxSweepDeg
        if (isRunning && beatPulseStrength > 0.02f) {
            val apexSign = if (pendulumAngleNormalized <= 0f) -1f else 1f
            val apexRad = Math.toRadians(-90.0 + apexSign * maxSweepDeg)
            val apexPt = Offset(
                pivot.x + (scaleRadius * cos(apexRad)).toFloat(),
                pivot.y + (scaleRadius * sin(apexRad)).toFloat(),
            )
            val pulseColor = if (lastBeatWasAccent) primaryBrass else accentJade
            val rippleRadius = (10.dp.toPx() + (1f - beatPulseStrength) * 26.dp.toPx())
            drawCircle(
                color = pulseColor.copy(alpha = 0.45f * beatPulseStrength),
                radius = rippleRadius,
                center = apexPt,
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = pulseColor.copy(alpha = 0.28f * beatPulseStrength),
                radius = 9.dp.toPx(),
                center = apexPt,
            )
        }

        // 4. Luminous phosphor trail along the arc between center and current needle angle
        if (isRunning && abs(currentDeg) > 0.5f) {
            drawArc(
                color = primaryBrass.copy(alpha = 0.48f),
                startAngle = -90f,
                sweepAngle = currentDeg,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        // 5. Pendulum Arm (Needle) & Sliding Brass Counterweight
        val needleRad = Math.toRadians(-90.0 + currentDeg)
        val dirX = cos(needleRad).toFloat()
        val dirY = sin(needleRad).toFloat()
        val perpX = -dirY
        val perpY = dirX

        val tipPt = Offset(
            pivot.x + rodLength * dirX,
            pivot.y + rodLength * dirY,
        )

        // Subtle soft shadow line beneath rod
        drawLine(
            color = Color.Black.copy(alpha = if (isDark) 0.45f else 0.15f),
            start = Offset(pivot.x + 2.dp.toPx(), pivot.y + 3.dp.toPx()),
            end = Offset(tipPt.x + 2.dp.toPx(), tipPt.y + 3.dp.toPx()),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Main tapered brass pendulum rod
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(primaryBrass.copy(alpha = 0.85f), primaryBrass, onSurface),
                start = pivot,
                end = tipPt,
            ),
            start = pivot,
            end = tipPt,
            strokeWidth = 3.2.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Sliding mechanical counterweight bob:
        // Slow BPM (10) -> high near tip (0.82f of rod), Fast BPM (120) -> low near pivot (0.36f of rod)
        val bpmNormalized = ((bpm - 10f) / 110f).coerceIn(0f, 1f)
        val weightDist = rodLength * (0.82f - 0.46f * bpmNormalized)
        val weightCenter = Offset(
            pivot.x + weightDist * dirX,
            pivot.y + weightDist * dirY,
        )

        val bobHalfH = 13.dp.toPx()
        val bobTopW = 13.dp.toPx()
        val bobBotW = 9.dp.toPx()

        val pTopL = Offset(
            weightCenter.x + bobHalfH * dirX - bobTopW * perpX,
            weightCenter.y + bobHalfH * dirY - bobTopW * perpY,
        )
        val pTopR = Offset(
            weightCenter.x + bobHalfH * dirX + bobTopW * perpX,
            weightCenter.y + bobHalfH * dirY + bobTopW * perpY,
        )
        val pBotR = Offset(
            weightCenter.x - bobHalfH * dirX + bobBotW * perpX,
            weightCenter.y - bobHalfH * dirY + bobBotW * perpY,
        )
        val pBotL = Offset(
            weightCenter.x - bobHalfH * dirX - bobBotW * perpX,
            weightCenter.y - bobHalfH * dirY - bobBotW * perpY,
        )

        val weightPath = Path().apply {
            moveTo(pTopL.x, pTopL.y)
            lineTo(pTopR.x, pTopR.y)
            lineTo(pBotR.x, pBotR.y)
            lineTo(pBotL.x, pBotL.y)
            close()
        }

        drawPath(
            path = weightPath,
            brush = Brush.linearGradient(
                colors = listOf(primaryBrass, primaryBrass.copy(alpha = 0.72f)),
                start = pTopL,
                end = pBotR,
            ),
        )
        drawPath(
            path = weightPath,
            color = onSurface.copy(alpha = 0.45f),
            style = Stroke(width = 1.2.dp.toPx()),
        )

        // Glowing tip jewel
        drawCircle(
            color = primaryBrass.copy(alpha = 0.35f),
            radius = 8.dp.toPx(),
            center = tipPt,
        )
        drawCircle(
            color = onSurface,
            radius = 3.2.dp.toPx(),
            center = tipPt,
        )

        // 6. Base Sculptural Pivot Hub
        drawCircle(
            color = surfaceContainer,
            radius = 16.dp.toPx(),
            center = pivot,
        )
        drawCircle(
            color = primaryBrass,
            radius = 16.dp.toPx(),
            center = pivot,
            style = Stroke(width = 2.dp.toPx()),
        )
        drawCircle(
            color = primaryBrass,
            radius = 5.dp.toPx(),
            center = pivot,
        )
    }
}
