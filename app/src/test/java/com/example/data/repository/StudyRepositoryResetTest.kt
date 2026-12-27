package com.example.data.repository

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entities.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class StudyRepositoryResetTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: StudyRepository

    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Application>(), AppDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = StudyRepository(db.appDao())
    }

    @After fun close() { db.close() }

    @Test fun initializationIsIdempotentAndNeverOverwritesExistingProfile() = runBlocking {
        repository.seedInitialDataIfEmpty()
        assertEquals(UserProfileEntity(), repository.userProfile.first())
        assertTrue(repository.allUploadedFiles.first().isEmpty())
        assertTrue(repository.allNotes.first().isEmpty())
        repository.addSubject(SubjectEntity("s", "Synthetic", "S", "1"))
        repository.addUnit(UnitEntity("u", "s", 1, "Unit"))
        repository.saveUploadedFile(UploadedFileEntity("existing", "s", "u", "User.txt", "TXT", "1 B"))
        val customized = UserProfileEntity(name = "Synthetic student", xpPoints = 9)
        repository.updateProfile(customized)
        repository.seedInitialDataIfEmpty()
        assertEquals(customized, repository.userProfile.first())
        assertEquals(listOf("existing"), repository.allUploadedFiles.first().map { it.id })
    }

    @Test fun explicitResetRecreatesEmptyProfileAndClearsStudyRows() = runBlocking {
        repository.updateProfile(UserProfileEntity(name = "Synthetic student", xpPoints = 99))
        repository.addSubject(SubjectEntity("s", "Synthetic", "S", "1"))
        repository.addChatMessage(ChatMessageEntity(sender = "USER", message = "Test"))
        repository.clearAllUserData()
        assertEquals(UserProfileEntity(), repository.userProfile.first())
        assertTrue(repository.allSubjects.first().isEmpty())
        assertTrue(repository.allChatMessages.first().isEmpty())
        repository.seedInitialDataIfEmpty()
        assertEquals(UserProfileEntity(), repository.userProfile.first())
    }

    @Test fun subjectDeletionOnlyRemovesItsOwnRelatedRows() = runBlocking {
        for (id in listOf("a", "b")) {
            repository.addSubject(SubjectEntity(id, "Synthetic", id, "1"))
            repository.addUnit(UnitEntity("u-$id", id, 1, "Unit"))
            repository.saveNote(StudyNoteEntity("n-$id", id, "u-$id", "Note", "", "", ""))
            repository.saveUploadedFile(UploadedFileEntity("f-$id", id, "u-$id", "Test.txt", "TXT", "1 B"))
        }
        repository.deleteSubject("a")
        assertEquals(listOf("b"), repository.allSubjects.first().map { it.id })
        assertEquals(listOf("n-b"), repository.allNotes.first().map { it.id })
        assertEquals(listOf("f-b"), repository.allUploadedFiles.first().map { it.id })
        assertTrue(repository.getUnitsForSubject("a").first().isEmpty())
        assertEquals(listOf("u-b"), repository.getUnitsForSubject("b").first().map { it.id })
    }

    @Test fun resetRollsBackWhenProfileDeletionFails() = runBlocking {
        val profile = UserProfileEntity(name = "Synthetic student", xpPoints = 9)
        repository.updateProfile(profile)
        repository.addSubject(SubjectEntity("s", "Synthetic", "S", "1"))
        db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER block_profile_delete BEFORE DELETE ON user_profile BEGIN SELECT RAISE(ABORT, 'test rollback'); END"
        )
        assertTrue(runCatching { repository.clearAllUserData() }.isFailure)
        assertEquals(profile, repository.userProfile.first())
        assertEquals(listOf("s"), repository.allSubjects.first().map { it.id })
    }
}
