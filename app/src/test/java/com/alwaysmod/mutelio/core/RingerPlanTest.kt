package com.alwaysmod.mutelio.core

import org.junit.Assert.assertEquals
import org.junit.Test

class RingerPlanTest {
    private val idle = RingerState()
    private fun held(prev: Ringer, applied: Ringer, vararg ids: String) = RingerState(prev, applied, ids.toSet())

    @Test fun `starting remembers the previous mode`() {
        val r = RingerPlan.reconcile(Mode.SILENT, setOf("a"), Ringer.VIBRATE, idle)
        assertEquals(Ringer.SILENT, r.set)
        assertEquals(held(Ringer.VIBRATE, Ringer.SILENT, "a"), r.state)
    }

    @Test fun `ending restores the previous mode`() {
        val r = RingerPlan.reconcile(null, emptySet(), Ringer.SILENT, held(Ringer.VIBRATE, Ringer.SILENT, "a"))
        assertEquals(Ringer.VIBRATE, r.set)
        assertEquals(idle, r.state)
    }

    @Test fun `ending leaves a mode the user changed`() {
        val r = RingerPlan.reconcile(null, emptySet(), Ringer.NORMAL, held(Ringer.VIBRATE, Ringer.SILENT, "a"))
        assertEquals(null, r.set)
        assertEquals(idle, r.state)
    }

    @Test fun `re-running without a new timer does not fight the user`() {
        val r = RingerPlan.reconcile(Mode.SILENT, setOf("a"), Ringer.NORMAL, held(Ringer.VIBRATE, Ringer.SILENT, "a"))
        assertEquals(null, r.set)
    }

    @Test fun `a new timer applies even after the user changed the mode`() {
        val r = RingerPlan.reconcile(Mode.SILENT, setOf("a", "b"), Ringer.NORMAL, held(Ringer.VIBRATE, Ringer.SILENT, "a"))
        assertEquals(Ringer.SILENT, r.set)
        assertEquals(Ringer.VIBRATE, r.state.previous)
    }

    @Test fun `silent ending inside a vibrate timer drops to vibrate`() {
        val r = RingerPlan.reconcile(Mode.VIBRATE, setOf("a"), Ringer.SILENT, held(Ringer.NORMAL, Ringer.SILENT, "a", "b"))
        assertEquals(Ringer.VIBRATE, r.set)
        assertEquals(Ringer.NORMAL, r.state.previous)
    }
}
