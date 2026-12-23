package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.entities.ChatMessageEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class SmartNotesSaveJourneyTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    @Test fun rapidReplaySavesOneNoteAndOneUploadAcrossRelaunch() {
        val title = "Synthetic StudyMate QA " + UUID.randomUUID().toString().take(8)
        val syntheticBody = "A plant uses light energy to turn water and carbon dioxide into sugars."
        val context = app.activity.applicationContext

        openNotes()
        app.onNodeWithTag("upload_title_input").performScrollTo().performTextInput(title)
        app.onNodeWithTag("upload_content_input").performScrollTo().performTextInput(syntheticBody)
        val save = app.onNodeWithTag("process_upload_btn").performScrollTo()
            .fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
        // Replay the same callback before Compose gets a chance to disable the button.
        app.runOnIdle {
            save()
            save()
        }

        app.waitUntil(30_000) { app.onAllNodesWithTag("upload_title_input").fetchSemanticsNodes().isEmpty() }
        checkStoredRows(context, title)
        app.activityRule.scenario.recreate()
        checkStoredRows(context, title)
        openNotes()
        app.onNodeWithText("$title.txt").performScrollTo().assertIsDisplayed()
        app.onAllNodesWithText("$title.txt").assertCountEquals(1)
    }

    @Test fun sameChatReplySavedTwiceBecomesOneNote() {
        val syntheticBody = "Synthetic astronomy QA " + UUID.randomUUID()
        val context = app.activity.applicationContext
        val db = AppDatabase.getInstance(context)
        runBlocking {
            db.appDao().insertChatMessage(ChatMessageEntity(sender = "AI", message = syntheticBody))
        }

        waitForApp { app.onAllNodesWithText("AI Tutor").fetchSemanticsNodes().isNotEmpty() }
        app.onNodeWithText("AI Tutor").performClick()
        waitForApp {
            app.onAllNodesWithContentDescription("Save to Notes").fetchSemanticsNodes().size == 1
        }
        val save = app.onNodeWithContentDescription("Save to Notes")
            .fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
        app.runOnIdle {
            save()
            save()
        }
        runBlocking { db.withTransaction { } }
        app.activityRule.scenario.recreate()
        SQLiteDatabase.openDatabase(
            context.getDatabasePath("studymate_db").path, null, SQLiteDatabase.OPEN_READONLY
        ).use { disk ->
            disk.rawQuery("SELECT COUNT(*) FROM study_notes WHERE rawText = ?", arrayOf(syntheticBody)).use {
                check(it.moveToFirst())
                assertEquals("one note from the same chat reply", 1, it.getInt(0))
            }
        }
    }

    private fun openNotes() {
        waitForApp { app.onAllNodesWithTag("home_import_notes_cta").fetchSemanticsNodes().isNotEmpty() }
        app.onNodeWithTag("home_import_notes_cta").performScrollTo().performClick()
    }

    private fun waitForApp(condition: () -> Boolean) {
        app.waitUntil(30_000) {
            try {
                condition()
            } catch (error: IllegalStateException) {
                if (error.message?.startsWith("No compose hierarchies found") != true) throw error
                // The Activity is still transitioning into the foreground.
                false
            }
        }
    }

    private fun checkStoredRows(context: Context, title: String) {
        val dbFile = context.getDatabasePath("studymate_db")
        SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("SELECT COUNT(*) FROM study_notes WHERE title = ?", arrayOf(title)).use {
                check(it.moveToFirst())
                assertEquals("one persistent note for both taps", 1, it.getInt(0))
            }
            db.rawQuery("SELECT COUNT(*) FROM uploaded_files WHERE fileName = ?", arrayOf("$title.txt")).use {
                check(it.moveToFirst())
                assertEquals("one persistent uploaded file for both taps", 1, it.getInt(0))
            }
        }
    }
}
