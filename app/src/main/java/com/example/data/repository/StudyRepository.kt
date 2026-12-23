package com.example.data.repository

import com.example.data.remote.OpenRouterFreeClient

import android.content.Context
import com.example.data.local.dao.AppDao
import com.example.data.local.entities.ChatMessageEntity
import com.example.data.local.entities.FlashcardEntity
import com.example.data.local.entities.QuestionPaperEntity
import com.example.data.local.entities.QuizQuestionEntity
import com.example.data.local.entities.StudyNoteEntity
import com.example.data.local.entities.SubjectEntity
import com.example.data.local.entities.UnitEntity
import com.example.data.local.entities.UploadedFileEntity
import com.example.data.local.entities.UserProfileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.io.IOException
import java.util.UUID

class StudyRepository(val appDao: AppDao) {

    val allSubjects: Flow<List<SubjectEntity>> = appDao.getAllSubjects()
    val allNotes: Flow<List<StudyNoteEntity>> = appDao.getAllNotes()
    val allUploadedFiles: Flow<List<UploadedFileEntity>> = appDao.getAllUploadedFiles()
    val allFlashcards: Flow<List<FlashcardEntity>> = appDao.getAllFlashcards()
    val allQuizQuestions: Flow<List<QuizQuestionEntity>> = appDao.getAllQuizQuestions()
    val allChatMessages: Flow<List<ChatMessageEntity>> = appDao.getAllChatMessages()
    val userProfile: Flow<UserProfileEntity?> = appDao.getUserProfile()
    val allQuestionPapers: Flow<List<QuestionPaperEntity>> = appDao.getAllQuestionPapers()

    fun getUnitsForSubject(subjectId: String): Flow<List<UnitEntity>> = appDao.getUnitsForSubject(subjectId)
    fun getNotesForSubject(subjectId: String): Flow<List<StudyNoteEntity>> = appDao.getNotesForSubject(subjectId)
    fun getNotesForUnit(subjectId: String, unitId: String): Flow<List<StudyNoteEntity>> = appDao.getNotesForUnit(subjectId, unitId)
    fun getFlashcardsForSubject(subjectId: String): Flow<List<FlashcardEntity>> = appDao.getFlashcardsForSubject(subjectId)
    fun getQuizForSubject(subjectId: String): Flow<List<QuizQuestionEntity>> = appDao.getQuizForSubject(subjectId)

    suspend fun addSubject(subject: SubjectEntity) {
        appDao.insertSubject(subject)
    }

    suspend fun updateSubject(subject: SubjectEntity) {
        appDao.updateSubject(subject)
    }

    suspend fun deleteSubject(subjectId: String) {
        appDao.deleteSubjectById(subjectId)
        appDao.deleteUnitsForSubject(subjectId)
        appDao.deleteNotesForSubject(subjectId)
        appDao.deleteUploadedFilesForSubject(subjectId)
        appDao.deleteFlashcardsForSubject(subjectId)
        appDao.deleteQuizQuestionsForSubject(subjectId)
    }

    suspend fun addUnit(unit: UnitEntity) {
        appDao.insertUnit(unit)
    }

    suspend fun updateUnit(unit: UnitEntity) {
        appDao.updateUnit(unit)
    }

    suspend fun deleteUnit(unitId: String) {
        appDao.deleteUnitById(unitId)
    }

    suspend fun saveNote(note: StudyNoteEntity) {
        appDao.insertNote(note)
    }

    suspend fun saveNoteIfAbsent(note: StudyNoteEntity): Boolean = appDao.insertNoteIfAbsent(note) != -1L

    suspend fun saveSmartNotesDraft(note: StudyNoteEntity, file: UploadedFileEntity): Boolean =
        appDao.insertSmartNotesDraft(note, file)

    suspend fun updateNote(note: StudyNoteEntity) = appDao.updateNote(note)

    fun hasFreeAiSession(): Boolean = OpenRouterFreeClient.hasValidApiKey()

    suspend fun saveUploadedFile(file: UploadedFileEntity) {
        appDao.insertUploadedFile(file)
    }

    suspend fun deleteUploadedFile(fileId: String) {
        appDao.deleteUploadedFileById(fileId)
    }

    suspend fun updateUploadedFile(file: UploadedFileEntity) {
        appDao.updateUploadedFile(file)
    }

    suspend fun saveFlashcards(flashcards: List<FlashcardEntity>) {
        appDao.insertFlashcards(flashcards)
    }

    suspend fun updateFlashcard(flashcard: FlashcardEntity) {
        appDao.updateFlashcard(flashcard)
    }

    suspend fun saveQuizQuestions(questions: List<QuizQuestionEntity>) {
        appDao.insertQuizQuestions(questions)
    }

    suspend fun addChatMessage(message: ChatMessageEntity) {
        appDao.insertChatMessage(message)
    }

    suspend fun clearChatHistory() {
        appDao.clearChatHistory()
    }

    suspend fun updateProfile(profile: UserProfileEntity) {
        appDao.insertOrUpdateProfile(profile)
    }

    suspend fun saveQuestionPaper(paper: QuestionPaperEntity) {
        appDao.insertQuestionPaper(paper)
    }

    suspend fun deleteQuestionPaper(paperId: String) {
        try {
            val paper = appDao.getQuestionPaperById(paperId)
            if (paper != null && paper.storagePath.isNotBlank()) {
                val file = java.io.File(paper.storagePath)
                if (file.exists()) {
                    file.delete()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        appDao.deleteQuestionPaperById(paperId)
    }

    suspend fun updateQuestionPaper(paper: QuestionPaperEntity) {
        appDao.updateQuestionPaper(paper)
    }

    suspend fun processAndSaveUploadedDocuments(
        context: Context,
        uris: List<android.net.Uri>,
        subject: String,
        examType: String,
        academicYear: String,
        department: String,
        semester: String,
        customTitle: String? = null,
        fileTypeOverride: String? = null,
        onProgress: (stepText: String) -> Unit
    ): List<QuestionPaperEntity> = withContext(Dispatchers.IO) {
        val savedPapers = mutableListOf<QuestionPaperEntity>()
        val allocatedFiles = mutableListOf<java.io.File>()
        val distinctUris = uris.distinct()
        val contentResolver = context.contentResolver
        val papersDir = java.io.File(context.filesDir, "uploaded_papers")
        if (!papersDir.isDirectory && !papersDir.mkdirs()) {
            throw IOException("Unable to prepare local paper storage.")
        }

        var committed = false
        try {
            distinctUris.forEachIndexed { index, uri ->
                currentCoroutineContext().ensureActive()
                onProgress("Processing document ${index + 1} of ${distinctUris.size}...")

                var originalFileName: String? = null
                var fileSize: Long = 0L

                try {
                    contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        val sizeIndex = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                        if (cursor.moveToFirst()) {
                            if (nameIndex != -1 && !cursor.isNull(nameIndex)) {
                                originalFileName = cursor.getString(nameIndex)
                            }
                            if (sizeIndex != -1 && !cursor.isNull(sizeIndex)) {
                                fileSize = cursor.getLong(sizeIndex)
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                if (originalFileName.isNullOrBlank()) {
                    originalFileName = "Doc_${System.currentTimeMillis()}"
                }

                if (fileSize <= 0) {
                    try {
                        contentResolver.openInputStream(uri)?.use { stream ->
                            fileSize = stream.available().toLong()
                        }
                    } catch (e: Exception) {
                        fileSize = 1024L
                    }
                }

                val formattedSize = if (fileSize >= 1024 * 1024) {
                    "%.1f MB".format(fileSize / (1024.0 * 1024.0))
                } else {
                    "%.0f KB".format((fileSize / 1024.0).coerceAtLeast(1.0))
                }

                val fileExt = originalFileName!!.substringAfterLast('.', "").lowercase()
                val detectedType = when {
                    fileExt in listOf("pdf") -> "PDF"
                    fileExt in listOf("ppt", "pptx") -> "PPT"
                    fileExt in listOf("doc", "docx") -> "DOCX"
                    fileExt in listOf("jpg", "jpeg", "png", "webp", "bmp", "heic") -> "IMAGE"
                    !fileTypeOverride.isNullOrBlank() && fileTypeOverride != "PDF" -> fileTypeOverride.uppercase()
                    fileExt.isNotBlank() -> fileExt.uppercase()
                    else -> "PDF"
                }

                val baseTitle = if (!customTitle.isNullOrBlank() && distinctUris.size == 1) {
                    if (customTitle.contains(".")) customTitle else "$customTitle.${if (fileExt.isNotBlank()) fileExt else detectedType.lowercase()}"
                } else {
                    originalFileName!!
                }

                val cleanBaseName = baseTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val paperId = "qp_" + UUID.randomUUID()
                val preferredName = java.io.File(papersDir, cleanBaseName)
                val destinationFile = if (preferredName.createNewFile()) {
                    preferredName
                } else {
                    java.io.File(papersDir, "${paperId}_$cleanBaseName").also {
                        if (!it.createNewFile()) throw IOException("Unable to allocate a paper file.")
                    }
                }
                allocatedFiles.add(destinationFile)

                onProgress("Preparing $cleanBaseName for offline storage...")
                contentResolver.openInputStream(uri)?.use { inputStream ->
                    java.io.FileOutputStream(destinationFile).use { outputStream ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = inputStream.read(buffer)
                            if (read < 0) break
                            outputStream.write(buffer, 0, read)
                        }
                    }
                } ?: throw IOException("Unable to read a selected document.")

                val paperEntity = createUploadedQuestionPaper(
                    id = paperId,
                    fileName = baseTitle,
                    subject = subject,
                    examType = examType,
                    academicYear = academicYear,
                    department = department,
                    semester = semester,
                    fileType = detectedType,
                    fileSizeFormatted = formattedSize,
                    storagePath = destinationFile.absolutePath,
                    uploadDate = System.currentTimeMillis()
                )

                savedPapers.add(paperEntity)
            }

            // Room inserts the complete list in one transaction. No rows appear on partial copy failure.
            currentCoroutineContext().ensureActive()
            withContext(NonCancellable) {
                appDao.insertQuestionPapers(savedPapers)
                committed = true
            }
            savedPapers
        } finally {
            if (!committed) allocatedFiles.forEach { it.delete() }
        }
    }

    suspend fun generateAiResponse(
        prompt: String,
        systemPrompt: String = "You are StudyMate AI, a world-class personal engineering study assistant. Be encouraging, clear, precise, and educational with markdown formatting.",
        modelOverride: String? = null
    ): String {
        // Legacy model preferences cannot select a paid or Gemini model.
        // The transport always uses one explicitly free model.
        return OpenRouterFreeClient.generateText(prompt, systemPrompt)
            ?: "Unable to connect to the AI model right now. Enable free AI in Settings, check your connection or free quota, and try again. Uploaded notes remain available."

    }

    // Clear all user data from local database for fresh account creation & logout
    suspend fun clearAllUserData() {
        appDao.clearAllSubjects()
        appDao.clearAllUnits()
        appDao.clearAllNotes()
        appDao.clearAllUploadedFiles()
        appDao.clearAllFlashcards()
        appDao.clearAllQuizQuestions()
        appDao.clearAllQuestionPapers()
        appDao.clearChatHistory()
        appDao.clearUserProfile()
    }

    // Initialize user profile for brand new installation/account without any fake data
    suspend fun seedInitialDataIfEmpty(context: Context) {
        val prefs = context.getSharedPreferences("studymate_app_prefs", Context.MODE_PRIVATE)
        val hasSeeded = prefs.getBoolean("has_seeded_initial_data_v2", false)
        if (hasSeeded) {
            return
        }

        val existingProfile = userProfile.firstOrNull()
        if (existingProfile == null) {
            val profile = UserProfileEntity(
                name = "Student",
                college = "Not set",
                department = "Not set",
                semester = "Not set",
                semesterProgressPercent = 0,
                streakDays = 0,
                xpPoints = 0,
                coins = 0
            )
            appDao.insertOrUpdateProfile(profile)
        }

        prefs.edit().putBoolean("has_seeded_initial_data_v2", true).apply()
    }
}
