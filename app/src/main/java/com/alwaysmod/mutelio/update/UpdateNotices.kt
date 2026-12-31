package com.alwaysmod.mutelio.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.alwaysmod.mutelio.BuildConfig
import com.alwaysmod.mutelio.MainActivity
import com.alwaysmod.mutelio.R

object UpdateNotices {
    private const val CHANNEL = "updates"
    private const val ID = 2
    /** The notification's Update button: opens the app, which downloads straight away. */
    const val ACTION_INSTALL = "com.alwaysmod.mutelio.INSTALL_UPDATE"

    /** False if notifications are off. */
    fun available(context: Context, version: String): Boolean {
        val install = PendingIntent.getActivity(
            context, 5, Intent(context, MainActivity::class.java).setAction(ACTION_INSTALL), PendingIntent.FLAG_IMMUTABLE,
        )
        return post(context, "Mutelio $version is ready", "Tap Update to install it.", NotificationCompat.Action(0, "Update", install))
    }

    fun updated(context: Context) =
        post(context, "Mutelio updated to ${BuildConfig.VERSION_NAME}", "Tap to open it again.")

    fun clear(context: Context) = NotificationManagerCompat.from(context).cancel(ID)

    private fun post(context: Context, title: String, text: String, action: NotificationCompat.Action? = null): Boolean {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "App updates", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context, 4, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_status)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .apply { action?.let(::addAction) }
            .build()
        try {
            manager.notify(ID, notification)
            return true
        } catch (_: SecurityException) {
            return false
        }
    }
}
