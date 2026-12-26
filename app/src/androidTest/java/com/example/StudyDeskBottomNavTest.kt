package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ui.components.BottomNavBar
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudyDeskBottomNavTest {
    @get:Rule val compose = createComposeRule()

    @Test fun allSixCompactTabsRetainTouchTargetsAndSelectedSemantics() {
        val routes = listOf("HOME", "QUESTION_BANK", "AI_CHAT", "EXAM_MODE", "CAREER_HUB", "PROFILE")
        val route = mutableStateOf("HOME")
        compose.setContent {
            Box(Modifier.width(320.dp)) {
                BottomNavBar(currentScreen = route.value, onNavigate = { route.value = it })
            }
        }
        routes.forEach { selected ->
            val tab = compose.onNodeWithTag("nav_item_${selected.lowercase()}")
            tab.assertHasClickAction()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
                .performClick()
            tab.assertIsSelected()
            routes.filter { it != selected }.forEach { other ->
                compose.onNodeWithTag("nav_item_${other.lowercase()}").assertIsNotSelected()
            }
        }
    }

    @Test fun swipeAndContextualShortcutsNavigateWithoutLosingTabTargets() {
        val route = mutableStateOf("HOME")
        val compact = mutableStateOf(false)
        compose.setContent {
            Box(Modifier.width(320.dp)) {
                BottomNavBar(
                    currentScreen = route.value,
                    onNavigate = { route.value = it },
                    compact = compact.value
                )
            }
        }
        compose.onNodeWithTag("study_navigation_expanded").assertIsDisplayed()
        compose.onNodeWithTag("nav_dock_tabs").performTouchInput { swipeLeft() }
        compose.onNodeWithTag("nav_item_question_bank").assertIsSelected()

        compose.onNodeWithTag("nav_item_question_bank").performTouchInput { longClick() }
        compose.onNodeWithTag("nav_shortcut_search").assertIsDisplayed().performClick()
        compose.runOnIdle { org.junit.Assert.assertEquals("SEARCH", route.value) }

        compose.onNodeWithTag("nav_more_shortcuts").performClick()
        compose.onNodeWithTag("nav_more_flashcards").assertIsDisplayed().performClick()
        compose.runOnIdle { org.junit.Assert.assertEquals("FLASHCARDS", route.value) }

        compose.runOnIdle { compact.value = true }
        compose.onNodeWithTag("study_navigation_compact").assertIsDisplayed()
        compose.onNodeWithTag("nav_item_home").assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        compose.onNodeWithTag("nav_bottom_search").performClick()
        compose.runOnIdle { org.junit.Assert.assertEquals("SEARCH", route.value) }
    }
}
