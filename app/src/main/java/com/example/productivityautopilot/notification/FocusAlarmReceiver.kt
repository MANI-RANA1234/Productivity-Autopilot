package com.example.productivityautopilot.notification

import android.R
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.productivityautopilot.MainActivity

class FocusAlarmReceiver : BroadcastReceiver() {
    companion object {
        const val ALARM_CHANNEL_ID = "productivity_autopilot_alarm_channel"
        const val ALARM_NOTIFICATION_ID = 3001
        const val ACTION_STOP_ALARM = "com.example.productivityautopilot.ACTION_STOP_ALARM"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_STOP_ALARM) {
            FocusAlarmSoundManager.stopAlarm()
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(ALARM_NOTIFICATION_ID)
            return
        }

        val settings = SettingsManager(context)
        val now = System.currentTimeMillis()

        // Immediately persist pending completion state
        if (settings.pendingSessionStatus != "AWAITING_LOG") {
            val totalSecs = settings.timerTotalDurationSeconds
            val elapsedSecs = totalSecs.coerceAtLeast(1L)
            val actualMins = ((elapsedSecs + 30) / 60).toInt().coerceAtLeast(1)
            val estimatedMins = (totalSecs / 60).toInt().coerceAtLeast(1)
            val startTime = if (settings.timerTargetEndTimeMillis > 0) {
                settings.timerTargetEndTimeMillis - (totalSecs * 1000L)
            } else now - (totalSecs * 1000L)

            settings.pendingSessionStatus = "AWAITING_LOG"
            settings.pendingSessionId = now.toString()
            settings.pendingTaskId = settings.timerTaskIdSaved ?: "STANDALONE_POMODORO"
            settings.pendingStartTime = startTime
            settings.pendingEndTime = now
            settings.pendingActualMinutes = actualMins
            settings.pendingEstimatedMinutes = estimatedMins
            settings.pendingCompletedAt = now
            settings.timerStateSaved = "COMPLETED_AWAITING_LOG"
        }

        // Play audible alarm ringtone & vibration
        FocusAlarmSoundManager.playAlarm(context)

        // Show High Priority Ongoing Alarm Notification
        showAlarmNotification(context)
    }

    private fun showAlarmNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                ALARM_CHANNEL_ID,
                "Focus Session Completion Alarm",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Audible alerts when focus countdown reaches zero"
                setSound(alarmUri, audioAttributes)
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_OPEN_FOCUS_SUMMARY", true)
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            101,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopAlarmIntent = Intent(context, FocusAlarmReceiver::class.java).apply {
            action = ACTION_STOP_ALARM
        }
        val stopAlarmPendingIntent = PendingIntent.getBroadcast(
            context,
            102,
            stopAlarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Focus Session Complete! 🔔")
            .setContentText("Your focus timer has ended. Tap to record your activity.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(openAppPendingIntent)
            .setFullScreenIntent(openAppPendingIntent, true)
            .addAction(
                R.drawable.ic_menu_close_clear_cancel,
                "Stop Alarm",
                stopAlarmPendingIntent
            )
            .setOngoing(true)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(ALARM_NOTIFICATION_ID, notification)
    }
}
