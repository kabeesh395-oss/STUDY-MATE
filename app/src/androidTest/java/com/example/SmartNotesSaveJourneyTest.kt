package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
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

    private fun openNotes() {
        app.waitUntil(20_000) { app.onAllNodesWithTag("home_import_notes_cta").fetchSemanticsNodes().isNotEmpty() }
        app.onNodeWithTag("home_import_notes_cta").performScrollTo().performClick()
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
