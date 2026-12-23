package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ui.viewmodel.StudyViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudyDeskHomeJourneyTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    @Test fun redesignedDashboardRetainsNavigationAndThemeSwitcher() {
        lateinit var model: StudyViewModel
        app.activityRule.scenario.onActivity {
            model = ViewModelProvider(it)[StudyViewModel::class.java]
            model.navigateTo("HOME")
        }
        app.onNodeWithText("Ready to learn?").assertIsDisplayed()
        app.onNodeWithTag("home_import_notes_cta").assertIsDisplayed().performClick()
        app.waitUntil(5_000) { model.currentScreen.value == "UPLOAD" }
        app.activityRule.scenario.onActivity { model.navigateTo("HOME") }
        val previousTheme = model.themeMode.value
        app.onNodeWithTag("theme_toggle_btn").assertIsDisplayed().performClick()
        app.waitUntil(5_000) { model.themeMode.value != previousTheme }
        app.onNodeWithTag("home_search_btn").assertIsDisplayed().performClick()
        app.waitUntil(5_000) { model.currentScreen.value == "SEARCH" }
        app.activityRule.scenario.onActivity { model.navigateTo("HOME") }
        app.onNodeWithTag("nav_item_exam_mode").assertIsDisplayed().performClick()
        app.waitUntil(5_000) { model.currentScreen.value == "EXAM_MODE" }
    }
}
