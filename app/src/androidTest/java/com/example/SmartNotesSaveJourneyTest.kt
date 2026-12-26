package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.lifecycle.ViewModelProvider
import androidx.room.withTransaction
import com.example.data.local.entities.ChatMessageEntity
import kotlinx.coroutines.flow.first
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.data.local.AppDatabase
import com.example.ui.viewmodel.StudyViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class SmartNotesSaveJourneyTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    @Test fun searchFindsBodyTextAndOpensTheSavedNoteWithoutASubject() {
        val token = "mitosis" + UUID.randomUUID().toString().take(8)
        val title = "Reading " + UUID.randomUUID().toString().take(6)
        val body = "Cell division and cell growth. ".repeat(16) + token
        lateinit var model: StudyViewModel
        app.activityRule.scenario.onActivity {
            model = ViewModelProvider(it)[StudyViewModel::class.java]
            model.navigateTo("HOME")
            model.processUpload(title, body, "no-parent", "no-unit", UUID.randomUUID().toString())
        }
        app.waitUntil(30_000) { !model.isProcessingUpload.value }
        val query = "  ${token.uppercase()}  "
        app.activityRule.scenario.onActivity {
            model.setSearchQuery(query)
            model.navigateTo("SEARCH")
        }
        app.waitUntil(10_000) { app.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty() }
        app.onNodeWithText(title).performClick()
        app.onNodeWithTag("note_reader").assertIsDisplayed()
        app.onNodeWithTag("note_reader").performScrollToNode(hasText(body))
        app.onNodeWithText(body).assertIsDisplayed()
        app.onNodeWithText("Close").performClick()
        app.onNodeWithText(title).assertIsDisplayed()
        assertEquals(query, model.searchQuery.value)
        assertEquals("SEARCH", model.currentScreen.value)
    }

    @Test fun rapidReplaySavesOneNoteAndOneUploadAcrossRelaunch() {
        val title = "Synthetic StudyMate QA " + UUID.randomUUID().toString().take(8)
        val text = "A plant uses light energy to turn water and carbon dioxide into sugars."
        val context = app.activity.applicationContext
        val operationId = UUID.randomUUID().toString()
        lateinit var model: StudyViewModel
        app.activityRule.scenario.onActivity {
            model = ViewModelProvider(it)[StudyViewModel::class.java]
            model.processUpload(title, text, "synthetic-subject", "synthetic-unit", operationId)
            model.processUpload(title, text, "synthetic-subject", "synthetic-unit", operationId)
        }
        app.waitUntil(30_000) {
            !model.isProcessingUpload.value &&
                rowCount(context, "study_notes", "title", title) > 0
        }
        drainDatabase(context)
        expectOneSavedPair(context, title)
        app.activityRule.scenario.recreate()
        val dao = AppDatabase.getInstance(context).appDao()
        runBlocking {
            val file = dao.getAllUploadedFiles().first().single { it.id == "file_$operationId" }
            dao.updateUploadedFile(file.copy(fileName = "Renamed $title.txt"))
        }
        app.activityRule.scenario.onActivity {
            model = ViewModelProvider(it)[StudyViewModel::class.java]
            model.processUpload(title, text, "synthetic-subject", "synthetic-unit", operationId)
        }
        app.waitUntil(15_000) { !model.isProcessingUpload.value }
        drainDatabase(context)
        assertEquals("no second note across retries", 1, rowCount(context, "study_notes", "title", title))
        assertEquals("no regenerated upload after rename", 0, rowCount(context, "uploaded_files", "fileName", "$title.txt"))
        assertEquals("rename survives retry", 1, rowCount(context, "uploaded_files", "fileName", "Renamed $title.txt"))
    }

    @Test fun sameChatReplySavedTwiceBecomesOneNote() {
        val text = "Synthetic astronomy QA " + UUID.randomUUID()
        val context = app.activity.applicationContext
        val dao = AppDatabase.getInstance(context).appDao()
        val reply = runBlocking {
            dao.insertChatMessage(ChatMessageEntity(sender = "AI", message = text))
            dao.getAllChatMessages().first().single { it.message == text }
        }
        app.activityRule.scenario.onActivity {
            val model = ViewModelProvider(it)[StudyViewModel::class.java]
            model.saveChatMessageToNotes(reply)
            model.saveChatMessageToNotes(reply)
        }
        app.waitUntil(15_000) { rowCount(context, "study_notes", "rawText", text) > 0 }
        drainDatabase(context)
        app.activityRule.scenario.recreate()
        assertEquals("one note from the same chat reply", 1, rowCount(context, "study_notes", "rawText", text))
    }

    @Test fun newDraftWithSameTitleAndTextIsNotSilentlyDropped() {
        val title = "Intentional second synthetic note " + UUID.randomUUID()
        val text = "Same text in two intentionally separate drafts."
        val context = app.activity.applicationContext
        lateinit var model: StudyViewModel
        for (total in 1..2) {
            app.activityRule.scenario.onActivity {
                model = ViewModelProvider(it)[StudyViewModel::class.java]
                model.processUpload(title, text, "synthetic-subject", "synthetic-unit", UUID.randomUUID().toString())
            }
            app.waitUntil(15_000) {
                !model.isProcessingUpload.value && rowCount(context, "study_notes", "title", title) == total
            }
        }
        assertEquals(2, rowCount(context, "uploaded_files", "fileName", "$title.txt"))
    }

    private fun expectOneSavedPair(context: Context, title: String) {
        assertEquals("one persistent note for both taps", 1, rowCount(context, "study_notes", "title", title))
        assertEquals("one persistent uploaded file for both taps", 1, rowCount(context, "uploaded_files", "fileName", "$title.txt"))
    }

    private fun drainDatabase(context: Context) = runBlocking {
        AppDatabase.getInstance(context).withTransaction { }
    }

    private fun rowCount(context: Context, table: String, column: String, value: String): Int {
        val dbFile = context.getDatabasePath("studymate_db")
        if (!dbFile.exists()) return 0
        return SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("SELECT COUNT(*) FROM $table WHERE $column = ?", arrayOf(value)).use {
                check(it.moveToFirst())
                it.getInt(0)
            }
        }
    }
}
