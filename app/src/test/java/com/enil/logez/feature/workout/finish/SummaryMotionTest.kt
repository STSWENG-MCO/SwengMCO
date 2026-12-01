package com.enil.logez.feature.workout.finish

import android.app.Application
import android.provider.Settings
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.enil.logez.core.designsystem.Motion
import com.enil.logez.core.designsystem.pageTransitionAlpha
import com.enil.logez.core.designsystem.pageTransitionScale
import com.enil.logez.core.designsystem.rememberReducedMotion
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** W4-02: the summary's transitions and reveals, reduced-motion behaviour, and rapid swiping. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class SummaryMotionTest {
    @get:Rule
    val compose = createComposeRule()

    private val threeSlides = listOf(SummarySlide.OVERVIEW, SummarySlide.MUSCLES, SummarySlide.RECORDS)

    @After
    fun restoreAnimations() = setAnimatorScale(1f)

    /** What "Remove animations" in the system accessibility settings does: the scale goes to 0. */
    private fun setAnimatorScale(scale: Float) {
        Settings.Global.putFloat(RuntimeEnvironment.getApplication().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
    }

    private fun setPager(slides: List<SummarySlide> = threeSlides) {
        compose.setContent {
            SummaryPager(slides = slides, modifier = Modifier.fillMaxSize()) { slide -> Text("slide:${slide.name}") }
        }
    }

    private fun assertOnSlide(number: Int) {
        compose.onNodeWithTag(SUMMARY_PAGE_INDICATOR_TAG).assert(hasContentDescription("Slide $number of 3"))
    }

    // ---- the setting ----

    @Test
    fun `reduced motion follows the remove-animations setting`() {
        setAnimatorScale(0f)
        compose.setContent { Text(if (rememberReducedMotion()) "reduced" else "full") }
        compose.onNodeWithText("reduced").assertIsDisplayed()
    }

    @Test
    fun `normal animation scale is not reduced motion`() {
        setAnimatorScale(1f)
        compose.setContent { Text(if (rememberReducedMotion()) "reduced" else "full") }
        compose.onNodeWithText("full").assertIsDisplayed()
    }

    // ---- content stays usable ----

    @Test
    fun `slide content is there and displayed straight away with animations on`() {
        compose.mainClock.autoAdvance = false
        setPager()
        // Mid-reveal the text is already laid out and in the semantics tree.
        compose.onNodeWithText("slide:OVERVIEW").assertIsDisplayed()
    }

    @Test
    fun `with animations removed swiping and the buttons still work`() {
        setAnimatorScale(0f)
        setPager()

        compose.onNodeWithTag(SUMMARY_PAGER_TAG).performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNodeWithText("slide:MUSCLES").assertIsDisplayed()
        assertOnSlide(2)

        compose.onNodeWithContentDescription("Next slide").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("slide:RECORDS").assertIsDisplayed()
        assertOnSlide(3)

        compose.onNodeWithContentDescription("Previous slide").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("slide:MUSCLES").assertIsDisplayed()
    }

    @Test
    fun `with animations removed next jumps to the slide without animating`() {
        setAnimatorScale(0f)
        compose.mainClock.autoAdvance = false
        setPager()
        compose.onNodeWithContentDescription("Next slide").performClick()
        // A few frames, nowhere near a page-scroll animation's length.
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("slide:MUSCLES").assertIsDisplayed()
        assertOnSlide(2)
    }

    // ---- rapid input ----

    @Test
    fun `rapid taps on next each advance one slide and land on the last`() {
        compose.mainClock.autoAdvance = false
        setPager()
        compose.onNodeWithContentDescription("Next slide").performClick()
        compose.onNodeWithContentDescription("Next slide").performClick()
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("slide:RECORDS").assertIsDisplayed()
        assertOnSlide(3)
    }

    @Test
    fun `rapid swipes leave the page and the indicator in agreement`() {
        setPager()
        val pager = compose.onNodeWithTag(SUMMARY_PAGER_TAG)
        pager.performTouchInput { swipeLeft() }
        pager.performTouchInput { swipeRight() }
        pager.performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNodeWithText("slide:MUSCLES").assertIsDisplayed()
        assertOnSlide(2)
    }

    // ---- the transition's own maths ----

    @Test
    fun `a settled page is drawn at full opacity and size`() {
        assertEquals(1f, pageTransitionAlpha(0f), 0f)
        assertEquals(1f, pageTransitionScale(0f), 0f)
    }

    @Test
    fun `the transition only fades and shrinks as a page moves away, never past its floor`() {
        assertTrue(pageTransitionAlpha(0.5f) < pageTransitionAlpha(0.2f))
        assertTrue(pageTransitionScale(0.5f) < pageTransitionScale(0.2f))
        assertEquals(Motion.PAGE_MIN_ALPHA, pageTransitionAlpha(1f), 0f)
        assertEquals(Motion.PAGE_MIN_ALPHA, pageTransitionAlpha(5f), 0f)
        assertEquals(Motion.PAGE_MIN_SCALE, pageTransitionScale(5f), 0f)
        assertEquals(1f, pageTransitionAlpha(-1f).coerceAtMost(1f), 1f)
    }
}
