package com.example

import android.graphics.Bitmap
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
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
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudyMateLoginJourneyTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    @Test fun realLoginOptionsAndGuestJourneyWithBothThemeCaptures() {
        lateinit var model: StudyViewModel
        app.activityRule.scenario.onActivity {
            model = ViewModelProvider(it)[StudyViewModel::class.java]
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
        app.waitUntil(5_000) { model.currentScreen.value == "HOME" }
    }

    private fun capture(name: String) {
        app.waitForIdle()
        val ui = InstrumentationRegistry.getInstrumentation()
        ui.waitForIdleSync()
        val bitmap = requireNotNull(ui.uiAutomation.takeScreenshot())
        try {
            File(app.activity.filesDir, name).outputStream().use {
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            bitmap.recycle()
        }
    }
}
