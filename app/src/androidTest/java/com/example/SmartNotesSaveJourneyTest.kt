package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.espresso.Espresso.pressBack
import com.example.ui.viewmodel.StagedFile
import com.example.ui.viewmodel.buildChatDocumentContext
import com.example.data.remote.OpenRouterFreeClient
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.room.withTransaction
import com.example.data.local.entities.ChatMessageEntity
import com.example.data.local.entities.SubjectEntity
import com.example.data.local.entities.UnitEntity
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

    @Test fun readActualPdfAndPhotoOnDevice() = runBlocking<Unit> {
        val context = app.activity.applicationContext
        val pdf = java.io.File.createTempFile("qa-", ".pdf", context.cacheDir)
        val image = java.io.File.createTempFile("qa-", ".png", context.cacheDir)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 68f
            color = android.graphics.Color.BLACK
        }
        try {
            val document = android.graphics.pdf.PdfDocument()
            try {
                val page = document.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(1050, 500, 1).create())
                page.canvas.drawText("Photosynthesis", 50f, 160f, paint)
                document.finishPage(page)
                pdf.outputStream().use { document.writeTo(it) }
            } finally { document.close() }
            val bitmap = android.graphics.Bitmap.createBitmap(1080, 450, android.graphics.Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(android.graphics.Color.WHITE)
            android.graphics.Canvas(bitmap).drawText("Database Systems", 50f, 180f, paint)
            image.outputStream().use { check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)) }
            bitmap.recycle()
            val reader = com.example.data.repository.StudyScanReader
            val digital = reader.read(context, android.net.Uri.fromFile(pdf), pdf = true)
            val scan = reader.read(context, android.net.Uri.fromFile(image), pdf = false)
            check(digital.contains("Photosynthesis", ignoreCase = true))
            check(scan.contains("Database", ignoreCase = true))
            pdf.writeText("not a PDF")
            check(runCatching { reader.read(context, android.net.Uri.fromFile(pdf), pdf = true) }.isFailure)
        } finally {
            pdf.delete()
            image.delete()
        }
    }

    @Test fun chatAttachmentsReadActualDocumentsAndRejectUnreadablePdf() {
        val context = app.activity.applicationContext
        val pdf = java.io.File.createTempFile("tutor-", ".pdf", context.cacheDir)
        val photo = java.io.File.createTempFile("tutor-", ".png", context.cacheDir)
        val corrupt = java.io.File.createTempFile("corrupt-", ".pdf", context.cacheDir)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 68f
            color = android.graphics.Color.BLACK
        }
        lateinit var model: StudyViewModel
        try {
            val document = android.graphics.pdf.PdfDocument()
            try {
                val page = document.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(1050, 500, 1).create())
                page.canvas.drawText("Capacitor energy", 50f, 160f, paint)
                document.finishPage(page)
                pdf.outputStream().use { document.writeTo(it) }
            } finally { document.close() }
            val image = android.graphics.Bitmap.createBitmap(1080, 450, android.graphics.Bitmap.Config.ARGB_8888)
            image.eraseColor(android.graphics.Color.WHITE)
            android.graphics.Canvas(image).drawText("Database Systems", 50f, 180f, paint)
            photo.outputStream().use { check(image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)) }
            image.recycle()
            corrupt.writeText("not a PDF")
            app.activityRule.scenario.onActivity {
                model = it.activeDeviceStudyModelForTest()
                check(!OpenRouterFreeClient.hasValidApiKey())
                model.navigateTo("AI_CHAT")
                model.attachChatDocument(android.net.Uri.fromFile(pdf), pdf = true)
            }
            app.waitUntil(20_000) { !model.readingChatAttachment.value && model.chatAttachments.value.size == 1 }
            app.onNodeWithText(pdf.name).assertIsDisplayed()
            app.onNodeWithContentDescription("Remove ${pdf.name}").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            app.activityRule.scenario.onActivity { model.attachChatDocument(android.net.Uri.fromFile(photo), pdf = false) }
            app.waitUntil(20_000) { !model.readingChatAttachment.value && model.chatAttachments.value.size == 2 }

            // Exercise the production request-context builder on text from real device readers.
            val sources = buildChatDocumentContext(model.chatAttachments.value, (1..5).map { "Old unrelated note $it" })
            check(sources.contains("Capacitor energy", ignoreCase = true))
            check(sources.contains("Database Systems", ignoreCase = true))
            check(sources.indexOf(pdf.name) < sources.indexOf("Old unrelated note 1"))
            check(!sources.contains("Old unrelated note 3"))

            app.onNodeWithTag("chat_input_field").performClick().performTextInput("Summarize")
            closeSoftKeyboard()
            app.activityRule.scenario.recreate()
            app.onNodeWithTag("chat_input_field").assertTextContains("Summarize")
            check(model.chatAttachments.value.size == 2)
            app.activityRule.scenario.onActivity { model.attachChatDocument(android.net.Uri.fromFile(corrupt), pdf = true) }
            app.waitUntil(20_000) { !model.readingChatAttachment.value && model.chatAttachmentError.value != null }
            app.onNodeWithTag("chat_attachment_error").assertIsDisplayed()
            app.onNodeWithText(corrupt.name).assertDoesNotExist()
            app.onNodeWithTag("send_chat_btn").assertIsNotEnabled()
            check(model.chatAttachments.value.single().name == photo.name)
            app.onNodeWithContentDescription("Dismiss attachment error").performClick()
            app.onNodeWithTag("send_chat_btn").assertIsEnabled()

            // No API key or paid call. Verify the actual UI submission records the chosen file,
            // returns an honest offline status and consumes the composer attachment.
            app.onNodeWithTag("send_chat_btn").performClick()
            app.waitUntil(20_000) {
                !model.isAiThinking.value && model.chatMessages.value.any {
                    it.sender == "SYSTEM" && it.message.startsWith("Unable to connect to the AI model")
                } && model.chatMessages.value.any {
                    it.sender == "USER" && it.message.contains("[Attached Photo: ${photo.name}] Summarize")
                }
            }
            check(model.chatAttachments.value.isEmpty())
            app.onNodeWithText(photo.name).assertDoesNotExist()
        } finally {
            pdf.delete()
            photo.delete()
            corrupt.delete()
        }
    }

    @Test fun scannedLessonWithSelectablePageNumberSurvivesPreviewAndSave() {
        val context = app.activity.applicationContext
        val pdf = java.io.File.createTempFile("lesson-", ".pdf", context.cacheDir)
        val lesson = android.graphics.Bitmap.createBitmap(1080, 450, android.graphics.Bitmap.Config.ARGB_8888)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 68f
            color = android.graphics.Color.BLACK
        }
        val text = try {
            lesson.eraseColor(android.graphics.Color.WHITE)
            android.graphics.Canvas(lesson).drawText("Database Systems", 50f, 180f, paint)
            val document = android.graphics.pdf.PdfDocument()
            try {
                val page = document.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(1080, 620, 1).create())
                page.canvas.drawBitmap(lesson, 0f, 0f, null)
                page.canvas.drawText("Page 1", 420f, 570f, paint)
                document.finishPage(page)
                pdf.outputStream().use { document.writeTo(it) }
            } finally { document.close() }
            // Prove this exercises a nonempty text layer, not the ordinary blank-page fallback.
            if (android.os.Build.VERSION.SDK_INT >= 35) {
                val fd = android.os.ParcelFileDescriptor.open(pdf, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
                android.graphics.pdf.PdfRenderer(fd).use { renderer ->
                    renderer.openPage(0).use { page ->
                        assertEquals("Page1", page.textContents.joinToString("") { it.text }.filterNot { it.isWhitespace() })
                    }
                }
            }
            runBlocking {
                com.example.data.repository.StudyScanReader.read(context, android.net.Uri.fromFile(pdf), pdf = true)
            }
        } finally {
            lesson.recycle()
            pdf.delete()
        }
        check(text.contains("Database", ignoreCase = true))
        verifyPreviewAndSave(StagedFile(pdf.name, "PDF", "1 KB", sampleText = text))
    }

    @Test fun reorderedSlidesKeepTheirOrderThroughPreviewAndSave() {
        val rel = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
        val bytes = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(bytes).use { zip ->
            fun part(name: String, xml: String) {
                zip.putNextEntry(java.util.zip.ZipEntry(name))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            fun slide(text: String) = """<a:p xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"><a:t>$text</a:t></a:p>"""
            part("ppt/slides/slide1.xml", slide("Conclusion"))
            part("ppt/slides/slide2.xml", slide("தமிழ் first"))
            part("ppt/notesSlides/notesSlide1.xml", slide("Private notes"))
            part("ppt/presentation.xml", """<p:presentation xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:r="$rel">
                <p:sldIdLst><p:sldId id="257" r:id="r2"/><p:sldId id="256" r:id="r1"/></p:sldIdLst>
                </p:presentation>""")
            part("ppt/_rels/presentation.xml.rels", """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                <Relationship Id="r1" Type="$rel/slide" Target="slides/slide1.xml"/>
                <Relationship Id="r2" Type="$rel/slide" Target="slides/slide2.xml"/>
                </Relationships>""")
        }
        val name = "Lesson-" + UUID.randomUUID().toString().take(8) + ".pptx"
        val text = com.example.data.repository.StudyTextReader.read(name, bytes.toByteArray().inputStream())
        val expected = "தமிழ் first\nConclusion"
        assertEquals(expected, text)
        verifyPreviewAndSave(StagedFile(name, "PPTX", "1 KB", sampleText = text))
    }

    private fun verifyPreviewAndSave(file: StagedFile) {
        val expected = file.sampleText
        val context = app.activity.applicationContext
        lateinit var model: StudyViewModel
        app.activityRule.scenario.onActivity {
            model = it.activeDeviceStudyModelForTest()
            model.navigateTo("UPLOAD")
            model.uploadDraft.append(file)
        }
        val id = model.uploadDraft.operationId
        app.onNodeWithTag("upload_content_input").performScrollTo().assertTextContains(expected)
        app.onNodeWithTag("process_upload_btn").performScrollTo().performClick()
        app.waitUntil(30_000) { !model.isProcessingUpload.value && model.currentScreen.value != "UPLOAD" }
        runBlocking {
            val dao = AppDatabase.getInstance(context).appDao()
            assertEquals(expected, dao.getAllNotes().first().single { it.id == "note_$id" }.rawText)
            assertEquals(expected, dao.getAllUploadedFiles().first().single { it.id == "file_$id" }.extractedText)
        }
    }

    @Test fun searchFindsBodyTextAndOpensTheSavedNoteWithoutASubject() {
        val token = "mitosis" + UUID.randomUUID().toString().take(8)
        val title = "Reading " + UUID.randomUUID().toString().take(6)
        val body = "Cell division and cell growth. ".repeat(16) + token + "\n  stages"
        lateinit var model: StudyViewModel
        app.activityRule.scenario.onActivity {
            model = it.activeDeviceStudyModelForTest()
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

        // Start from a miss so a stale result from the single-word search cannot pass.
        val input = app.onNodeWithTag("global_search_input")
        input.performClick().performTextReplacement("$token unrelated")
        closeSoftKeyboard()
        app.waitUntil(10_000) {
            app.onAllNodesWithText("No matches. Try a shorter phrase.").fetchSemanticsNodes().isNotEmpty()
        }
        val wrappedQuery = "${token.uppercase()}   stages"
        input.performClick().performTextReplacement(wrappedQuery)
        closeSoftKeyboard()
        app.waitUntil(10_000) { app.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty() }
        app.onNodeWithText(title).performClick()
        app.onNodeWithTag("note_reader").performScrollToNode(hasText(body))
        app.onNodeWithText(body).assertIsDisplayed()
        app.onNodeWithText("Close").performClick()
        input.assertTextContains(wrappedQuery)
    }

    @Test fun importDestinationFollowsTheEntryPointInsteadOfTheLastVisitedUnit() {
        val suffix = UUID.randomUUID().toString().take(8)
        val subject = SubjectEntity("qa-sub-$suffix", "QA subject $suffix", "QA", "Semester 2", displayOrder = -1)
        val unit = UnitEntity("qa-unit-$suffix", subject.id, 1, "QA unit")
        val context = app.activity.applicationContext
        val dao = AppDatabase.getInstance(context).appDao()
        runBlocking {
            dao.insertSubject(subject)
            dao.insertUnit(unit)
        }
        lateinit var model: StudyViewModel
        app.activityRule.scenario.onActivity {
            model = it.activeDeviceStudyModelForTest()
            check(!OpenRouterFreeClient.hasValidApiKey())
            model.navigateTo("HOME")
        }
        app.waitUntil(15_000) { model.subjects.value.any { it.id == subject.id } }

        fun save(title: String, expectedSubject: String, expectedUnit: String, returnScreen: String) {
            val id = model.uploadDraft.operationId
            app.onNodeWithTag("upload_title_input").performScrollTo().performClick().performTextInput(title)
            app.onNodeWithTag("upload_content_input").performScrollTo().performClick().performTextInput("Real study text $suffix")
            closeSoftKeyboard()
            app.onNodeWithTag("process_upload_btn").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
            app.waitUntil(30_000) { !model.isProcessingUpload.value && model.currentScreen.value == returnScreen }
            runBlocking {
                val note = dao.getAllNotes().first().single { it.id == "note_$id" }
                val file = dao.getAllUploadedFiles().first().single { it.id == "file_$id" }
                assertEquals(expectedSubject, note.subjectId)
                assertEquals(expectedUnit, note.unitId)
                assertEquals(expectedSubject, file.subjectId)
                assertEquals(expectedUnit, file.unitId)
            }
        }

        val card = "subject_card_${subject.id}"
        app.onNodeWithTag("home_scroll_content").performScrollToNode(hasTestTag(card))
        app.onNodeWithTag(card).performClick()
        app.waitUntil(15_000) { model.unitsForSelectedSubject.value.any { it.id == unit.id } }
        app.onNodeWithTag("subject_detail_list").performScrollToNode(hasTestTag("unit_card_1"))
        app.onNodeWithContentDescription("Upload Notes").performClick()
        app.onNodeWithTag("upload_destination").assertTextContains("Save to: ${subject.name} · ${unit.title}")
        app.activityRule.scenario.recreate()
        app.onNodeWithTag("upload_destination").assertTextContains("Save to: ${subject.name} · ${unit.title}")
        save("Unit notes $suffix", subject.id, unit.id, "SUBJECT_DETAIL")

        // Subject-level import deliberately does not inherit the previous unit.
        app.onNodeWithTag("subject_detail_list").performScrollToNode(hasTestTag("subject_upload_notes"))
        app.onNodeWithTag("subject_upload_notes").performClick()
        app.onNodeWithTag("upload_destination").assertTextContains("Save to: ${subject.name} · No unit")
        save("Subject notes $suffix", subject.id, "ai_u1", "SUBJECT_DETAIL")

        pressBack()
        app.waitUntil(10_000) { model.currentScreen.value == "HOME" }
        app.onNodeWithTag("home_scroll_content").performScrollToNode(hasTestTag("home_import_notes_cta"))
        app.onNodeWithTag("home_import_notes_cta").performClick()
        app.onNodeWithTag("upload_destination").assertTextContains("Save to: General notes (find in Search)")
        val title = "General notes $suffix"
        save(title, "ai", "ai_u1", "HOME")

        app.onNodeWithTag("nav_bottom_search").performClick()
        app.onNodeWithTag("global_search_input").performClick().performTextReplacement(title)
        closeSoftKeyboard()
        // The search field also contains the title; target the result card, not the editor.
        val result = hasText(title) and hasText("Real study text $suffix")
        app.waitUntil(10_000) { app.onAllNodes(result).fetchSemanticsNodes().isNotEmpty() }
        app.onNode(result).performClick()
        app.onNodeWithTag("note_reader").assertIsDisplayed()
        app.onNodeWithTag("note_reader").performScrollToNode(hasText("Real study text $suffix"))
        app.onNode(hasText("Real study text $suffix") and hasAnyAncestor(hasTestTag("note_reader"))).assertIsDisplayed()
    }

    @Test fun rotationKeepsTheEditedDraftAndSaveStartsANewOne() {
        val title = "Draft " + UUID.randomUUID().toString().take(6)
        val text = "Mitosis makes two cells"
        val context = app.activity.applicationContext
        lateinit var model: StudyViewModel
        app.activityRule.scenario.onActivity {
            model = it.activeDeviceStudyModelForTest()
            model.navigateTo("UPLOAD")
        }
        val firstId = model.uploadDraft.operationId
        app.onNodeWithTag("upload_title_input").performScrollTo().performTextInput(title)
        app.onNodeWithTag("upload_content_input").performScrollTo().performTextInput(text)
        closeSoftKeyboard()
        app.waitForIdle()
        app.activityRule.scenario.recreate()
        app.activityRule.scenario.onActivity { check(it.activeDeviceStudyModelForTest() === model) }
        app.onNodeWithTag("upload_title_input").assertTextContains(title)
        app.onNodeWithTag("upload_content_input").assertTextContains(text)
        assertEquals(firstId, model.uploadDraft.operationId)
        app.onNodeWithTag("process_upload_btn").performScrollTo().performClick()
        app.waitUntil(30_000) { !model.isProcessingUpload.value && model.currentScreen.value != "UPLOAD" }
        expectOneSavedPair(context, title)
        assertEquals(1, rowCount(context, "study_notes", "id", "note_$firstId"))
        app.activityRule.scenario.onActivity { model.navigateTo("UPLOAD") }
        app.onNodeWithTag("upload_title_input").assertExists()
        check(model.uploadDraft.operationId != firstId)
        assertEquals("", model.uploadDraft.title.value)
        assertEquals("", model.uploadDraft.content.value)
    }

    @Test fun removeOnlyTheSelectedImportAfterRotation() {
        lateinit var model: StudyViewModel
        app.activityRule.scenario.onActivity {
            model = it.activeDeviceStudyModelForTest()
            model.navigateTo("UPLOAD")
            model.uploadDraft.content.value = "Private notes"
            model.uploadDraft.append(StagedFile("a.txt", "TXT", "1 KB", sampleText = "First file"))
            model.uploadDraft.append(StagedFile("b.txt", "TXT", "1 KB", sampleText = "Second file"))
        }
        app.activityRule.scenario.recreate()
        app.onNodeWithText("a.txt").assertExists()
        app.activityRule.scenario.onActivity {
            check(model.uploadDraft.detach(0))
            assertEquals("Private notes\n\nSecond file", model.uploadDraft.content.value)
            check(model.uploadDraft.detach(0))
            assertEquals("Private notes", model.uploadDraft.content.value)
            model.uploadDraft.append(StagedFile("c.txt", "TXT", "1 KB", sampleText = "Original"))
            model.uploadDraft.content.value = "Private notes\n\nEdited"
            check(!model.uploadDraft.detach(0))
            assertEquals("Private notes\n\nEdited", model.uploadDraft.content.value)
        }
    }

    @Test fun clearAllKeepsAnExtendedFormulaThroughSave() {
        val context = app.activity.applicationContext
        lateinit var model: StudyViewModel
        app.activityRule.scenario.onActivity {
            model = it.activeDeviceStudyModelForTest()
            model.navigateTo("UPLOAD")
            model.uploadDraft.append(StagedFile("intro.txt", "TXT", "1 KB", sampleText = "Heading"))
            model.uploadDraft.append(StagedFile("physics.txt", "TXT", "1 KB", sampleText = "Force"))
        }
        val id = model.uploadDraft.operationId
        val formula = "Force = mass × acceleration"
        val editor = app.onNodeWithTag("upload_content_input")
        editor.performScrollTo().performClick().performTextReplacement("Heading\n\n$formula")
        closeSoftKeyboard()
        app.onNodeWithText("Clear All").performScrollTo().performClick()
        app.waitForIdle()
        check(model.uploadDraft.files.value.isEmpty())
        assertEquals(formula, model.uploadDraft.content.value)
        editor.performScrollTo().assertTextContains(formula)
        app.onNodeWithTag("process_upload_btn").performScrollTo().performClick()
        app.waitUntil(30_000) { !model.isProcessingUpload.value && model.currentScreen.value != "UPLOAD" }
        runBlocking {
            val dao = AppDatabase.getInstance(context).appDao()
            assertEquals(formula, dao.getAllNotes().first().single { it.id == "note_$id" }.rawText)
            assertEquals(formula, dao.getAllUploadedFiles().first().single { it.id == "file_$id" }.extractedText)
        }
    }

    @Test fun rapidReplaySavesOneNoteAndOneUploadAcrossRelaunch() {
        val title = "Synthetic StudyMate QA " + UUID.randomUUID().toString().take(8)
        val text = "A plant uses light energy to turn water and carbon dioxide into sugars."
        val context = app.activity.applicationContext
        val operationId = UUID.randomUUID().toString()
        lateinit var model: StudyViewModel
        app.activityRule.scenario.onActivity {
            model = it.activeDeviceStudyModelForTest()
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
            model = it.activeDeviceStudyModelForTest()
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
            val model = it.activeDeviceStudyModelForTest()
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
                model = it.activeDeviceStudyModelForTest()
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
        val db = AppDatabase.getInstance(context, null).openHelper.readableDatabase
        return db.query("SELECT COUNT(*) FROM $table WHERE $column = ?", arrayOf(value)).use {
            check(it.moveToFirst())
            it.getInt(0)
        }
    }
}
