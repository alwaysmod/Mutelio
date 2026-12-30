package com.alwaysmod.mutelio.ringer

import android.content.Context
import android.media.AudioAttributes
import android.os.VibrationEffect
import android.os.VibratorManager

/** The short buzz that says a timer ran out. */
class Buzzer(context: Context) {
    private val vibrator = context.getSystemService(VibratorManager::class.java).defaultVibrator

    fun once() {
        // Marked as an alarm so that Do Not Disturb normally lets it through.
        val alarm = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
        @Suppress("DEPRECATION") // The replacement needs Android 13.
        vibrator.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE), alarm)
    }
}
