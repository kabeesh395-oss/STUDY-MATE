package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale
import com.example.data.local.entities.ChatMessageEntity
import com.example.ui.components.BenAvatar
import com.example.ui.components.BenMood
import com.example.ui.components.GlassCard
import com.example.ui.components.TypingIndicator
import com.example.ui.components.VoicePlayerBar
import com.example.ui.theme.BgDark
import com.example.ui.theme.CardDark
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueLight
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.SurfaceDark
import com.example.ui.viewmodel.StudyViewModel
import com.example.ui.viewmodel.MAX_CHAT_ATTACHMENT_CHARS

@Composable
fun AiChatScreen(
    viewModel: StudyViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var inputText by rememberSaveable { mutableStateOf("") }
    var useOnlyNotes by remember { mutableStateOf(false) }

    // Explanation Mode: BEGINNER, COLLEGE, EXAM, VIVA
    var selectedMode by remember { mutableStateOf("EXAM") }

    // Language: English, Tamil, Tanglish
    var selectedLanguage by remember { mutableStateOf("English") }

    // Output Generation Type
    var selectedFormat by remember { mutableStateOf<String?>(null) }

    // Only real, readable documents enter the owner-bound draft.
    val attachments by viewModel.chatAttachments.collectAsState()
    val readingAttachment by viewModel.readingChatAttachment.collectAsState()
    val attachmentError by viewModel.chatAttachmentError.collectAsState()

    // Activity Launchers for PDF and Image picking from device storage/album
    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            viewModel.attachChatDocument(uri, pdf = true)
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            viewModel.attachChatDocument(uri, pdf = false)
        }
    }

    // Speech To Text (Voice Input)
    var isListening by remember { mutableStateOf(false) }

    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isListening = false
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenTextList = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!spokenTextList.isNullOrEmpty()) {
                val recognizedText = spokenTextList[0]
                if (recognizedText.isNotBlank()) {
                    inputText = if (inputText.isBlank()) recognizedText else "$inputText $recognizedText"
                    Toast.makeText(context, "Captured voice question!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val localeCode = when (selectedLanguage) {
                "Tamil" -> "ta-IN"
                "Tanglish" -> "ta-IN"
                else -> "en-US"
            }
            val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeCode)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your question to Ben (AI Tutor)...")
            }
            try {
                isListening = true
                speechRecognizerLauncher.launch(speechIntent)
            } catch (e: Exception) {
                isListening = false
                Toast.makeText(context, "Speech recognition is not available on this device", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Microphone permission is required for voice input", Toast.LENGTH_SHORT).show()
        }
    }

    fun startVoiceInput() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            val localeCode = when (selectedLanguage) {
                "Tamil" -> "ta-IN"
                "Tanglish" -> "ta-IN"
                else -> "en-US"
            }
            val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeCode)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your question to Ben (AI Tutor)...")
            }
            try {
                isListening = true
                speechRecognizerLauncher.launch(speechIntent)
            } catch (e: Exception) {
                isListening = false
                Toast.makeText(context, "Speech recognition is not available on this device", Toast.LENGTH_SHORT).show()
            }
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val chatMessages by viewModel.chatMessages.collectAsState()
    val isThinking by viewModel.isAiThinking.collectAsState()
    val isPlayingVoice by viewModel.isPlayingVoice.collectAsState()
    val voiceText by viewModel.currentVoiceText.collectAsState()
    val voiceSpeed by viewModel.voiceSpeed.collectAsState()

    var ttsReady by remember { mutableStateOf(false) }
    val textToSpeech = remember(context) {
        TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
    }

    DisposableEffect(textToSpeech) {
        textToSpeech.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) { viewModel.stopVoicePlayback() }
            override fun onError(utteranceId: String?) { viewModel.stopVoicePlayback() }
        })
        onDispose {
            textToSpeech.stop()
            textToSpeech.shutdown()
        }
    }

    LaunchedEffect(ttsReady, selectedLanguage) {
        if (ttsReady) {
            val locale = when (selectedLanguage) {
                "Tamil", "Tanglish" -> Locale("ta", "IN")
                else -> Locale.US
            }
            textToSpeech.language = locale
        }
    }

    fun stopSpeech() {
        textToSpeech.stop()
        viewModel.stopVoicePlayback()
    }

    fun speakSpeech(text: String) {
        if (!ttsReady) {
            Toast.makeText(context, "Voice reader is still starting. Try again.", Toast.LENGTH_SHORT).show()
            return
        }
        val locale = when (selectedLanguage) {
            "Tamil", "Tanglish" -> Locale("ta", "IN")
            else -> Locale.US
        }
        val languageResult = textToSpeech.setLanguage(locale)
        if (languageResult == TextToSpeech.LANG_MISSING_DATA ||
            languageResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            Toast.makeText(context, "Voice language is unavailable on this device.", Toast.LENGTH_LONG).show()
            viewModel.stopVoicePlayback()
            return
        }
        textToSpeech.stop()
        textToSpeech.setSpeechRate(voiceSpeed)
        textToSpeech.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "studymate-voice-" + System.currentTimeMillis()
        )
        viewModel.startVoicePlayback(text)
    }

    // Requirement 4: Quick Prompt Chips
    val quickPrompts = listOf(
        "Explain this",
        "Summarize",
        "Important Questions",
        "Quiz Me",
        "Flashcards",
        "Viva Questions",
        "Formula Sheet"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.navigateTo("HOME") },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(CardDark)
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = PrimaryText)
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    BenAvatar(mood = if (isThinking) BenMood.THINKING else BenMood.HAPPY, size = 42.dp)

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Ben • AI Tutor",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryText
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = "Personal AI Study Companion",
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 11.sp,
                            color = ElectricBlueLight
                        )
                    }
                }

                IconButton(
                    onClick = { viewModel.clearChat() },
                    modifier = Modifier.testTag("clear_chat_btn")
                ) {
                    Icon(Icons.Default.Clear, contentDescription = "Clear Chat", tint = SecondaryText)
                }
            }

            // 2. Control Bar (Modes, Language, Formats)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardDark)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Row A: Notes Context Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (useOnlyNotes) "🔒 Rely strictly on uploaded study notes" else "🌐 Notes + AI Textbook Knowledge",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.sp,
                        color = if (useOnlyNotes) ElectricBlueLight else SecondaryText,
                        fontWeight = FontWeight.SemiBold
                    )

                    Switch(
                        checked = useOnlyNotes,
                        onCheckedChange = { useOnlyNotes = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PrimaryText,
                            checkedTrackColor = ElectricBlue,
                            uncheckedThumbColor = SecondaryText,
                            uncheckedTrackColor = SurfaceDark
                        ),
                        modifier = Modifier.testTag("notes_only_switch")
                    )
                }

                // Row B: Explanation Mode Pills (Beginner, College, Exam, Viva)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.School, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mode:", style = MaterialTheme.typography.labelMedium, color = SecondaryText, fontSize = 11.sp)

                    Spacer(modifier = Modifier.width(8.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { ControlPill("🌱 Beginner", selectedMode == "BEGINNER") { selectedMode = "BEGINNER" } }
                        item { ControlPill("🏛️ College", selectedMode == "COLLEGE") { selectedMode = "COLLEGE" } }
                        item { ControlPill("📝 Exam", selectedMode == "EXAM") { selectedMode = "EXAM" } }
                        item { ControlPill("🎙️ Viva Voce", selectedMode == "VIVA") { selectedMode = "VIVA" } }
                    }
                }

                // Row C: Language Pills (English, Tamil, Tanglish)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = CyberPurple, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Language:", style = MaterialTheme.typography.labelMedium, color = SecondaryText, fontSize = 11.sp)

                    Spacer(modifier = Modifier.width(8.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { ControlPill("🇬🇧 English", selectedLanguage == "English") { selectedLanguage = "English" } }
                        item { ControlPill("🇮🇳 தமிழ் (Tamil)", selectedLanguage == "Tamil") { selectedLanguage = "Tamil" } }
                        item { ControlPill("🗣️ Tanglish", selectedLanguage == "Tanglish") { selectedLanguage = "Tanglish" } }
                    }
                }

                // Row D: Specific AI Format Outputs
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val formats = listOf(
                        "2-Mark Qs" to "2-Mark Questions",
                        "5-Mark Qs" to "5-Mark Questions",
                        "13/16-Mark" to "13/16-Mark Answer",
                        "MCQs" to "Multiple Choice Questions",
                        "Flashcards" to "Flashcards",
                        "Mind Map" to "Mind Map",
                        "Flowchart" to "Flowchart"
                    )
                    items(formats) { (label, fmtKey) ->
                        val isSel = selectedFormat == fmtKey
                        ControlPill(
                            label = label,
                            isSelected = isSel,
                            activeColor = CyberPurple,
                            onClick = { selectedFormat = if (isSel) null else fmtKey }
                        )
                    }
                }
            }

            // Voice Player if active
            if (voiceText.isNotBlank()) {
                VoicePlayerBar(
                    text = voiceText,
                    isPlaying = isPlayingVoice,
                    speed = voiceSpeed,
                    onTogglePlay = { if (isPlayingVoice) stopSpeech() else speakSpeech(voiceText) },
                    onSpeedChange = { viewModel.setVoiceSpeed(it) }
                )
            }

            val listState = rememberLazyListState()

            LaunchedEffect(chatMessages.size, isThinking) {
                if (chatMessages.isNotEmpty()) {
                    listState.animateScrollToItem(chatMessages.size - 1)
                }
            }

            // 3. Chat Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                if (chatMessages.isEmpty()) {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            backgroundColor = SurfaceDark,
                            borderColor = GlassBorder
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                BenAvatar(mood = BenMood.HAPPY, size = 80.dp)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Hello Kabeesh 👋",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryText
                                )
                                Text(
                                    text = "I'm Ben, your personal AI study assistant.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ElectricBlueLight,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("I can help you with:", style = MaterialTheme.typography.labelLarge, color = SecondaryText)
                                    Text("• Explain topics & concepts deeply", style = MaterialTheme.typography.bodySmall, color = PrimaryText)
                                    Text("• Summarize PDFs & uploaded notes", style = MaterialTheme.typography.bodySmall, color = PrimaryText)
                                    Text("• Create flashcards & generate MCQs", style = MaterialTheme.typography.bodySmall, color = PrimaryText)
                                    Text("• Generate 2, 5, 10, 13, 16 mark exam answers", style = MaterialTheme.typography.bodySmall, color = PrimaryText)
                                    Text("• Explain in Beginner, College, Exam modes", style = MaterialTheme.typography.bodySmall, color = PrimaryText)
                                    Text("• Multilingual: English, Tamil, Tanglish", style = MaterialTheme.typography.bodySmall, color = PrimaryText)
                                }
                            }
                        }
                    }
                }

                items(chatMessages) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        onReadVoice = { if (isPlayingVoice && voiceText == msg.message) stopSpeech() else speakSpeech(msg.message) },
                        onCopyText = {
                            clipboardManager.setText(AnnotatedString(msg.message))
                            Toast.makeText(context, "Copied response to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        onShareText = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "StudyMate AI Response")
                                putExtra(Intent.EXTRA_TEXT, msg.message)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share AI Response"))
                        },
                        onSaveToNotes = {
                            viewModel.saveChatMessageToNotes(msg) { result ->
                                val status = result.fold(
                                    onSuccess = { created ->
                                        if (created) "Saved to Study Notes!" else "Already in Study Notes."
                                    },
                                    onFailure = { "Couldn’t save this reply. Try again." }
                                )
                                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }

                if (isThinking) {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .padding(vertical = 6.dp),
                            backgroundColor = SurfaceDark,
                            borderColor = ElectricBlue
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TypingIndicator()
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "StudyMate AI is thinking...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ElectricBlueLight,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "Generating ${selectedFormat ?: "explanation"} in $selectedLanguage",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SecondaryText,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Quick Prompt Chips Row
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quickPrompts) { prompt ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceDark)
                            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                            .clickable {
                                inputText = prompt
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 11.sp,
                            color = SecondaryText,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // 5. Active Attachment Chips Bar & Voice Status
            if (isListening || attachments.isNotEmpty() || readingAttachment || attachmentError != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isListening) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(StatusDanger.copy(alpha = 0.15f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Listening", tint = StatusDanger, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Listening... Speak your study question now",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusDanger,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (readingAttachment) {
                        Text("Reading document text on this device…", color = PrimaryText,
                            modifier = Modifier.testTag("chat_attachment_reading"))
                    }
                    attachmentError?.let { error ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(error, modifier = Modifier.weight(1f).testTag("chat_attachment_error"),
                                style = MaterialTheme.typography.bodySmall, color = PrimaryText)
                            IconButton(onClick = viewModel::dismissChatAttachmentError) {
                                Icon(Icons.Default.Clear, contentDescription = "Dismiss attachment error", tint = SecondaryText)
                            }
                        }
                    }
                    if (attachments.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(attachments, key = { it.pdf }) { file ->
                                AttachmentBadge(
                                    icon = if (file.pdf) Icons.Default.PictureAsPdf else Icons.Default.Image,
                                    label = file.name,
                                    onRemove = { viewModel.removeChatAttachment(file.pdf) }
                                )
                            }
                        }
                        Text(
                            "Extracted text only. Send uses up to $MAX_CHAT_ATTACHMENT_CHARS characters per file and may share them with your configured AI provider.",
                            style = MaterialTheme.typography.bodySmall, color = SecondaryText
                        )
                    }
                }
            }

            // 6. Input Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Attach PDF Button
                IconButton(
                    onClick = {
                        try {
                            pdfPickerLauncher.launch("application/pdf")
                        } catch (_: Exception) {
                            Toast.makeText(context, "No PDF picker available. Import or paste the text instead.", Toast.LENGTH_LONG).show()
                        }
                    },
                    enabled = !readingAttachment && !isThinking,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = "Attach PDF",
                        tint = if (attachments.any { it.pdf }) ElectricBlue else SecondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Attach Image Button
                IconButton(
                    onClick = {
                        try {
                            imagePickerLauncher.launch("image/*")
                        } catch (_: Exception) {
                            Toast.makeText(context, "No photo picker available. Import or paste the text instead.", Toast.LENGTH_LONG).show()
                        }
                    },
                    enabled = !readingAttachment && !isThinking,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = "Attach Image",
                        tint = if (attachments.any { !it.pdf }) ElectricBlue else SecondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask anything to your AI tutor...", color = SecondaryText, fontSize = 13.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field"),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = GlassBorder,
                        focusedContainerColor = CardDark,
                        unfocusedContainerColor = CardDark
                    ),
                    trailingIcon = {
                        IconButton(onClick = { startVoiceInput() }) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice Input",
                                tint = if (isListening) StatusDanger else ElectricBlue
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        if (viewModel.sendChatMessage(
                                userPrompt = inputText,
                                useOnlyNotes = useOnlyNotes,
                                modeOverride = selectedMode,
                                language = selectedLanguage,
                                outputFormat = selectedFormat
                            )) inputText = ""
                    },
                    enabled = !isThinking && !readingAttachment && attachmentError == null &&
                        (inputText.isNotBlank() || attachments.isNotEmpty()),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ElectricBlue)
                        .size(48.dp)
                        .testTag("send_chat_btn")
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Send", tint = PrimaryText)
                }
            }
        }
    }
}

@Composable
fun ControlPill(
    label: String,
    isSelected: Boolean,
    activeColor: Color = ElectricBlue,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) activeColor.copy(alpha = 0.25f) else SurfaceDark)
            .border(1.dp, if (isSelected) activeColor else GlassBorder, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 11.sp,
            color = if (isSelected) PrimaryText else SecondaryText,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun AttachmentBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onRemove: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ElectricBlue.copy(alpha = 0.15f))
            .border(1.dp, ElectricBlue.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, modifier = Modifier.widthIn(max = 180.dp),
                style = MaterialTheme.typography.labelMedium, color = PrimaryText,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconButton(onClick = onRemove, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Clear, contentDescription = "Remove $label", tint = SecondaryText,
                    modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun ChatMessageBubble(
    message: ChatMessageEntity,
    onReadVoice: () -> Unit,
    onCopyText: () -> Unit,
    onShareText: () -> Unit,
    onSaveToNotes: () -> Unit
) {
    val isUser = message.sender == "USER"
    val isSystem = message.sender == "SYSTEM"
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(if (isUser) 0.8f else 0.92f),
            backgroundColor = if (isUser) ElectricBlue.copy(alpha = 0.2f) else colors.surface,
            borderColor = if (isUser) ElectricBlue else colors.outline,
            cornerRadius = 18.dp
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // Top Action Bar on AI Bubble
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isUser) "You" else if (isSystem) "AI status" else "AI-generated • verify with notes",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isUser) ElectricBlueLight else CyberPurple,
                        fontSize = 11.sp
                    )

                    if (!isUser && !isSystem) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            // Read Aloud
                            IconButton(onClick = onReadVoice, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Default.VolumeUp, contentDescription = "Read Aloud", tint = colors.onSurfaceVariant, modifier = Modifier.size(15.dp))
                            }
                            // Copy Response
                            IconButton(onClick = onCopyText, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Response", tint = colors.onSurfaceVariant, modifier = Modifier.size(15.dp))
                            }
                            // Share Response
                            IconButton(onClick = onShareText, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Default.Share, contentDescription = "Share Response", tint = colors.onSurfaceVariant, modifier = Modifier.size(15.dp))
                            }
                            // Save to Notes
                            IconButton(onClick = onSaveToNotes, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Default.Bookmark, contentDescription = "Save to Notes", tint = ElectricBlue, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (message.isCode) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.background)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = message.message,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            color = colors.onSurface,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    Text(
                        text = message.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurface,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

