package com.alwaysmod.mutelio.ringer

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import com.alwaysmod.mutelio.core.Ringer

class RingerController(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)

    /** "Do Not Disturb access": Android requires it to switch into or out of silent. */
    fun hasAccess() = notifications.isNotificationPolicyAccessGranted

    fun current(): Ringer = when (audio.ringerMode) {
        AudioManager.RINGER_MODE_SILENT -> Ringer.SILENT
        AudioManager.RINGER_MODE_VIBRATE -> Ringer.VIBRATE
        else -> Ringer.NORMAL
    }

    fun set(ringer: Ringer) {
        audio.ringerMode = when (ringer) {
            Ringer.SILENT -> AudioManager.RINGER_MODE_SILENT
            Ringer.VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
            Ringer.NORMAL -> AudioManager.RINGER_MODE_NORMAL
        }
    }
}
