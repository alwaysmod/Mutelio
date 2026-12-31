package com.alwaysmod.mutelio.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RingerPlanTest {
    private val idle = RingerState()
    private fun held(applied: Ringer, vararg ids: String) = RingerState(applied, ids.toSet())

    private fun end(current: Ringer = Ringer.SILENT, ranOut: Boolean = true, state: RingerState = held(Ringer.SILENT, "a")) =
        RingerPlan.reconcile(null, emptySet(), current, state, ranOut)

    @Test fun `starting sets the timer's mode`() {
        val r = RingerPlan.reconcile(Mode.SILENT, setOf("a"), Ringer.VIBRATE, idle)
        assertEquals(Ringer.SILENT, r.set)
        assertEquals(held(Ringer.SILENT, "a"), r.state)
    }

    @Test fun `running out turns sound on and buzzes`() {
        val r = end()
        assertEquals(Ringer.NORMAL, r.set)
        assertTrue(r.buzz)
        assertEquals(idle, r.state)
    }

    @Test fun `ending early turns sound on without buzzing`() {
        val r = end(ranOut = false)
        assertEquals(Ringer.NORMAL, r.set)
        assertFalse(r.buzz)
    }

    @Test fun `ending turns sound on even if the user changed the mode`() {
        assertEquals(Ringer.NORMAL, end(current = Ringer.VIBRATE).set)
    }

    @Test fun `running out still buzzes when sound is already on`() {
        val r = end(current = Ringer.NORMAL)
        assertEquals(null, r.set)
        assertTrue(r.buzz)
    }

    @Test fun `with no timer the ringer is left alone`() {
        val r = RingerPlan.reconcile(null, emptySet(), Ringer.VIBRATE, idle, ranOut = false)
        assertEquals(null, r.set)
        assertFalse(r.buzz)
    }

    @Test fun `re-running without a new timer does not fight the user`() {
        val r = RingerPlan.reconcile(Mode.SILENT, setOf("a"), Ringer.NORMAL, held(Ringer.SILENT, "a"))
        assertEquals(null, r.set)
    }

    @Test fun `a new timer applies even after the user changed the mode`() {
        val r = RingerPlan.reconcile(Mode.SILENT, setOf("a", "b"), Ringer.NORMAL, held(Ringer.SILENT, "a"))
        assertEquals(Ringer.SILENT, r.set)
    }

    @Test fun `silent ending inside a vibrate timer drops to vibrate without buzzing`() {
        val r = RingerPlan.reconcile(Mode.VIBRATE, setOf("a"), Ringer.SILENT, held(Ringer.SILENT, "a", "b"), ranOut = true)
        assertEquals(Ringer.VIBRATE, r.set)
        assertFalse(r.buzz)
    }

    @Test fun `an ignored switch to sound is tried again and still buzzes`() {
        val before = held(Ringer.SILENT, "a")
        val change = end(state = before)
        val kept = RingerPlan.settle(before, change, actual = Ringer.SILENT)
        val retry = end(ranOut = false, state = kept)
        assertEquals(Ringer.NORMAL, retry.set)
        assertTrue(retry.buzz)
    }

    @Test fun `a start the system ignored is tried again`() {
        val change = RingerPlan.reconcile(Mode.SILENT, setOf("a"), Ringer.NORMAL, idle)
        assertEquals(idle, RingerPlan.settle(idle, change, actual = Ringer.NORMAL))
    }

    @Test fun `a change that took effect is remembered`() {
        val change = RingerPlan.reconcile(Mode.SILENT, setOf("a"), Ringer.NORMAL, idle)
        assertEquals(change.state, RingerPlan.settle(idle, change, actual = Ringer.SILENT))
    }

    @Test fun `a change that was ignored is tried again a few times`() {
        val change = RingerChange(Ringer.NORMAL, RingerState())
        assertEquals(1, RingerPlan.nextAttempt(change, Ringer.SILENT, 0))
        assertEquals(null, RingerPlan.nextAttempt(change, Ringer.SILENT, RingerPlan.MAX_RETRIES))
        assertEquals(null, RingerPlan.nextAttempt(change, Ringer.NORMAL, 0))
        assertEquals(null, RingerPlan.nextAttempt(RingerChange(null, RingerState()), Ringer.SILENT, 0))
    }
}
