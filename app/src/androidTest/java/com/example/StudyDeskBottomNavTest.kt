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
}
