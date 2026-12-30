package com.example.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UploadedQuestionPaperFactoryTest {
    @Test
    fun uploadedFileDoesNotClaimUnperformedAnalysis() {
        val paper = createUploadedQuestionPaper(
            id = "paper-1",
            fileName = "notes.pdf",
            subject = "Computer Science",
            examType = "IA 1",
            academicYear = "2026-2027",
            department = "CSE",
            semester = "Semester 1",
            fileType = "PDF",
            fileSizeFormatted = "12 KB",
            storagePath = "/tmp/notes.pdf",
            uploadDate = 1L
        )

        assertEquals("[]", paper.extractedQuestionsJson)
        assertEquals("[]", paper.repeatedQuestionsJson)
        assertEquals("{}", paper.markCategoriesJson)
        assertEquals("[]", paper.importantQuestionsJson)
        assertEquals("{}", paper.generatedAnswersJson)
    }

    @Test
    fun offlineCacheRequiresThePrivateCopyToStillExist() {
        val folder = java.io.File.createTempFile("studymate-paper-", "").apply {
            delete()
            mkdirs()
        }
        val localCopy = java.io.File(folder, "notes.pdf").apply { writeText("local paper") }
        val paper = createUploadedQuestionPaper(
            id = "paper-2",
            fileName = localCopy.name,
            subject = "Computer Science",
            examType = "IA 1",
            academicYear = "2026-2027",
            department = "CSE",
            semester = "Semester 1",
            fileType = "PDF",
            fileSizeFormatted = "11 B",
            storagePath = localCopy.absolutePath,
            uploadDate = 2L
        )

        try {
            assertTrue(hasReadableLocalPaperFile(paper))
            localCopy.delete()
            assertFalse(hasReadableLocalPaperFile(paper.copy(isDownloaded = true)))
        } finally {
            folder.deleteRecursively()
        }
    }
}
