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

    fun available(context: Context, version: String) =
        post(context, "Mutelio $version is ready", "Tap to install it.")

    fun updated(context: Context) =
        post(context, "Mutelio updated to ${BuildConfig.VERSION_NAME}", "Tap to open it again.")

    fun clear(context: Context) = NotificationManagerCompat.from(context).cancel(ID)

    private fun post(context: Context, title: String, text: String) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "App updates", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context, 4, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_status)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(ID, notification)
        } catch (_: SecurityException) {
        }
    }
}
