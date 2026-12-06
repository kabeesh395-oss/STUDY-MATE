package com.example.data.repository

import org.junit.Assert.assertEquals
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
}
