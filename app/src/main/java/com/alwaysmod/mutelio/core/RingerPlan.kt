package com.alwaysmod.mutelio.core

enum class Ringer { NORMAL, VIBRATE, SILENT }

/** What Mutelio remembers while it holds the ringer. */
data class RingerState(
    val previous: Ringer? = null,
    val applied: Ringer? = null,
    val activeIds: Set<String> = emptySet(),
)

data class RingerChange(val set: Ringer?, val state: RingerState)

object RingerPlan {
    fun reconcile(desired: Mode?, activeIds: Set<String>, current: Ringer, state: RingerState): RingerChange {
        val applied = state.applied
        if (desired == null) {
            // Restore only if the ringer is still how we left it; otherwise the user's choice stands.
            val restore = state.previous.takeIf { current == applied }
            return RingerChange(restore, RingerState())
        }
        val wanted = if (desired == Mode.SILENT) Ringer.SILENT else Ringer.VIBRATE
        val newTimer = applied == null || (activeIds - state.activeIds).isNotEmpty()
        val modeChanged = applied != wanted && current == applied
        val set = wanted.takeIf { (newTimer || modeChanged) && current != wanted }
        return RingerChange(set, RingerState(state.previous ?: current, wanted, activeIds))
    }
}
