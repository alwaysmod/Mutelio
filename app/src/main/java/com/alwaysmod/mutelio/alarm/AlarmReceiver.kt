package com.alwaysmod.mutelio.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            BOUNDARY -> Engine.sync(context)
            EXTEND -> Engine.extend(context, 15)
            END_NOW -> Engine.endNow(context)
        }
    }

    companion object {
        const val BOUNDARY = "com.alwaysmod.mutelio.BOUNDARY"
        const val EXTEND = "com.alwaysmod.mutelio.EXTEND"
        const val END_NOW = "com.alwaysmod.mutelio.END_NOW"
    }
}
