package com.alwaysmod.mutelio.quick

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.alwaysmod.mutelio.core.Sessions
import com.alwaysmod.mutelio.core.TimeRules
import com.alwaysmod.mutelio.data.SessionStore

/** The Quick Settings tile: lit while Mutelio is silencing, and a tap opens the length picker. */
class QuickMuteTile : TileService() {
    override fun onStartListening() {
        val tile = qsTile ?: return
        val end = Sessions.blockEnd(SessionStore(this).sessions, System.currentTimeMillis())
        tile.state = if (end == null) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        tile.subtitle = end?.let { if (it == TimeRules.FOREVER) "Until turned off" else "Until ${TimeRules.format(it)}" }
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        val intent = Intent(this, QuickMuteActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 5, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
