package com.example.ui.viewmodel

/** Extracted text stays in the owner-bound composer until send or removal. */
internal data class ChatAttachment(val name: String, val pdf: Boolean, val text: String) {
    init { require(text.isNotBlank()) }

    val label: String get() = if (pdf) "PDF" else "Photo"

    fun promptSource(): String {
        val snippet = text.take(MAX_CHAT_ATTACHMENT_CHARS)
        val boundary = if (snippet.length < text.length) " (first $MAX_CHAT_ATTACHMENT_CHARS characters)" else ""
        return "Document [Selected $label: $name]$boundary:\n$snippet"
    }
}

internal const val MAX_CHAT_ATTACHMENT_CHARS = 3000

/** Selected documents have priority over library search results. */
internal fun buildChatDocumentContext(attachments: List<ChatAttachment>, library: List<String>): String {
    val sources = (attachments.map { it.promptSource() } + library).distinct().take(4)
    return if (sources.isEmpty()) "" else
        "[ATTACHED & UPLOADED DOCUMENTS]:\n\n" + sources.joinToString("\n\n---\n\n") + "\n\n"
}
