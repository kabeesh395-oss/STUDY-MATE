package com.example.data.local

import com.example.data.local.entities.StudyNoteEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Test

class RevisionScheduleStateTest {
    private fun note(uploadedAt: Long) = StudyNoteEntity(
        id = "note-1",
        subjectId = "subject-a",
        unitId = "unit-a",
        title = "Synthetic revision note",
        rawText = "content",
        summary50Words = "summary",
        detailedExplanation = "explanation",
        uploadedAt = uploadedAt
    )

    @Test
    fun dueReviewMovesForwardAndCannotBeClaimedTwiceAtTheSameTime() {
        val now = 10_000L
        val due = note(uploadedAt = now - 1L)

        assertEquals(listOf(due), dueRevisionNotes(listOf(due), now))

        val completed = completeRevisionReview(due, now)
        assertNotNull(completed)
        assertEquals(1, completed?.revisionStage)
        assertEquals(now + REVISION_DAY_MS, completed?.revisionDueAt)
        assertNull(completeRevisionReview(completed!!, now))

        val nextLegitimateReview = completeRevisionReview(completed, completed.revisionDueAt)
        assertNotNull(nextLegitimateReview)
        assertEquals(2, nextLegitimateReview?.revisionStage)
    }

    @Test
    fun revisionWorkspacesRemainOwnerIsolated() {
        assertNotEquals(
            AppDatabase.databaseNameForOwner("owner-a"),
            AppDatabase.databaseNameForOwner("owner-b")
        )
        assertNotEquals(
            AppDatabase.databaseNameForOwner(null),
            AppDatabase.databaseNameForOwner("owner-a")
        )
    }
}
