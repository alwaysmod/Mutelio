package com.alwaysmod.mutelio.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SetupTest {
    @Test fun `asks for the required access first`() {
        assertEquals(SetupStep.DoNotDisturb, Setup.next(null) { false })
    }

    @Test fun `skips what is already allowed`() {
        val granted = setOf(SetupStep.DoNotDisturb, SetupStep.Calendar)
        assertEquals(SetupStep.Notifications, Setup.next(null) { it in granted })
        assertEquals(SetupStep.Updates, Setup.next(SetupStep.Notifications) { it in granted })
    }

    @Test fun `moves on after a refusal and never goes back`() {
        assertEquals(SetupStep.Notifications, Setup.next(SetupStep.DoNotDisturb) { false })
        assertNull(Setup.next(SetupStep.entries.last()) { false })
    }

    @Test fun `is finished when everything is allowed`() {
        assertNull(Setup.next(null) { true })
    }
}
