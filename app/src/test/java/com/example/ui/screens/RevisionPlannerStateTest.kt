package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class RevisionPlannerStateTest {
    @Test
    fun dueSummaryMatchesActualTaskCount() {
        assertEquals("No topics are due right now.", revisionDueSummary(0))
        assertEquals("1 topic is due for review.", revisionDueSummary(1))
        assertEquals("3 topics are due for review.", revisionDueSummary(3))
    }

    @Test
    fun negativeTaskCountFailsClosedToEmptyState() {
        assertEquals("No topics are due right now.", revisionDueSummary(-1))
    }
}
