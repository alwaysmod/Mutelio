package com.alwaysmod.mutelio.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.alwaysmod.mutelio.update.UpdateNotices
import com.alwaysmod.mutelio.update.UpdateJob

/** Alarms are lost on reboot and update, and shift with the clock, so set them up again. */
class RearmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        RingerService.run(context, AlarmReceiver.BOUNDARY)
        UpdateJob.schedule(context)
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) UpdateNotices.updated(context)
    }
}
