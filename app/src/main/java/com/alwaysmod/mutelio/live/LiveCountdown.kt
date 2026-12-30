package com.alwaysmod.mutelio.live

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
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
import com.alwaysmod.mutelio.data.SessionStore

/**
 * The ongoing countdown: an Android 16 Live Update, plus the extras Samsung's One UI reads for its
 * status chip and Now Bar. The system draws the ticking time. The progress bar and "time left" are
 * redrawn each minute by an alarm that never wakes a sleeping phone.
 */
object LiveCountdown {
    private const val CHANNEL = "countdown"
    private const val ID = 1
    /** The app's button blue. */
    private const val BLUE = 0xFF2FA6EE.toInt()
    private const val TRACK = 0x40FFFFFF

    fun update(context: Context, all: List<Session>, now: Long) {
        val manager = NotificationManagerCompat.from(context)
        val store = SessionStore(context)
        val end = Sessions.blockEnd(all, now)
        if (end == null) {
            store.quietSince = null
            tick(context, null)
            manager.cancel(ID)
            return
        }
        val since = store.quietSince
            ?: Sessions.active(all, now).minOf { it.start }.also { store.quietSince = it }
        if (!manager.areNotificationsEnabled()) return

        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Countdown while silenced", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { setSound(null, null); enableVibration(false) }
        )

        val silent = Sessions.desiredMode(all, now) == Mode.SILENT
        val endless = end == TimeRules.FOREVER
        val verb = if (silent) "Silent" else "Vibrate"
        val title = "$verb until ${if (endless) "you turn it off" else TimeRules.format(end)}"
        val text = if (endless) "Since ${TimeRules.format(since)}" else "${TimeRules.left(end - now)} left"
        val face = Icon.createWithResource(context, R.drawable.ic_status)

        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_status)
            .setContentTitle(title)
            .setContentText(text)
            .setColor(BLUE)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            // One UI accepts this category for a live countdown.
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setRequestPromotedOngoing(true)
            .setContentIntent(
                PendingIntent.getActivity(context, 1, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            )

        // With no end there is nothing to count down, fill or extend.
        if (endless) {
            builder.setShowWhen(false)
                .setShortCriticalText("\u221e")
                .addAction(0, "Turn off", action(context, AlarmReceiver.END_NOW, 3))
                .addExtras(samsungExtras(title, text))
        } else {
            val progress = TimeRules.progress(since, end, now)
            builder.setStyle(
                NotificationCompat.ProgressStyle()
                    .addProgressSegment(NotificationCompat.ProgressStyle.Segment(1000).setColor(BLUE))
                    .setProgress(progress)
            )
                .setWhen(end)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .addAction(0, "Add 15 min", action(context, AlarmReceiver.EXTEND, 2))
                .addAction(0, "Indefinite", action(context, AlarmReceiver.INDEFINITE, 5))
                .addAction(0, "Cancel", action(context, AlarmReceiver.END_NOW, 3))
                .addExtras(samsungExtras(title, text))
                .addExtras(samsungProgress(progress, end, face))
        }
        val notification = builder.build()
        markOngoingActivity(notification)

        try {
            manager.notify(ID, notification)
        } catch (_: SecurityException) {
        }
        tick(context, if (endless) null else TimeRules.nextTick(end, now).takeIf { it < end })
    }

    /** RTC, not RTC_WAKEUP: with the screen off it waits until the phone is awake anyway. */
    private fun tick(context: Context, at: Long?) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = action(context, AlarmReceiver.TICK, 4)
        when {
            at == null -> alarms.cancel(intent)
            alarms.canScheduleExactAlarms() -> alarms.setExact(AlarmManager.RTC, at, intent)
            else -> alarms.set(AlarmManager.RTC, at, intent)
        }
    }

    private fun action(context: Context, action: String, code: Int) = PendingIntent.getBroadcast(
        context, code,
        Intent(context, AlarmReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE,
    )

    private fun samsungExtras(title: String, text: String) = Bundle().apply {
        putInt("android.ongoingActivityNoti.style", 1)
        putInt("android.ongoingActivityNoti.chipBgColor", BLUE)
        // Without this One UI leaves the buttons off its card (its own Do Not Disturb sets it).
        putInt("android.ongoingActivityNoti.actionType", 1)
        putCharSequence("android.ongoingActivityNoti.primaryInfo", title)
        putCharSequence("android.ongoingActivityNoti.secondaryInfo", text)
        putCharSequence("android.ongoingActivityNoti.nowbarPrimaryInfo", title)
        putCharSequence("android.ongoingActivityNoti.nowbarSecondaryInfo", text)
    }

    /** The bar and the ticking time, for a timer that ends. */
    private fun samsungProgress(progress: Int, end: Long, face: Icon) = Bundle().apply {
        putInt("android.ongoingActivityNoti.progress", progress)
        putInt("android.ongoingActivityNoti.progressMax", 1000)
        putInt("android.ongoingActivityNoti.progressSegments.progressColor", BLUE)
        // One segment for the whole track; the colour above fills the part that has passed.
        putParcelableArray("android.ongoingActivityNoti.progressSegments", arrayOf(Bundle().apply {
            putFloat("android.ongoingActivityNoti.progressSegments.segmentStart", 0f)
            putInt("android.ongoingActivityNoti.progressSegments.segmentColor", TRACK)
        }))
        // The marker that rides along the bar; One UI shows an arrow otherwise.
        putParcelable("android.ongoingActivityNoti.progressSegments.icon", face)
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
