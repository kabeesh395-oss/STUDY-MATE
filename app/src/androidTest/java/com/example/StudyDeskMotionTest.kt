package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ui.screens.StudyDeskArtwork
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class StudyDeskMotionTest {
    private var durationScale = 1f
    @get:Rule val compose = createComposeRule(
        effectContext = object : MotionDurationScale {
            override val scaleFactor: Float get() = durationScale
        }
    )

    @Test fun notebookMovesAndSettlesWithNormalMotion() {
        durationScale = 1f
        showArtwork()
        compose.mainClock.advanceTimeByFrame()
        val first = frame()
        compose.mainClock.advanceTimeBy(120)
        val middle = frame()
        compose.mainClock.advanceTimeBy(520)
        val settled = frame()
        compose.mainClock.advanceTimeBy(320)
        val still = frame()
        assertFalse("First and middle rendered frames should differ", first.sameAs(middle))
        assertFalse("Middle and completed rendered frames should differ", middle.sameAs(settled))
        assertTrue("One-shot motion must stop", settled.sameAs(still))
    }

    @Test fun zeroDurationScaleSettlesImmediately() {
        durationScale = 0f
        showArtwork()
        compose.mainClock.advanceTimeBy(64)
        val first = frame()
        compose.mainClock.advanceTimeBy(160)
        val middle = frame()
        compose.mainClock.advanceTimeBy(520)
        val settled = frame()
        assertTrue("Zero duration artwork must not move", first.sameAs(middle))
        assertTrue("Zero duration artwork stays settled", first.sameAs(settled))
    }

    private fun showArtwork() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Box(Modifier.size(180.dp, 154.dp).background(Color.White).testTag("artwork_frame")) {
                StudyDeskArtwork(Modifier.fillMaxSize())
            }
        }
    }

    private fun frame() =
        compose.onNodeWithTag("artwork_frame").captureToImage().asAndroidBitmap()
}
