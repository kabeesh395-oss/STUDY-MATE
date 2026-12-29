package com.example.ui.viewmodel

import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import com.example.data.local.entities.SubjectEntity
import com.example.data.local.entities.UnitEntity
import kotlinx.coroutines.Job
import java.util.UUID

data class StagedFile(
    val name: String,
    val type: String,
    val sizeFormatted: String,
    val uri: Uri? = null,
    val sampleText: String = "",
    val start: Int = -1
)

// Keep the text, file list and idempotency key together. Large scans must never enter
// the Activity saved-state Bundle. This state lives for one visit to the editor.
internal class UploadDraft(
    val subject: SubjectEntity? = null,
    val unit: UnitEntity? = null
) {
    val operationId = UUID.randomUUID().toString()
    val title = mutableStateOf("")
    val content = mutableStateOf("")
    val source = mutableStateOf("PDF")
    val files = mutableStateOf<List<StagedFile>>(emptyList())
    val importing = mutableStateOf(false)
    var importJob: Job? = null

    fun append(file: StagedFile) {
        val before = content.value
        val prefix = if (before.isBlank()) "" else before + "\n\n"
        files.value = files.value + file.copy(start = prefix.length)
        content.value = prefix + file.sampleText
        if (title.value.isBlank()) title.value = file.name.substringBeforeLast(".")
    }

    // Only remove an unchanged import at its original position. Never search-and-replace
    // matching phrases elsewhere in a student's typed notes.
    fun detach(index: Int): Boolean {
        val file = files.value[index]
        val text = content.value
        val start = file.start
        val end = start + file.sampleText.length
        // A prefix match alone would delete "Force" from "Force = mass × acceleration".
        // Only cut a whole block with the same paragraph boundaries append() uses.
        val intact = start >= 0 && text.startsWith(file.sampleText, start) &&
            (start == 0 || (start >= 2 && text.startsWith("\n\n", start - 2))) &&
            (end == text.length || text.startsWith("\n\n", end))
        val from = if (intact && start > 0) start - 2 else start
        val to = if (intact && start == 0 && end < text.length) end + 2 else end
        if (intact) content.value = text.removeRange(from, to)
        files.value = files.value.filterIndexed { i, _ -> i != index }.map {
            if (intact && it.start >= to) it.copy(start = it.start - (to - from)) else it
        }
        if (title.value == file.name.substringBeforeLast(".")) {
            title.value = files.value.firstOrNull()?.name?.substringBeforeLast(".").orEmpty()
        }
        return intact
    }
}
