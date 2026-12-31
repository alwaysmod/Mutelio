package com.alwaysmod.mutelio.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.alwaysmod.mutelio.R

/**
 * Carries out an alarm's or a notification button's change. Android 17 ignores a ringer change from
 * an app with no screen or foreground service, so this is one for as long as the change takes.
 */
class RingerService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        foreground()
        intent?.action?.let { apply(this, it, intent.getIntExtra(AlarmReceiver.ATTEMPT, 0)) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf(startId)
        return START_NOT_STICKY
    }

    /** Android holds this back for ten seconds, so it is gone before it would show. */
    private fun foreground() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Changing the ringer", NotificationManager.IMPORTANCE_MIN)
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_status)
            .setContentTitle("Changing the ringer")
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(ID, notification)
        }
    }

    companion object {
        private const val CHANNEL = "ringer"
        /** The countdown is notification 1 and updates are 2; sharing one would remove the other. */
        private const val ID = 3

        fun run(context: Context, action: String, attempt: Int = 0) {
            try {
                context.startForegroundService(
                    Intent(context, RingerService::class.java).setAction(action).putExtra(AlarmReceiver.ATTEMPT, attempt)
                )
            } catch (e: IllegalStateException) {
                // Refused: still keep the timers and countdown right. An ignored change is retried.
                Log.w("Mutelio", "Cannot start the ringer service", e)
                apply(context, action, attempt)
            }
        }

        private fun apply(context: Context, action: String, attempt: Int) {
            when (action) {
                AlarmReceiver.BOUNDARY -> Engine.sync(context)
                AlarmReceiver.RETRY -> Engine.sync(context, attempt = attempt)
                AlarmReceiver.EXTEND -> Engine.extend(context, 15)
                AlarmReceiver.END_NOW -> Engine.endNow(context)
                AlarmReceiver.INDEFINITE -> Engine.makeEndless(context)
            }
        }
    }
}
