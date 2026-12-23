package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.room.withTransaction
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

    @Test fun rapidReplaySavesOneNoteAndOneUploadAcrossRelaunch() {
        val title = "Synthetic StudyMate QA " + UUID.randomUUID().toString().take(8)
        val text = "A plant uses light energy to turn water and carbon dioxide into sugars."
        val context = app.activity.applicationContext
        lateinit var model: StudyViewModel
        app.activityRule.scenario.onActivity {
            model = ViewModelProvider(it)[StudyViewModel::class.java]
            model.processUpload(title, text, "synthetic-subject", "synthetic-unit")
            model.processUpload(title, text, "synthetic-subject", "synthetic-unit")
        }
        app.waitUntil(30_000) {
            !model.isProcessingUpload.value &&
                rowCount(context, "study_notes", "title", title) > 0
        }
        drainDatabase(context)
        expectOneSavedPair(context, title)
        app.activityRule.scenario.recreate()
        expectOneSavedPair(context, title)
    }

    @Test fun sameChatReplySavedTwiceBecomesOneNote() {
        val text = "Synthetic astronomy QA " + UUID.randomUUID()
        val context = app.activity.applicationContext
        app.activityRule.scenario.onActivity {
            val model = ViewModelProvider(it)[StudyViewModel::class.java]
            model.saveChatMessageToNotes(title = "Synthetic AI note", content = text)
            model.saveChatMessageToNotes(title = "Synthetic AI note", content = text)
        }
        app.waitUntil(15_000) { rowCount(context, "study_notes", "rawText", text) > 0 }
        drainDatabase(context)
        app.activityRule.scenario.recreate()
        assertEquals("one note from the same chat reply", 1, rowCount(context, "study_notes", "rawText", text))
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
