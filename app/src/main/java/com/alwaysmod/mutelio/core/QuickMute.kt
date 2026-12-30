package com.alwaysmod.mutelio.core

/** The one-tap lengths, offered on the home screen, the app icon and the Quick Settings tile. */
object QuickMute {
    /** In place of a length: quiet until turned off. */
    const val ENDLESS = -1

    val MINUTES = listOf(5, 15, 30, 60, ENDLESS)

    fun short(minutes: Int) = when {
        minutes == ENDLESS -> "\u221e"
        minutes < 60 -> "${minutes}m"
        else -> "${minutes / 60}h"
    }

    fun long(minutes: Int) = when {
        minutes == ENDLESS -> "until off"
        minutes < 60 -> "$minutes min"
        else -> "${minutes / 60} hour"
    }

    /** Exact from [now], not rounded to the dial's five-minute marks. */
    fun session(now: Long, minutes: Int, mode: Mode) =
        Session(
            "timer:$now", now,
            if (minutes == ENDLESS) TimeRules.FOREVER else now + minutes * TimeRules.MINUTE,
            mode, "",
        )
}
