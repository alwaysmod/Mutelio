package com.alwaysmod.mutelio.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.alwaysmod.mutelio.data.SessionStore
import com.alwaysmod.mutelio.live.LiveCountdown

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            BOUNDARY -> Engine.sync(context)
            // Redraws the countdown only, so a ringer changed by hand is left alone.
            TICK -> LiveCountdown.update(context, SessionStore(context).sessions, System.currentTimeMillis())
            EXTEND -> Engine.extend(context, 15)
            END_NOW -> Engine.endNow(context)
            INDEFINITE -> Engine.makeEndless(context)
        }
    }

    companion object {
        const val BOUNDARY = "com.alwaysmod.mutelio.BOUNDARY"
        const val TICK = "com.alwaysmod.mutelio.TICK"
        const val EXTEND = "com.alwaysmod.mutelio.EXTEND"
        const val END_NOW = "com.alwaysmod.mutelio.END_NOW"
        const val INDEFINITE = "com.alwaysmod.mutelio.INDEFINITE"
    }
}
