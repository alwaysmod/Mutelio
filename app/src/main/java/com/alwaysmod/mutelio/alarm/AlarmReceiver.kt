package com.alwaysmod.mutelio.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.alwaysmod.mutelio.data.SessionStore
import com.alwaysmod.mutelio.live.LiveCountdown

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Redraws the countdown only, so a ringer changed by hand is left alone.
        if (intent.action == TICK) {
            LiveCountdown.update(context, SessionStore(context).sessions, System.currentTimeMillis())
        } else {
            intent.action?.let { RingerService.run(context, it, intent.getIntExtra(ATTEMPT, 0)) }
        }
    }

    companion object {
        const val BOUNDARY = "com.alwaysmod.mutelio.BOUNDARY"
        /** The ringer ignored the last change. */
        const val RETRY = "com.alwaysmod.mutelio.RETRY"
        const val ATTEMPT = "attempt"
        const val TICK = "com.alwaysmod.mutelio.TICK"
        const val EXTEND = "com.alwaysmod.mutelio.EXTEND"
        const val END_NOW = "com.alwaysmod.mutelio.END_NOW"
        const val INDEFINITE = "com.alwaysmod.mutelio.INDEFINITE"
    }
}
