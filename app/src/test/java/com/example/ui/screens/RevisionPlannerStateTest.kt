package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class RevisionPlannerStateTest {
    @Test
    fun dueSummaryMatchesActualTaskCount() {
        assertEquals("No topics are due today.", revisionDueSummary(0))
        assertEquals("1 topic is due for a 7-day memory retention refresh.", revisionDueSummary(1))
        assertEquals("3 topics are due for a 7-day memory retention refresh.", revisionDueSummary(3))
    }

    @Test
    fun negativeTaskCountFailsClosedToEmptyState() {
        assertEquals("No topics are due today.", revisionDueSummary(-1))
    }
}
