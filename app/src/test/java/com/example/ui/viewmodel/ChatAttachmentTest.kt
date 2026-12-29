package com.example.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatAttachmentTest {
    @Test fun selectedTextPrecedesLibraryAndCannotBeDisplaced() {
        val files = listOf(
            ChatAttachment("lesson.pdf", true, "Capacitor energy"),
            ChatAttachment("diagram.png", false, "Photosynthesis")
        )
        val context = buildChatDocumentContext(files, (1..5).map { "Old note $it" })
        assertTrue(context.contains("Document [Selected PDF: lesson.pdf]:\nCapacitor energy"))
        assertTrue(context.contains("Document [Selected Photo: diagram.png]:\nPhotosynthesis"))
        assertTrue(context.indexOf("Capacitor energy") < context.indexOf("Old note 1"))
        assertTrue(context.contains("Old note 2"))
        assertFalse(context.contains("Old note 3"))
    }

    @Test fun partialTextHasAnExplicitBoundaryAndNoSourceIsInvented() {
        val text = "a".repeat(MAX_CHAT_ATTACHMENT_CHARS) + "LAST_PAGE"
        val context = buildChatDocumentContext(listOf(ChatAttachment("long.pdf", true, text)), emptyList())
        assertTrue(context.contains("(first $MAX_CHAT_ATTACHMENT_CHARS characters)"))
        assertFalse(context.contains("LAST_PAGE"))
        assertEquals("", buildChatDocumentContext(emptyList(), emptyList()))
        assertTrue(runCatching { ChatAttachment("empty.pdf", true, " \n ") }.isFailure)
    }
}
