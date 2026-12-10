package com.example.productivityautopilot.notification

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object FocusAlarmSoundManager {
    private var ringtone: Ringtone? = null
    var isPlaying: Boolean = false
        private set

    @SuppressLint("MissingPermission")
    fun playAlarm(context: Context) {
        if (isPlaying) return
        try {
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            ringtone = RingtoneManager.getRingtone(context, alarmUri).apply {
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                play()
            }
            isPlaying = true
        } catch (e: Exception) {
            // Fallback
        }

        // Trigger vibration
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val pattern = longArrayOf(0, 500, 500, 500, 500, 1000)
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(2000)
            }
        } catch (e: Exception) {
            // Fallback
        }
    }

    fun stopAlarm() {
        try {
            ringtone?.stop()
            ringtone = null
            isPlaying = false
        } catch (e: Exception) {
            // Fallback
        }
    }
}
