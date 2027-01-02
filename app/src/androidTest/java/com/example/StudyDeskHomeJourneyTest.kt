package com.example

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ui.viewmodel.StudyViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class StudyDeskHomeJourneyTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    @Test fun redesignedDashboardRetainsNavigationAndThemeSwitcher() {
        lateinit var model: StudyViewModel
        app.activityRule.scenario.onActivity {
            model = it.activeDeviceStudyModelForTest()
            model.navigateTo("HOME")
        }
        app.onNodeWithText("Ready to learn?").assertIsDisplayed()
        app.onNodeWithTag("home_import_notes_cta").assertIsDisplayed().performClick()
        app.waitUntil(5_000) { model.currentScreen.value == "UPLOAD" }
        app.activityRule.scenario.onActivity { model.navigateTo("HOME") }
        val previousTheme = model.themeMode.value
        app.onNodeWithTag("theme_toggle_btn").performClick()
        app.waitUntil(5_000) { model.themeMode.value != previousTheme }
        app.onNodeWithTag("nav_open_drawer").performClick()
        app.onNodeWithTag("nav_drawer_home").assertDoesNotExist()
        app.onNodeWithTag("nav_drawer_search").assertDoesNotExist()
        app.onNodeWithTag("nav_drawer_profile").performScrollTo().performClick()
        app.waitUntil(5_000) { model.currentScreen.value == "PROFILE" }
        app.onNodeWithTag("go_settings_btn").performClick()
        app.waitUntil(5_000) { model.currentScreen.value == "SETTINGS" }
        app.activityRule.scenario.onActivity { model.navigateTo("HOME") }
        app.onNodeWithTag("nav_bottom_search").assertIsDisplayed().performClick()
        app.waitUntil(5_000) { model.currentScreen.value == "SEARCH" }
        app.activityRule.scenario.onActivity { model.navigateTo("HOME") }
        app.onNodeWithTag("nav_item_exam_mode").assertIsDisplayed().performClick()
        app.waitUntil(5_000) { model.currentScreen.value == "EXAM_MODE" }
    }

    @Test fun scrollDrawerSearchAndBackUseRealActivityRoutes() {
        lateinit var model: StudyViewModel
        app.activityRule.scenario.onActivity {
            model = it.activeDeviceStudyModelForTest()
            model.navigateTo("HOME")
        }
        app.onNodeWithTag("study_navigation_expanded").assertIsDisplayed()
        app.onNodeWithTag("home_title_expanded").assertIsDisplayed()
        app.onNodeWithTag("home_scroll_content").performTouchInput { swipeUp() }
        app.onNodeWithTag("study_navigation_compact").assertIsDisplayed()
        app.onNodeWithTag("home_title_compact").assertIsDisplayed()
        saveNavigationScreen("compact")
        app.onNodeWithTag("home_scroll_content").performTouchInput { swipeDown() }
        app.onNodeWithTag("study_navigation_expanded").assertIsDisplayed()

        app.onNodeWithTag("nav_open_drawer").performClick()
        app.onNodeWithTag("nav_drawer_revision").assertIsDisplayed()
        saveNavigationScreen("drawer")
        app.onNodeWithTag("nav_drawer_revision").performClick()
        app.waitUntil(5_000) { model.currentScreen.value == "REVISION" }
        pressBack()
        app.waitUntil(5_000) { model.currentScreen.value == "HOME" }

        app.onNodeWithTag("nav_item_question_bank").performClick()
        app.waitUntil(5_000) { model.currentScreen.value == "QUESTION_BANK" }
        app.onNodeWithTag("nav_bottom_search").performClick()
        app.waitUntil(5_000) { model.currentScreen.value == "SEARCH" }
        app.onNodeWithTag("global_search_input").assertIsDisplayed()
        saveNavigationScreen("search")
        app.onNodeWithTag("global_search_input").performTextInput("synthetic query")
        app.waitUntil(5_000) { model.searchQuery.value.contains("synthetic query") }
        // Settle the IME separately so a delayed back event cannot skip Library.
        closeSoftKeyboard()
        app.waitForIdle()
        pressBack()
        app.waitUntil(5_000) { model.currentScreen.value == "QUESTION_BANK" }
    }

    private fun saveNavigationScreen(name: String) {
        val frame = app.onRoot().captureToImage().asAndroidBitmap()
        app.activity.openFileOutput("studymate-nav-$name.png", android.content.Context.MODE_PRIVATE).use {
            check(frame.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
