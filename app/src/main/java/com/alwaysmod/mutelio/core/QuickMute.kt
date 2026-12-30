package com.alwaysmod.mutelio.core

/** The one-tap lengths, offered on the home screen, the app icon and the Quick Settings tile. */
object QuickMute {
    val MINUTES = listOf(5, 15, 30, 60)

    fun short(minutes: Int) = if (minutes < 60) "${minutes}m" else "${minutes / 60}h"

    fun long(minutes: Int) = if (minutes < 60) "$minutes min" else "${minutes / 60} hour"

    /** Exact from [now], not rounded to the dial's five-minute marks. */
    fun session(now: Long, minutes: Int, mode: Mode) =
        Session("timer:$now", now, now + minutes * TimeRules.MINUTE, mode, "")
}
