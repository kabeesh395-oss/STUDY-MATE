package com.example

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.local.AppDatabase
import com.example.data.repository.StudyRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class QuestionPaperRetryJourneyTest {
    @Test fun retryOfUnreadablePaperBatchLeavesNoDuplicateOrPartialSave() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val folder = File(context.cacheDir, "synthetic-papers-" + UUID.randomUUID()).apply { mkdirs() }
        val source = File(folder, "study.txt").apply { writeText("Synthetic question paper fixture for local QA.") }
        val missing = File(folder, "unreadable.txt")
        val repo = StudyRepository(AppDatabase.getInstance(context).appDao())
        val subject = folder.name
        val paperFiles = File(context.filesDir, "uploaded_papers")
        val initialFiles = paperFiles.listFiles()?.map { it.name }?.toSet().orEmpty()
        try {
            repeat(2) {
                assertThrows(IOException::class.java) {
                    runBlocking {
                        repo.processAndSaveUploadedDocuments(
                            context = context,
                            uris = listOf(Uri.fromFile(source), Uri.fromFile(missing)),
                            subject = subject,
                            examType = "QA",
                            academicYear = "2026–2027",
                            department = "QA",
                            semester = "QA",
                            onProgress = {}
                        )
                    }
                }
            }
            val rows = runBlocking { repo.allQuestionPapers.first().count { it.subject == subject } }
            assertEquals("an unsuccessful batch leaves neither partial nor duplicate records", 0, rows)
            assertEquals("failed imports clean incomplete local copies", initialFiles,
                paperFiles.listFiles()?.map { it.name }?.toSet().orEmpty())

            val saved = runBlocking {
                repo.processAndSaveUploadedDocuments(
                    context = context,
                    uris = listOf(Uri.fromFile(source), Uri.fromFile(source)),
                    subject = subject,
                    examType = "QA",
                    academicYear = "2026–2027",
                    department = "QA",
                    semester = "QA",
                    onProgress = {}
                )
            }
            assertEquals("selecting the same source twice in one batch saves one paper", 1, saved.size)
            assertEquals(1, runBlocking { repo.allQuestionPapers.first().count { it.subject == subject } })
            assertEquals(source.readText(), File(saved.single().storagePath).readText())
        } finally {
            folder.deleteRecursively()
        }
    }
}
