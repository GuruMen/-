package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.model.BreathingPresetId
import com.example.model.formatHalfSecond
import com.example.session.BreathworkSessionRegistry
import com.example.viewmodel.MeditationUiState

/**
 * Large (~half-screen) interactive home screen widget for breathwork practices.
 * Supports live breathing progress visualization, 1-tap practice selection,
 * Play/Pause toggling, and Stop/Reset directly from the launcher desktop.
 */
class BreathingAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val state = BreathworkSessionRegistry.get(context).uiState.value
        val views = buildRemoteViews(context, state)
        for (appWidgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val session = BreathworkSessionRegistry.get(context)
        when (intent.action) {
            ACTION_TOGGLE_PLAY_PAUSE -> {
                session.toggleBreathing()
            }
            ACTION_STOP -> {
                session.resetBreathing()
            }
            ACTION_SELECT_PRESET -> {
                val presetName = intent.getStringExtra(EXTRA_PRESET_NAME)
                val preset = presetName?.let {
                    runCatching { BreathingPresetId.valueOf(it) }.getOrNull()
                }
                if (preset != null) {
                    session.selectPreset(preset)
                }
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.example.widget.ACTION_TOGGLE_PLAY_PAUSE"
        const val ACTION_STOP = "com.example.widget.ACTION_STOP"
        const val ACTION_SELECT_PRESET = "com.example.widget.ACTION_SELECT_PRESET"
        const val EXTRA_PRESET_NAME = "extra_preset_name"

        private val COLOR_CHIP_SELECTED_TEXT = Color.parseColor("#EDD09B")
        private val COLOR_CHIP_UNSELECTED_TEXT = Color.parseColor("#98A7B5")

        fun updateAllWidgets(context: Context, state: MeditationUiState) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx) ?: return
            val component = ComponentName(appCtx, BreathingAppWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            val views = buildRemoteViews(appCtx, state)
            for (id in ids) {
                manager.updateAppWidget(id, views)
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val manager = AppWidgetManager.getInstance(context) ?: return false
            if (!manager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, BreathingAppWidgetProvider::class.java)
            return manager.requestPinAppWidget(provider, null, null)
        }

        private fun buildRemoteViews(context: Context, state: MeditationUiState): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_breathing)
            val settings = state.settings
            val breathing = state.breathing

            // Header: Practice title, phase pattern, and live daily total
            views.setTextViewText(
                R.id.widget_practice_title,
                context.getString(settings.selectedPreset.titleRes),
            )
            val patternStr = buildPatternSummary(context, settings.inhaleSec, settings.holdInSec, settings.exhaleSec, settings.holdOutSec)
            views.setTextViewText(R.id.widget_practice_pattern, patternStr)

            val todaySec = state.dailyProgress.todaySeconds + state.liveUnflushedPracticeSec
            views.setTextViewText(
                R.id.widget_daily_badge,
                context.getString(R.string.widget_today_format, formatWidgetDuration(context, todaySec)),
            )

            // Centerpiece Live Breathing Visual Bitmap
            val visualBitmap = WidgetBreathingRenderer.render(context, state)
            views.setImageViewBitmap(R.id.widget_breathing_visual, visualBitmap)

            // Horizontal Phase Progress Bar
            val progressInt = if (breathing.isRunning) {
                (breathing.phaseProgress.coerceIn(0f, 1f) * 1000f).toInt()
            } else {
                0
            }
            views.setProgressBar(R.id.widget_phase_progress, 1000, progressInt, false)

            // Practice Selector Chips (highlight active + attach click PendingIntents)
            bindPresetChip(views, context, R.id.widget_chip_coherent, BreathingPresetId.COHERENT, settings.selectedPreset, 101)
            bindPresetChip(views, context, R.id.widget_chip_box, BreathingPresetId.BOX, settings.selectedPreset, 102)
            bindPresetChip(views, context, R.id.widget_chip_478, BreathingPresetId.RELAX_478, settings.selectedPreset, 103)
            bindPresetChip(views, context, R.id.widget_chip_resonant, BreathingPresetId.RESONANT_46, settings.selectedPreset, 104)
            bindPresetChip(views, context, R.id.widget_chip_energize, BreathingPresetId.ENERGIZE, settings.selectedPreset, 105)

            // Transport Controls: Start / Pause / Resume + Stop
            val playPauseLabel = when {
                breathing.isRunning -> context.getString(R.string.breathing_pause)
                breathing.completedCycles > 0 && !breathing.isCompleted -> context.getString(R.string.breathing_resume)
                else -> context.getString(R.string.breathing_start)
            }
            views.setTextViewText(R.id.widget_btn_play_pause, playPauseLabel)

            views.setOnClickPendingIntent(
                R.id.widget_btn_play_pause,
                actionBroadcastIntent(context, ACTION_TOGGLE_PLAY_PAUSE, requestCode = 201),
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_stop,
                actionBroadcastIntent(context, ACTION_STOP, requestCode = 202),
            )

            // Tap header or centerpiece to open the full app
            val openAppIntent = PendingIntent.getActivity(
                context,
                300,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_header, openAppIntent)
            views.setOnClickPendingIntent(R.id.widget_breathing_visual, openAppIntent)

            return views
        }

        private fun bindPresetChip(
            views: RemoteViews,
            context: Context,
            viewId: Int,
            preset: BreathingPresetId,
            activePreset: BreathingPresetId,
            requestCode: Int,
        ) {
            val isSelected = preset == activePreset
            views.setInt(
                viewId,
                "setBackgroundResource",
                if (isSelected) R.drawable.widget_chip_selected else R.drawable.widget_chip_unselected,
            )
            views.setTextColor(
                viewId,
                if (isSelected) COLOR_CHIP_SELECTED_TEXT else COLOR_CHIP_UNSELECTED_TEXT,
            )

            val intent = Intent(context, BreathingAppWidgetProvider::class.java).apply {
                action = ACTION_SELECT_PRESET
                putExtra(EXTRA_PRESET_NAME, preset.name)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(viewId, pi)
        }

        private fun actionBroadcastIntent(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, BreathingAppWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun buildPatternSummary(
            context: Context,
            inhale: Float,
            holdIn: Float,
            exhale: Float,
            holdOut: Float,
        ): String {
            val parts = listOf(inhale, holdIn, exhale, holdOut)
                .filter { it > 0f }
                .map { formatHalfSecond(it) }
            return "${parts.joinToString("–")} ${context.getString(R.string.breathing_sec_short)}"
        }

        private fun formatWidgetDuration(context: Context, totalSeconds: Int): String {
            val sec = totalSeconds.coerceAtLeast(0)
            val m = sec / 60
            val s = sec % 60
            val minUnit = context.getString(R.string.progress_min_unit)
            val secUnit = context.getString(R.string.progress_sec_unit)
            return when {
                m > 0 && s > 0 -> "$m $minUnit $s $secUnit"
                m > 0 -> "$m $minUnit"
                else -> "$s $secUnit"
            }
        }
    }
}
