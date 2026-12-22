package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.ui.screens.QuickAccessTile
import com.example.ui.theme.StudyMateTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w320dp-h640dp")
class HomeQuickAccessTileTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun lightThemeTileIsVisibleAndClickable() = verifyTile("LIGHT")
    @Test fun darkThemeTileIsVisibleAndClickable() = verifyTile("DARK")

    private fun verifyTile(themeMode: String) {
        var clicks = 0
        composeRule.setContent {
            StudyMateTheme(themeMode) {
                Box(Modifier.width(120.dp)) {
                    QuickAccessTile(
                        label = "Flashcards",
                        icon = Icons.Default.AutoAwesome,
                        containerColor = MaterialTheme.colorScheme.primary,
                        onClick = { clicks++ }
                    )
                }
            }
        }
        composeRule.onNodeWithText("Flashcards").assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertEquals(1, clicks) }
    }
}
