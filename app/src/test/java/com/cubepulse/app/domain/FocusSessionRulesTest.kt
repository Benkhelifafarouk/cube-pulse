package com.cubepulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusSessionRulesTest {

    @Test
    fun `task title is trimmed and limited to 80 characters`() {
        assertEquals("Write release notes", FocusSessionRules.sanitizeTitle("  Write release notes  "))
        val longTitle = "a".repeat(120)
        assertEquals(80, FocusSessionRules.sanitizeTitle(longTitle).length)
        assertEquals(80, FocusSessionRules.limitInput(longTitle).length)
    }

    @Test
    fun `display title is null for blank input`() {
        assertNull(FocusSessionRules.displayTaskTitle("   "))
        assertEquals("Deep work", FocusSessionRules.displayTaskTitle("  Deep work "))
    }

    @Test
    fun `check in is only asked when enabled and a task label exists`() {
        assertTrue(FocusSessionRules.shouldAskCheckIn(checkInEnabled = true, taskTitle = "Read chapter 4"))
        assertFalse(FocusSessionRules.shouldAskCheckIn(checkInEnabled = false, taskTitle = "Read chapter 4"))
        assertFalse(FocusSessionRules.shouldAskCheckIn(checkInEnabled = true, taskTitle = "   "))
        assertFalse(FocusSessionRules.shouldAskCheckIn(checkInEnabled = false, taskTitle = ""))
    }

    @Test
    fun `check in results are distinct and cover both answers`() {
        assertEquals(listOf(CheckInResult.DONE, CheckInResult.NOT_YET), CheckInResult.entries)
    }
}
