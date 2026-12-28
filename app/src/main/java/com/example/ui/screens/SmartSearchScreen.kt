package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.platform.LocalFocusManager
import com.example.data.local.entities.StudyNoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.theme.studyDeskColors
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GlassCard
import com.example.ui.theme.BgDark
import com.example.ui.viewmodel.StudyViewModel

// Line wrapping and non-breaking spaces in imports should not break phrase search.
// Only normalize for comparison. Keep the editor, reader and stored notes verbatim.
internal class StudySearchPhrase(input: String) {
    private val phrase = spacing.replace(input, " ").trim()
    private val multipleWords = ' ' in phrase

    fun matches(text: String): Boolean {
        if (phrase.isEmpty()) return false
        if (text.contains(phrase, ignoreCase = true)) return true
        return multipleWords && spacing.replace(text, " ").contains(phrase, ignoreCase = true)
    }

    private companion object {
        val spacing = Regex("""[\s\p{Z}]+""")
    }
}

@Composable
fun SmartSearchScreen(
    viewModel: StudyViewModel,
    modifier: Modifier = Modifier
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val subjects by viewModel.subjects.collectAsState()
    val notes by viewModel.notes.collectAsState()

    val desk = studyDeskColors(MaterialTheme.colorScheme.background == BgDark)
    val query = remember(searchQuery) { StudySearchPhrase(searchQuery) }
    val focus = LocalFocusManager.current
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    val filteredSubjects = subjects.filter {
        query.matches(it.name) || query.matches(it.code)
    }
    // Avoid scanning large imports on the UI thread or displaying the previous query's results.
    val matches by key(query, notes) {
        produceState<List<StudyNoteEntity>?>(null) {
            value = if (searchQuery.isBlank()) emptyList() else withContext(Dispatchers.Default) {
                notes.filter {
                    ensureActive()
                    query.matches(it.title) || query.matches(it.summary50Words) ||
                        query.matches(it.rawText) || query.matches(it.detailedExplanation)
                }
            }
        }
    }
    val filteredNotes = matches.orEmpty()

    notes.firstOrNull { it.id == openId }?.let { note ->
        val subject = subjects.firstOrNull { it.id == note.subjectId }
        AlertDialog(
            onDismissRequest = { openId = null },
            title = { Text(note.title, maxLines = 2) },
            text = {
                LazyColumn(Modifier.testTag("note_reader"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (note.summary50Words.isNotBlank() && note.summary50Words != note.rawText) {
                        item { Text("Summary", fontWeight = FontWeight.Bold) }
                        item { SelectionContainer { Text(note.summary50Words) } }
                    }
                    item { Text("Original notes", fontWeight = FontWeight.Bold) }
                    val sections = note.rawText.ifBlank { note.detailedExplanation }.chunked(2000)
                    items(sections) { section -> SelectionContainer { Text(section) } }
                    if (note.detailedExplanation.isNotBlank() && note.detailedExplanation != note.rawText && note.rawText.isNotBlank()) {
                        item { Text("Explanation", fontWeight = FontWeight.Bold) }
                        items(note.detailedExplanation.chunked(2000)) { section -> SelectionContainer { Text(section) } }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { openId = null }) { Text("Close") } },
            dismissButton = {
                if (subject != null) TextButton(onClick = {
                    openId = null
                    viewModel.selectSubject(subject)
                    viewModel.selectNote(note)
                    viewModel.navigateTo("SUBJECT_DETAIL")
                }) { Text("Open subject") }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(desk.canvas)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(16.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (searchQuery.isBlank()) {
                    item {
                        Text(
                            text = "Search by subject, code, title or a phrase from your saved notes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = desk.secondary,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    item {
                        Text(
                            text = when {
                                matches == null -> "Searching saved notes…"
                                filteredSubjects.isEmpty() && filteredNotes.isEmpty() -> "No matches. Try a shorter phrase."
                                else -> "Subjects  ${filteredSubjects.size}    ·    Notes  ${filteredNotes.size}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = desk.accent
                        )
                    }

                    items(filteredSubjects) { sub ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = MaterialTheme.colorScheme.surface,
                            borderColor = desk.divider,
                            onClick = {
                                viewModel.selectSubject(sub)
                                viewModel.navigateTo("SUBJECT_DETAIL")
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Book, contentDescription = null, tint = desk.accent, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(text = sub.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = desk.ink)
                                    Text(text = "${sub.code} • ${sub.semester}", style = MaterialTheme.typography.bodyMedium, color = desk.secondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    items(filteredNotes) { note ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = MaterialTheme.colorScheme.surface,
                            borderColor = desk.divider,
                            onClick = {
                                focus.clearFocus()
                                openId = note.id
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = desk.accent, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(text = note.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = desk.ink)
                                    Text(text = note.summary50Words.ifBlank { note.rawText }.take(100), style = MaterialTheme.typography.bodyMedium, color = desk.secondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            // Search sits near the thumb and moves above the IME.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = desk.ink)
                }

                Spacer(modifier = Modifier.width(10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    singleLine = true,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = { Text("Search subjects, formulas, definitions...", color = desk.secondary, fontSize = 13.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("global_search_input"),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = desk.accent,
                        unfocusedBorderColor = desk.divider,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = desk.accent) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", tint = desk.secondary)
                            }
                        }
                    }
                )
            }


        }
    }
}
