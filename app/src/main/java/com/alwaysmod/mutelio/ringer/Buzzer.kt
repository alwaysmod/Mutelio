package com.alwaysmod.mutelio.ringer

import android.content.Context
import android.media.AudioAttributes
import android.os.VibrationEffect
import android.os.VibratorManager

/** The two short buzzes that say a timer ran out. */
class Buzzer(context: Context) {
    private val vibrator = context.getSystemService(VibratorManager::class.java).defaultVibrator

    fun twice() {
        // Marked as an alarm so that Do Not Disturb normally lets it through.
        val alarm = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
        // Wait, buzz, wait, buzz, in milliseconds; -1 means don't repeat.
        @Suppress("DEPRECATION") // The replacement needs Android 13.
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 200, 150, 200), -1), alarm)
    }
}
