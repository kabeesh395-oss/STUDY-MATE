package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entities.ChatMessageEntity
import com.example.data.local.entities.FlashcardEntity
import com.example.data.local.entities.QuestionPaperEntity
import com.example.data.local.entities.QuizQuestionEntity
import com.example.data.local.entities.StudyNoteEntity
import com.example.data.local.entities.SubjectEntity
import com.example.data.local.entities.UnitEntity
import com.example.data.local.entities.UploadedFileEntity
import com.example.data.local.entities.UserProfileEntity
import com.example.data.local.completeRevisionReview
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // Subjects
    @Query("SELECT * FROM subjects ORDER BY displayOrder ASC, isFavorite DESC")
    fun getAllSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE id = :subjectId")
    suspend fun getSubjectById(subjectId: String): SubjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SubjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<SubjectEntity>)

    @Query("DELETE FROM subjects WHERE id = :subjectId")
    suspend fun deleteSubjectById(subjectId: String)

    @Update
    suspend fun updateSubject(subject: SubjectEntity)

    // Units
    @Query("SELECT * FROM units WHERE subjectId = :subjectId ORDER BY unitNumber ASC")
    fun getUnitsForSubject(subjectId: String): Flow<List<UnitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnit(unit: UnitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnits(units: List<UnitEntity>)

    @Update
    suspend fun updateUnit(unit: UnitEntity)

    @Query("DELETE FROM units WHERE id = :unitId")
    suspend fun deleteUnitById(unitId: String)

    @Query("DELETE FROM units WHERE subjectId = :subjectId")
    suspend fun deleteUnitsForSubject(subjectId: String)

    @Query("DELETE FROM study_notes WHERE subjectId = :subjectId")
    suspend fun deleteNotesForSubject(subjectId: String)

    @Query("DELETE FROM uploaded_files WHERE subjectId = :subjectId")
    suspend fun deleteUploadedFilesForSubject(subjectId: String)

    @Query("DELETE FROM flashcards WHERE subjectId = :subjectId")
    suspend fun deleteFlashcardsForSubject(subjectId: String)

    @Query("DELETE FROM quiz_questions WHERE subjectId = :subjectId")
    suspend fun deleteQuizQuestionsForSubject(subjectId: String)

    // All related rows change together; cancellation or a SQL failure rolls back the deletion.
    @Transaction
    suspend fun deleteSubjectWithContent(subjectId: String) {
        deleteUnitsForSubject(subjectId)
        deleteNotesForSubject(subjectId)
        deleteUploadedFilesForSubject(subjectId)
        deleteFlashcardsForSubject(subjectId)
        deleteQuizQuestionsForSubject(subjectId)
        deleteSubjectById(subjectId)
    }

    // Notes
    @Query("SELECT * FROM study_notes WHERE subjectId = :subjectId AND unitId = :unitId ORDER BY uploadedAt DESC")
    fun getNotesForUnit(subjectId: String, unitId: String): Flow<List<StudyNoteEntity>>

    @Query("SELECT * FROM study_notes WHERE subjectId = :subjectId")
    fun getNotesForSubject(subjectId: String): Flow<List<StudyNoteEntity>>

    @Query("SELECT * FROM study_notes ORDER BY uploadedAt DESC")
    fun getAllNotes(): Flow<List<StudyNoteEntity>>

    @Query("SELECT * FROM study_notes WHERE id = :noteId LIMIT 1")
    suspend fun getNoteById(noteId: String): StudyNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: StudyNoteEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNoteIfAbsent(note: StudyNoteEntity): Long

    @Update
    suspend fun updateNote(note: StudyNoteEntity)

    @Transaction
    suspend fun insertSmartNotesDraft(note: StudyNoteEntity, file: UploadedFileEntity): Boolean {
        if (insertNoteIfAbsent(note) == -1L) return false
        insertUploadedFile(file)
        return true
    }

    // Uploaded Files
    @Query("SELECT * FROM uploaded_files ORDER BY uploadedAt DESC")
    fun getAllUploadedFiles(): Flow<List<UploadedFileEntity>>

    @Query("SELECT * FROM uploaded_files WHERE subjectId = :subjectId")
    fun getUploadedFilesForSubject(subjectId: String): Flow<List<UploadedFileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUploadedFile(file: UploadedFileEntity)

    @Query("DELETE FROM uploaded_files WHERE id = :fileId")
    suspend fun deleteUploadedFileById(fileId: String)

    @Update
    suspend fun updateUploadedFile(file: UploadedFileEntity)

    // Flashcards
    @Query("SELECT * FROM flashcards WHERE subjectId = :subjectId")
    fun getFlashcardsForSubject(subjectId: String): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards")
    fun getAllFlashcards(): Flow<List<FlashcardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcards(flashcards: List<FlashcardEntity>)

    @Update
    suspend fun updateFlashcard(flashcard: FlashcardEntity)

    // Quizzes
    @Query("SELECT * FROM quiz_questions WHERE subjectId = :subjectId")
    fun getQuizForSubject(subjectId: String): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_questions")
    fun getAllQuizQuestions(): Flow<List<QuizQuestionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizQuestions(questions: List<QuizQuestionEntity>)

    // Chat
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAllChatMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatHistory()

    // Profile
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun getUserProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    suspend fun getUserProfileSnapshot(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: UserProfileEntity)

    @Transaction
    suspend fun completeRevisionReviewAndReward(noteId: String, now: Long, rewardXp: Int): Boolean {
        val note = getNoteById(noteId) ?: return false
        val updated = completeRevisionReview(note, now) ?: return false
        updateNote(updated)
        val profile = getUserProfileSnapshot() ?: UserProfileEntity()
        insertOrUpdateProfile(
            profile.copy(
                xpPoints = profile.xpPoints + rewardXp,
                coins = profile.coins + (rewardXp / 5)
            )
        )
        return true
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProfileIfAbsent(profile: UserProfileEntity): Long

    // Question Papers
    @Query("SELECT * FROM question_papers ORDER BY uploadDate DESC")
    fun getAllQuestionPapers(): Flow<List<QuestionPaperEntity>>

    @Query("SELECT * FROM question_papers WHERE subject = :subject ORDER BY uploadDate DESC")
    fun getQuestionPapersForSubject(subject: String): Flow<List<QuestionPaperEntity>>

    @Query("SELECT * FROM question_papers WHERE examType = :examType ORDER BY uploadDate DESC")
    fun getQuestionPapersForExamType(examType: String): Flow<List<QuestionPaperEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestionPaper(paper: QuestionPaperEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestionPapers(papers: List<QuestionPaperEntity>)

    @Query("SELECT * FROM question_papers WHERE id = :paperId LIMIT 1")
    suspend fun getQuestionPaperById(paperId: String): QuestionPaperEntity?

    @Query("DELETE FROM question_papers WHERE id = :paperId")
    suspend fun deleteQuestionPaperById(paperId: String)

    @Update
    suspend fun updateQuestionPaper(paper: QuestionPaperEntity)

    // Clear Methods for Account Isolation & Reset
    @Query("DELETE FROM subjects")
    suspend fun clearAllSubjects()

    @Query("DELETE FROM units")
    suspend fun clearAllUnits()

    @Query("DELETE FROM study_notes")
    suspend fun clearAllNotes()

    @Query("DELETE FROM uploaded_files")
    suspend fun clearAllUploadedFiles()

    @Query("DELETE FROM flashcards")
    suspend fun clearAllFlashcards()

    @Query("DELETE FROM quiz_questions")
    suspend fun clearAllQuizQuestions()

    @Query("DELETE FROM question_papers")
    suspend fun clearAllQuestionPapers()

    @Query("DELETE FROM user_profile")
    suspend fun clearUserProfile()

    @Transaction
    suspend fun resetStudyData() {
        clearAllSubjects()
        clearAllUnits()
        clearAllNotes()
        clearAllUploadedFiles()
        clearAllFlashcards()
        clearAllQuizQuestions()
        clearAllQuestionPapers()
        clearChatHistory()
        clearUserProfile()
        insertProfileIfAbsent(UserProfileEntity())
    }
}
