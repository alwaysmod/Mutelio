package com.alwaysmod.mutelio.core

enum class Ringer { NORMAL, VIBRATE, SILENT }

/** What Mutelio remembers while it holds the ringer. */
data class RingerState(
    val applied: Ringer? = null,
    val activeIds: Set<String> = emptySet(),
    /** A timer ran out but the switch to sound has not taken effect yet, so the buzz is still due. */
    val ranOut: Boolean = false,
)

data class RingerChange(val set: Ringer?, val state: RingerState, val buzz: Boolean = false)

object RingerPlan {
    /**
     * What to remember once [change] has been asked for and the ringer reads [actual]. Android can
     * ignore a change without saying so; then [before] is kept and the change is tried again.
     */
    fun settle(before: RingerState, change: RingerChange, actual: Ringer) =
        if (change.set == null || change.set == actual) change.state else before.copy(ranOut = change.buzz)

    /** [ranOut]: a timer reached its end, rather than being ended or removed by hand. */
    fun reconcile(
        desired: Mode?,
        activeIds: Set<String>,
        current: Ringer,
        state: RingerState,
        ranOut: Boolean = false,
    ): RingerChange {
        val applied = state.applied
        if (desired == null) {
            if (applied == null) return RingerChange(null, RingerState())
            // Sound always comes back on, whatever the ringer was before or was changed to since.
            val set = Ringer.NORMAL.takeIf { current != it }
            return RingerChange(set, RingerState(), buzz = ranOut || state.ranOut)
        }
        val wanted = if (desired == Mode.SILENT) Ringer.SILENT else Ringer.VIBRATE
        val newTimer = applied == null || (activeIds - state.activeIds).isNotEmpty()
        val modeChanged = applied != wanted && current == applied
        val set = wanted.takeIf { (newTimer || modeChanged) && current != wanted }
        return RingerChange(set, RingerState(wanted, activeIds))
    }
}
