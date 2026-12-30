package com.alwaysmod.mutelio.quick

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.alwaysmod.mutelio.R
import com.alwaysmod.mutelio.core.QuickMute

/** The entries shown on a long press of the app icon. */
object QuickShortcuts {
    fun publish(context: Context) {
        val shortcuts = QuickMute.MINUTES.mapIndexed { rank, minutes ->
            ShortcutInfoCompat.Builder(context, "quick:$minutes")
                .setShortLabel("Silence ${QuickMute.long(minutes)}")
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut))
                .setRank(rank)
                .setIntent(
                    Intent(context, QuickMuteActivity::class.java)
                        .setAction(Intent.ACTION_VIEW)
                        .putExtra(QuickMuteActivity.MINUTES, minutes)
                )
                .build()
        }
        runCatching { ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts) }
    }
}
