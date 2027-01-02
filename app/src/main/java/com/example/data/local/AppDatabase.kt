package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.security.MessageDigest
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

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        try {
            db.execSQL("ALTER TABLE study_notes ADD COLUMN keyPointsJson TEXT NOT NULL DEFAULT '[]'")
        } catch (e: Exception) {}
        try {
            db.execSQL("ALTER TABLE study_notes ADD COLUMN vivaQuestionsJson TEXT NOT NULL DEFAULT '[]'")
        } catch (e: Exception) {}
        try {
            db.execSQL("ALTER TABLE study_notes ADD COLUMN shortQuestionsJson TEXT NOT NULL DEFAULT '[]'")
        } catch (e: Exception) {}
        try {
            db.execSQL("ALTER TABLE study_notes ADD COLUMN mediumQuestionsJson TEXT NOT NULL DEFAULT '[]'")
        } catch (e: Exception) {}
        try {
            db.execSQL("ALTER TABLE study_notes ADD COLUMN longQuestionsJson TEXT NOT NULL DEFAULT '[]'")
        } catch (e: Exception) {}
        try {
            db.execSQL("ALTER TABLE study_notes ADD COLUMN mcqsJson TEXT NOT NULL DEFAULT '[]'")
        } catch (e: Exception) {}
        try {
            db.execSQL("ALTER TABLE study_notes ADD COLUMN revisionNotes TEXT NOT NULL DEFAULT ''")
        } catch (e: Exception) {}

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `uploaded_files` (
                `id` TEXT NOT NULL,
                `subjectId` TEXT NOT NULL,
                `unitId` TEXT NOT NULL,
                `fileName` TEXT NOT NULL,
                `fileType` TEXT NOT NULL,
                `fileSizeFormatted` TEXT NOT NULL,
                `storagePath` TEXT NOT NULL DEFAULT '',
                `extractedText` TEXT NOT NULL DEFAULT '',
                `uploadedAt` INTEGER NOT NULL DEFAULT 0,
                `status` TEXT NOT NULL DEFAULT 'UPLOADED',
                PRIMARY KEY(`id`)
            )
        """.trimIndent())
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE study_notes ADD COLUMN revisionStage INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE study_notes ADD COLUMN revisionDueAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE study_notes ADD COLUMN revisionCompletedAt INTEGER")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `question_papers` (
                `id` TEXT NOT NULL,
                `fileName` TEXT NOT NULL,
                `subject` TEXT NOT NULL,
                `examType` TEXT NOT NULL,
                `academicYear` TEXT NOT NULL DEFAULT '2024-2025',
                `department` TEXT NOT NULL DEFAULT 'Computer Science & Engineering',
                `semester` TEXT NOT NULL DEFAULT 'Semester 5',
                `fileType` TEXT NOT NULL DEFAULT 'PDF',
                `fileSizeFormatted` TEXT NOT NULL DEFAULT '1.2 MB',
                `storagePath` TEXT NOT NULL DEFAULT '',
                `uploadDate` INTEGER NOT NULL DEFAULT 0,
                `isBookmarked` INTEGER NOT NULL DEFAULT 0,
                `isDownloaded` INTEGER NOT NULL DEFAULT 1,
                `extractedQuestionsJson` TEXT NOT NULL DEFAULT '[]',
                `repeatedQuestionsJson` TEXT NOT NULL DEFAULT '[]',
                `markCategoriesJson` TEXT NOT NULL DEFAULT '{}',
                `importantQuestionsJson` TEXT NOT NULL DEFAULT '[]',
                `generatedAnswersJson` TEXT NOT NULL DEFAULT '{}',
                PRIMARY KEY(`id`)
            )
        """.trimIndent())
    }
}

@Database(
    entities = [
        SubjectEntity::class,
        UnitEntity::class,
        StudyNoteEntity::class,
        UploadedFileEntity::class,
        FlashcardEntity::class,
        QuizQuestionEntity::class,
        ChatMessageEntity::class,
        UserProfileEntity::class,
        QuestionPaperEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        const val LEGACY_SHARED_DATABASE = "studymate_db"
        private val instances = mutableMapOf<String, AppDatabase>()

        /** Null is the device-only workspace, never a cloud owner's cache. */
        internal fun databaseNameForOwner(ownerUid: String?): String {
            if (ownerUid == null) return "studymate_device_v2"
            require(ownerUid.isNotBlank()) { "A cloud workspace requires a verified owner." }
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(ownerUid.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
            return "studymate_owner_$digest"
        }

        fun getInstance(context: Context, ownerUid: String? = null): AppDatabase = synchronized(this) {
            val name = databaseNameForOwner(ownerUid)
            instances.getOrPut(name) {
                // The pre-isolation shared database is preserved untouched. Never guess which
                // account owned its records or destructively migrate user study materials.
                Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, name)
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
            }
        }
    }
}
