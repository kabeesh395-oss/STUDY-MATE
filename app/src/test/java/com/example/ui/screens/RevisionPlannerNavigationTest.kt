package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class RevisionPlannerNavigationTest {
    @Test
    fun remindersButtonTargetsNotificationInbox() {
        assertEquals("NOTIFICATIONS", REVISION_REMINDERS_ROUTE)
    }
}
