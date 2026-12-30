package com.alwaysmod.mutelio.core

/** What Mutelio asks for on first launch, in the order it asks. */
enum class SetupStep { DoNotDisturb, Notifications, Calendar, Updates, LiveUpdates }

object Setup {
    /** The first step after [after] that isn't allowed yet; null when there's nothing left to ask. */
    fun next(after: SetupStep?, granted: (SetupStep) -> Boolean): SetupStep? =
        SetupStep.entries.drop(after?.let { it.ordinal + 1 } ?: 0).firstOrNull { !granted(it) }
}
