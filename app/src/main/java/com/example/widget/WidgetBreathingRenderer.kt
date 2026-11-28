package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.R
import com.example.model.BreathingPhase
import com.example.viewmodel.MeditationUiState
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders the Sanctuary breathing mandala (or Box Breathing traveling orb frame)
 * with live phase label, countdown timer, and cycle count into a compact Bitmap
 * suitable for high-frequency RemoteViews home screen widget updates.
 */
object WidgetBreathingRenderer {

    private const val WIDTH_PX = 360
    private const val HEIGHT_PX = 250

    fun render(context: Context, state: MeditationUiState): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH_PX, HEIGHT_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val breathing = state.breathing
        val isBox = state.settings.selectedPreset.isBoxVisual
        val accentColor = when (breathing.currentPhase) {
            BreathingPhase.INHALE -> Color.parseColor("#7FB3A8")      // Mist Jade
            BreathingPhase.HOLD_IN -> Color.parseColor("#A899C8")     // Twilight Lavender
            BreathingPhase.EXHALE -> Color.parseColor("#D9B273")      // Temple Brass
            BreathingPhase.HOLD_OUT -> Color.parseColor("#6B859E")    // Quiet Horizon Blue
        }

        val eased = smoothStep(breathing.phaseProgress.coerceIn(0f, 1f))
        val breathScale = when {
            !breathing.isRunning && !breathing.isCompleted -> 0.58f
            breathing.isCompleted -> 0.64f
            breathing.currentPhase == BreathingPhase.INHALE -> 0.44f + 0.56f * eased
            breathing.currentPhase == BreathingPhase.HOLD_IN -> 1.0f
            breathing.currentPhase == BreathingPhase.EXHALE -> 1.0f - 0.56f * eased
            breathing.currentPhase == BreathingPhase.HOLD_OUT -> 0.44f
            else -> 0.58f
        }

        val cx = WIDTH_PX / 2f
        val cy = HEIGHT_PX / 2f
        val maxR = minOf(WIDTH_PX, HEIGHT_PX) * 0.44f

        // 1. Soft radial aura glow
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                maxR * (0.85f + 0.32f * breathScale),
                intArrayOf(
                    withAlpha(accentColor, 82),
                    withAlpha(accentColor, 26),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, maxR * 1.15f, glowPaint)

        if (isBox) {
            drawBoxFrame(canvas, cx, cy, maxR, breathing.currentPhase, breathing.phaseProgress, breathScale, breathing.isRunning, accentColor)
        } else {
            drawLotusRing(canvas, cx, cy, maxR, breathing.phaseProgress, breathScale, breathing.isRunning, accentColor)
        }

        // 2. Center text: Phase name + live countdown + cycle count
        val phaseLabel = when {
            breathing.isCompleted -> context.getString(R.string.phase_completed)
            !breathing.isRunning && breathing.completedCycles == 0 && breathing.phaseProgress <= 0.001f ->
                context.getString(R.string.phase_ready)
            else -> context.getString(breathing.currentPhase.labelRes)
        }

        val phasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F3EEE4")
            textSize = 23f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val timerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 44f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#98A7B5")
            textSize = 15f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        if (breathing.isCompleted) {
            canvas.drawText(phaseLabel, cx, cy + 4f, phasePaint)
            if (breathing.completedCycles > 0) {
                val cyclesText = context.getString(R.string.breathing_cycles_format, breathing.completedCycles)
                canvas.drawText(cyclesText, cx, cy + 32f, subPaint)
            }
        } else {
            canvas.drawText(phaseLabel, cx, cy - 16f, phasePaint)
            val secStr = String.format(Locale("ru"), "%.1f с", breathing.phaseRemainingSec.coerceAtLeast(0f))
            canvas.drawText(secStr, cx, cy + 28f, timerPaint)
            if (breathing.completedCycles > 0) {
                val cyclesText = context.getString(R.string.breathing_cycles_format, breathing.completedCycles)
                canvas.drawText(cyclesText, cx, cy + 52f, subPaint)
            }
        }

        return bitmap
    }

    private fun drawLotusRing(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        maxR: Float,
        phaseProgress: Float,
        breathScale: Float,
        isRunning: Boolean,
        accentColor: Int,
    ) {
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.parseColor("#30404F")
        }
        canvas.drawCircle(cx, cy, maxR, trackPaint)

        // Subtle lotus petals around center
        val petalFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = withAlpha(accentColor, 26)
        }
        val petalStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
            color = withAlpha(accentColor, 85)
        }
        val petalR = maxR * (0.44f + 0.34f * breathScale)
        val petalCount = 8
        for (i in 0 until petalCount) {
            val rad = 2.0 * PI * i / petalCount
            val dist = petalR * (0.14f + 0.14f * breathScale)
            val px = cx + (dist * cos(rad)).toFloat()
            val py = cy + (dist * sin(rad)).toFloat()
            canvas.drawCircle(px, py, petalR * 0.58f, petalFill)
            canvas.drawCircle(px, py, petalR * 0.58f, petalStroke)
        }

        // Core sanctuary circle
        val coreR = maxR * (0.48f + 0.24f * breathScale)
        val coreFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#CC141C24")
        }
        val coreStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = withAlpha(accentColor, 195)
        }
        canvas.drawCircle(cx, cy, coreR, coreFill)
        canvas.drawCircle(cx, cy, coreR, coreStroke)

        // Active outer progress arc
        if (isRunning) {
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 6f
                strokeCap = Paint.Cap.ROUND
                color = accentColor
            }
            val rect = RectF(cx - maxR, cy - maxR, cx + maxR, cy + maxR)
            canvas.drawArc(rect, -90f, 360f * phaseProgress.coerceIn(0f, 1f), false, arcPaint)
        }
    }

    private fun drawBoxFrame(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        maxR: Float,
        phase: BreathingPhase,
        progress: Float,
        breathScale: Float,
        isRunning: Boolean,
        accentColor: Int,
    ) {
        val half = maxR * 0.88f
        val rect = RectF(cx - half, cy - half, cx + half, cy + half)

        // Inner glow orb
        val coreFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#CC141C24")
        }
        canvas.drawCircle(cx, cy, half * (0.52f + 0.24f * breathScale), coreFill)

        // Base square outline
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.parseColor("#324252")
        }
        canvas.drawRoundRect(rect, 24f, 24f, boxPaint)

        val blX = cx - half; val blY = cy + half
        val tlX = cx - half; val tlY = cy - half
        val trX = cx + half; val trY = cy - half
        val brX = cx + half; val brY = cy + half

        val p = if (isRunning) progress.coerceIn(0f, 1f) else 0f
        val (sx, sy, ex, ey) = when (phase) {
            BreathingPhase.INHALE -> Quad(blX, blY, tlX, tlY)
            BreathingPhase.HOLD_IN -> Quad(tlX, tlY, trX, trY)
            BreathingPhase.EXHALE -> Quad(trX, trY, brX, brY)
            BreathingPhase.HOLD_OUT -> Quad(brX, brY, blX, blY)
        }
        val tx = sx + (ex - sx) * p
        val ty = sy + (ey - sy) * p

        if (isRunning) {
            val activeLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 6.5f
                strokeCap = Paint.Cap.ROUND
                color = accentColor
            }
            canvas.drawLine(sx, sy, tx, ty, activeLine)
        }

        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(accentColor, 95)
        }
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
        }
        canvas.drawCircle(tx, ty, 14f, halo)
        canvas.drawCircle(tx, ty, 7f, dot)
    }

    private data class Quad(val x1: Float, val y1: Float, val x2: Float, val y2: Float)

    private fun smoothStep(t: Float): Float = t * t * (3f - 2f * t)

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
}
