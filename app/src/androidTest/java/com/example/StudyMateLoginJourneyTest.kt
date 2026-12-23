package com.example

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.ui.viewmodel.StudyViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.data.repository.FirebaseAuthRepository
import com.example.data.model.AuthUserModel
import kotlinx.coroutines.runBlocking
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudyMateLoginJourneyTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    @Test fun realLoginOptionsAndGuestJourneyWithBothThemeCaptures() {
        lateinit var model: StudyViewModel
        lateinit var auth: AuthViewModel
        app.activityRule.scenario.onActivity {
            model = ViewModelProvider(it)[StudyViewModel::class.java]
            auth = ViewModelProvider(it)[AuthViewModel::class.java]
        }
        // Do not race the initial splash transition with the first photographic capture.
        app.waitUntil(15_000) { model.currentScreen.value == "HOME" }
        app.activityRule.scenario.onActivity {
            model.setThemeMode("LIGHT")
            model.navigateTo("LOGIN")
        }
        app.onNodeWithText("StudyMate").assertIsDisplayed()
        app.onNodeWithTag("login_email_action").assertIsDisplayed()
        app.onNodeWithTag("google_sign_in_btn").assertIsDisplayed()
        app.onNodeWithTag("guest_sign_in_btn").assertIsDisplayed()
        app.onNodeWithTag("login_email_input").assertDoesNotExist()
        capture("studymate-login-light.png")

        app.activityRule.scenario.onActivity { model.setThemeMode("DARK") }
        app.onNodeWithTag("login_email_action").assertIsDisplayed()
        capture("studymate-login-dark.png")

        app.onNodeWithTag("login_email_action").performClick()
        app.onNodeWithTag("login_email_input").performScrollTo().assertIsDisplayed()
        app.onNodeWithTag("login_password_input").performScrollTo().assertIsDisplayed()
        app.onNodeWithContentDescription("Toggle password").performScrollTo().performClick()
        app.onNodeWithTag("sign_in_btn").performScrollTo().performClick()
        app.onNodeWithText("Please enter both email and password.").performScrollTo().assertIsDisplayed()
        app.onNodeWithTag("forgot_password_btn").performScrollTo().performClick()
        app.onNodeWithText("Reset Password").assertIsDisplayed()
        app.onNodeWithContentDescription("Close").performClick()
        app.onNodeWithTag("go_to_signup_btn").performScrollTo().performClick()
        app.waitUntil(5_000) { model.currentScreen.value == "SIGNUP" }
        app.activityRule.scenario.onActivity { model.navigateTo("LOGIN") }
        app.onNodeWithTag("guest_sign_in_btn").performScrollTo().performClick()
        app.waitUntil(5_000) { model.currentScreen.value == "HOME" && auth.isGuestSession.value }
        assertFalse("Guest is not a cloud authenticated account", auth.isAuthenticated.value)
        val guest = requireNotNull(auth.currentUser.value)
        assertTrue(guest.uid.startsWith("guest_"))
        // These guards fail locally before reaching Firestore; no account or remote data is used.
        val repository = FirebaseAuthRepository()
        assertNull(repository.currentUser)
        val checks = runBlocking {
            listOf(
                repository.saveUserToFirestore(AuthUserModel(uid = guest.uid)),
                repository.syncSubjectToFirestore("qa-subject", "Synthetic", "QA", "QA", 0),
                repository.deleteSubjectFromFirestore("qa-subject"),
                repository.syncUploadedFileToFirestore("qa-file", "synthetic.txt", "TXT", "1B", "", "qa-subject", "qa-unit", "Synthetic"),
                repository.syncSummaryToFirestore("qa-note", "Synthetic", "qa-subject", "qa-unit", "", "", ""),
                repository.syncFlashcardToFirestore("qa-card", "qa-subject", "qa-unit", "Q", "A", "new"),
                repository.syncQuizHistoryToFirestore("qa-quiz", "qa-subject", 0, 1),
                repository.syncChatMessageToFirestore("qa-chat", "User", "Synthetic"),
                repository.syncProgressToFirestore(0, 0, 0)
            )
        }
        assertTrue("All guest cloud mutations must report failure without a signed-in owner",
            checks.all { it.isFailure })
    }

    private fun capture(name: String) {
        val ui = InstrumentationRegistry.getInstrumentation()
        // Compose semantics can become available before the SurfaceFlinger buffer updates.
        // Force a real rendered frame, then reject the stale black splash by checking the green photo.
        repeat(4) {
            app.mainClock.advanceTimeBy(400)
            app.onNodeWithTag("login_brand").assertIsDisplayed().captureToImage()
            app.waitForIdle()
            ui.waitForIdleSync()
            val bitmap = requireNotNull(ui.uiAutomation.takeScreenshot())
            try {
                if (containsPhotographicBackdrop(bitmap)) {
                    File(app.activity.filesDir, name).outputStream().use {
                        assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                    }
                    return
                }
            } finally {
                bitmap.recycle()
            }
        }
        error("Login artwork was not yet visible in the actual emulator screenshot")
    }

    private fun containsPhotographicBackdrop(bitmap: Bitmap): Boolean {
        var evergreenSamples = 0
        for (x in 1..7) {
            for (y in 2..5) {
                val pixel = bitmap.getPixel(bitmap.width * x / 8, bitmap.height * y / 10)
                val g = Color.green(pixel)
                if (g > 20 && g > Color.red(pixel) + 3 && g > Color.blue(pixel) + 3) {
                    evergreenSamples++
                }
            }
        }
        return evergreenSamples >= 3
    }
}
