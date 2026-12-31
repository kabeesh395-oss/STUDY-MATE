package com.example.ui.screens

import com.example.data.local.entities.SubjectEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardAnalyticsStateTest {
    @Test
    fun doesNotInventDailyFocusMeasurements() {
        assertTrue(availableDailyFocusData().isEmpty())
    }

    @Test
    fun subjectProgressUsesPersistedSubjectsOnly() {
        val rows = analyticsSubjectProgress(
            listOf(
                SubjectEntity(
                    id = "archived",
                    name = "Old Subject",
                    code = "OLD",
                    semester = "1",
                    completionPercentage = 90,
                    isArchived = true,
                    displayOrder = 0
                ),
                SubjectEntity(
                    id = "active",
                    name = "Data Structures",
                    code = "23DS",
                    semester = "2",
                    completionPercentage = 125,
                    displayOrder = 1
                )
            )
        )

        assertEquals(listOf("Data Structures" to 100), rows)
    }
}
