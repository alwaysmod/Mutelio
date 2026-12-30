package com.alwaysmod.mutelio.live

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.alwaysmod.mutelio.MainActivity
import com.alwaysmod.mutelio.R
import com.alwaysmod.mutelio.alarm.AlarmReceiver
import com.alwaysmod.mutelio.core.Mode
import com.alwaysmod.mutelio.core.Session
import com.alwaysmod.mutelio.core.Sessions
import com.alwaysmod.mutelio.core.TimeRules

/**
 * The ongoing countdown: an Android 16 Live Update, plus the extras Samsung's One UI reads for its
 * status chip and Now Bar. The system draws the ticking time, so Mutelio never wakes to update it.
 */
object LiveCountdown {
    private const val CHANNEL = "countdown"
    private const val ID = 1

    fun update(context: Context, all: List<Session>, now: Long) {
        val manager = NotificationManagerCompat.from(context)
        val end = Sessions.blockEnd(all, now)
        if (end == null) {
            manager.cancel(ID)
            return
        }
        if (!manager.areNotificationsEnabled()) return

        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Countdown while silenced", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { setSound(null, null); enableVibration(false) }
        )

        val silent = Sessions.desiredMode(all, now) == Mode.SILENT
        val title = "${if (silent) "Silent" else "Vibrate"} until ${TimeRules.format(end)}"
        val text = if (silent) "Then back to how it was. Alarms still sound." else "Then back to how it was."
        val color = if (silent) 0xFF0F8F72.toInt() else 0xFF3563C9.toInt()

        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_status)
            .setContentTitle(title)
            .setContentText(text)
            .setColor(color)
            .setWhen(end)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            // Same category LivePush uses successfully on One UI.
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setRequestPromotedOngoing(true)
            .setContentIntent(
                PendingIntent.getActivity(context, 1, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            )
            .addAction(0, "Add 15 min", action(context, AlarmReceiver.EXTEND, 2))
            .addAction(0, "End now", action(context, AlarmReceiver.END_NOW, 3))
            .addExtras(samsungExtras(title, text, color, end))
            .build()
        markOngoingActivity(notification)

        try {
            manager.notify(ID, notification)
        } catch (_: SecurityException) {
        }
    }

    private fun action(context: Context, action: String, code: Int) = PendingIntent.getBroadcast(
        context, code,
        Intent(context, AlarmReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE,
    )

    private fun samsungExtras(title: String, text: String, color: Int, end: Long) = Bundle().apply {
        putInt("android.ongoingActivityNoti.style", 1)
        putInt("android.ongoingActivityNoti.chipBgColor", color)
        putCharSequence("android.ongoingActivityNoti.primaryInfo", title)
        putCharSequence("android.ongoingActivityNoti.secondaryInfo", text)
        putCharSequence("android.ongoingActivityNoti.nowbarPrimaryInfo", title)
        putCharSequence("android.ongoingActivityNoti.nowbarSecondaryInfo", "Mutelio")
        putLong("android.ongoingActivityChronometerBase", end)
        putBoolean("android.ongoingActivityChronometerCountdown", true)
        putBoolean("android.ongoingActivityChronometerStart", true)
    }

    /** Samsung-only hidden flags. Does nothing on other phones, or if a future release blocks it. */
    private fun markOngoingActivity(notification: Notification) {
        try {
            val field = Notification::class.java.getDeclaredField("semFlags")
            field.isAccessible = true
            field.setInt(notification, field.getInt(notification) or 0x40 or 0x8000)
        } catch (_: ReflectiveOperationException) {
        }
    }
}
