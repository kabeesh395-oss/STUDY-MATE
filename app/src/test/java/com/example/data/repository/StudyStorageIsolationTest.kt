package com.example.data.repository

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entities.ChatMessageEntity
import com.example.data.local.entities.SubjectEntity
import com.example.data.local.entities.UserProfileEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class StudyStorageIsolationTest {
    @Test fun databaseNamesAreStableDistinctAndDoNotExposeRawUid() {
        val a = AppDatabase.databaseNameForOwner("synthetic-a")
        assertEquals(a, AppDatabase.databaseNameForOwner("synthetic-a"))
        assertNotEquals(a, AppDatabase.databaseNameForOwner("synthetic-b"))
        assertNotEquals(a, AppDatabase.databaseNameForOwner(null))
        assertNotEquals(AppDatabase.LEGACY_SHARED_DATABASE, AppDatabase.databaseNameForOwner(null))
        assertFalse(a.contains("synthetic-a"))
        assertTrue(a.matches(Regex("studymate_owner_[0-9a-f]{64}")))
        assertTrue(runCatching { AppDatabase.databaseNameForOwner("") }.isFailure)
    }

    @Test fun accountADataIsNotVisibleToAccountBOrDeviceWorkspace() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val suffix = UUID.randomUUID().toString()
        val aUid = "qa-a-$suffix"
        val a = StudyRepository(AppDatabase.getInstance(context, aUid).appDao())
        val b = StudyRepository(AppDatabase.getInstance(context, "qa-b-$suffix").appDao())
        val local = StudyRepository(AppDatabase.getInstance(context).appDao())
        val subjectId = "qa-subject-$suffix"
        val message = "qa-message-$suffix"
        a.addSubject(SubjectEntity(subjectId, "Synthetic", "QA", "1"))
        a.addChatMessage(ChatMessageEntity(sender = "USER", message = message))
        a.updateProfile(UserProfileEntity(name = "QA $suffix"))
        assertTrue(a.allSubjects.first().any { it.id == subjectId })
        for (other in listOf(b, local)) {
            assertFalse(other.allSubjects.first().any { it.id == subjectId })
            assertFalse(other.allChatMessages.first().any { it.message == message })
            assertNotEquals("QA $suffix", other.userProfile.first()?.name)
        }
        val reopenedA = StudyRepository(AppDatabase.getInstance(context, aUid).appDao())
        assertTrue(reopenedA.allSubjects.first().any { it.id == subjectId })
        assertTrue(reopenedA.allChatMessages.first().any { it.message == message })
    }
}
