package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.session.BreathworkSessionRegistry
import com.example.widget.BreathingAppWidgetProvider

/**
 * Lightweight mediaPlayback foreground service that keeps breathwork audio cues
 * and live home screen widget progress running smoothly when the user returns to
 * the launcher to watch the widget. Automatically stops as soon as practice pauses or stops.
 */
class BreathworkForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_SERVICE) {
            stopSelfSafely()
            return START_NOT_STICKY
        }

        ensureNotificationChannel()
        val notification = buildNotification()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Throwable) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun stopSelfSafely() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (_: Throwable) {
        }
        stopSelf()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.fgs_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = getString(R.string.fgs_channel_desc)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(): Notification {
        val state = BreathworkSessionRegistry.get(applicationContext).uiState.value
        val presetName = getString(state.settings.selectedPreset.titleRes)

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val pauseIntent = PendingIntent.getBroadcast(
            this,
            1,
            Intent(this, BreathingAppWidgetProvider::class.java).apply {
                action = BreathingAppWidgetProvider.ACTION_TOGGLE_PLAY_PAUSE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = PendingIntent.getBroadcast(
            this,
            2,
            Intent(this, BreathingAppWidgetProvider::class.java).apply {
                action = BreathingAppWidgetProvider.ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.fgs_notification_title))
            .setContentText(presetName)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.breathing_pause), pauseIntent)
            .addAction(0, getString(R.string.widget_stop), stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "dykhanie_breathwork_playback"
        private const val NOTIFICATION_ID = 4102
        private const val ACTION_START_SERVICE = "com.example.service.START"
        private const val ACTION_STOP_SERVICE = "com.example.service.STOP"

        fun sync(context: Context, shouldRun: Boolean) {
            val appCtx = context.applicationContext
            if (shouldRun) {
                val intent = Intent(appCtx, BreathworkForegroundService::class.java).apply {
                    action = ACTION_START_SERVICE
                }
                try {
                    ContextCompat.startForegroundService(appCtx, intent)
                } catch (_: Throwable) {
                    // Best-effort when background start restrictions apply
                }
            } else {
                val intent = Intent(appCtx, BreathworkForegroundService::class.java)
                try {
                    appCtx.stopService(intent)
                } catch (_: Throwable) {
                }
            }
        }
    }
}
