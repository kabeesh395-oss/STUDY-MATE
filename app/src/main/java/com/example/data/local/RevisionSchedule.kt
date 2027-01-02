package com.example.data.local

import com.example.data.local.entities.StudyNoteEntity

internal const val REVISION_DAY_MS = 24L * 60L * 60L * 1000L

internal fun revisionDueAt(note: StudyNoteEntity): Long =
    note.revisionDueAt.takeIf { it > 0L } ?: note.uploadedAt

internal fun dueRevisionNotes(notes: List<StudyNoteEntity>, now: Long): List<StudyNoteEntity> =
    notes.filter { revisionDueAt(it) <= now }

internal fun nextRevisionIntervalDays(nextStage: Int): Int = when (nextStage) {
    1 -> 1
    2 -> 3
    3 -> 7
    else -> 30
}

/**
 * Returns the durable next-review state only when this review is currently eligible.
 * A completed review moves the due date forward, so repeating the same click cannot
 * award XP/coins twice until the next legitimate due date.
 */
internal fun completeRevisionReview(note: StudyNoteEntity, now: Long): StudyNoteEntity? {
    if (revisionDueAt(note) > now) return null
    val nextStage = note.revisionStage + 1
    val nextDueAt = now + nextRevisionIntervalDays(nextStage) * REVISION_DAY_MS
    return note.copy(
        revisionStage = nextStage,
        revisionDueAt = nextDueAt,
        revisionCompletedAt = now
    )
}
