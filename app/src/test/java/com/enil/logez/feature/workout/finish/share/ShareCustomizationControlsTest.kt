package com.enil.logez.feature.workout.finish.share

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.enil.logez.core.designsystem.LogEzTheme
import com.enil.logez.core.domain.model.ShareBackground
import com.enil.logez.core.domain.model.ShareDetail
import com.enil.logez.core.domain.model.ShareMetric
import com.enil.logez.core.domain.model.ShareTemplate
import com.enil.logez.core.domain.model.ShareTemplateChoice
import com.enil.logez.core.domain.model.ShareTemplateRegistry
import com.enil.logez.core.domain.model.ShareTextTone
import com.enil.logez.core.domain.model.WorkoutKind
import com.enil.logez.fakes.FakeShareTemplateRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * W4-02: the Share editor's customization controls, driven the way the dialog drives them (the
 * saved choice flows back into the controls). Covers changing options, persistence and reset.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ShareCustomizationControlsTest {
    @get:Rule
    val compose = createComposeRule()

    private val repository = FakeShareTemplateRepository()
    private val strength = WorkoutKind.STRENGTH

    @Composable
    private fun Editor(kind: WorkoutKind) {
        LogEzTheme {
            val state = rememberShareTemplateState(kind, repository)
            ShareCustomizationControls(kind, state.choice, state.customize, state.resetCustomization)
        }
    }

    private fun tap(tag: String) {
        compose.onNodeWithTag(tag).performClick()
        compose.waitForIdle()
    }

    @Test
    fun `starts on the defaults and reset is disabled`() {
        compose.setContent { Editor(strength) }

        compose.onNodeWithTag(shareBackgroundTag(ShareBackground.DARK)).assertIsSelected()
        compose.onNodeWithTag(shareBackgroundTag(ShareBackground.LIME)).assertIsNotSelected()
        compose.onNodeWithTag(shareMetricTag(ShareMetric.VOLUME)).assertIsSelected()
        compose.onNodeWithTag(shareDetailTag(ShareDetail.START_TIME)).assertIsNotSelected()
        compose.onNodeWithTag(SHARE_CUSTOMIZATION_RESET_TAG).assertIsNotEnabled()
    }

    @Test
    fun `picking a background updates the selection and saves it`() {
        compose.setContent { Editor(strength) }

        tap(shareBackgroundTag(ShareBackground.LIME))

        compose.onNodeWithTag(shareBackgroundTag(ShareBackground.LIME)).assertIsSelected()
        compose.onNodeWithTag(shareBackgroundTag(ShareBackground.DARK)).assertIsNotSelected()
        assertEquals(ShareBackground.LIME, repository.current(strength).customization.background)
    }

    @Test
    fun `text tone is offered only on the clear background`() {
        compose.setContent { Editor(strength) }

        compose.onNodeWithTag(shareToneTag(ShareTextTone.DARK)).assertDoesNotExist()
        tap(shareBackgroundTag(ShareBackground.LIGHT))
        compose.onNodeWithTag(shareToneTag(ShareTextTone.DARK)).assertDoesNotExist()

        tap(shareBackgroundTag(ShareBackground.CLEAR))
        compose.onNodeWithTag(shareToneTag(ShareTextTone.LIGHT)).assertIsSelected()
        tap(shareToneTag(ShareTextTone.DARK))
        compose.onNodeWithTag(shareToneTag(ShareTextTone.DARK)).assertIsSelected()
        assertEquals(ShareTextTone.DARK, repository.current(strength).customization.textTone)
    }

    @Test
    fun `metric and detail chips toggle on and off`() {
        compose.setContent { Editor(strength) }

        tap(shareMetricTag(ShareMetric.SETS))
        compose.onNodeWithTag(shareMetricTag(ShareMetric.SETS)).assertIsNotSelected()
        assertFalse(ShareMetric.SETS in repository.current(strength).customization.metrics)

        tap(shareDetailTag(ShareDetail.START_TIME))
        compose.onNodeWithTag(shareDetailTag(ShareDetail.START_TIME)).assertIsSelected()
        assertTrue(ShareDetail.START_TIME in repository.current(strength).customization.details)
    }

    @Test
    fun `a walk or run is offered its own metrics, not strength ones`() {
        compose.setContent { Editor(WorkoutKind.GPS_TRACKED) }

        compose.onNodeWithTag(shareMetricTag(ShareMetric.DISTANCE)).assertIsSelected()
        compose.onNodeWithTag(shareMetricTag(ShareMetric.VOLUME)).assertDoesNotExist()
    }

    @Test
    fun `the big number choice appears only for the Number template`() {
        compose.setContent { Editor(strength) }
        compose.onNodeWithTag(shareNumberTag(ShareMetric.VOLUME)).assertDoesNotExist()
    }

    @Test
    fun `the Number template can pick which metric is the big number`() {
        runBlocking {
            repository.save(strength, repository.current(strength).copy(template = ShareTemplate.NUMBER))
        }
        compose.setContent { Editor(strength) }

        compose.onNodeWithTag(shareNumberTag(ShareMetric.VOLUME)).assertIsSelected()
        tap(shareNumberTag(ShareMetric.REPS))
        compose.onNodeWithTag(shareNumberTag(ShareMetric.REPS)).assertIsSelected()
        assertEquals(ShareMetric.REPS, repository.current(strength).customization.numberMetric)
    }

    @Test
    fun `customization is still there after the editor is closed and reopened`() {
        val visible = mutableStateOf(true)
        compose.setContent { if (visible.value) Editor(strength) }

        tap(shareBackgroundTag(ShareBackground.LIME))
        tap(shareMetricTag(ShareMetric.REPS))

        visible.value = false
        compose.waitForIdle()
        visible.value = true
        compose.waitForIdle()

        compose.onNodeWithTag(shareBackgroundTag(ShareBackground.LIME)).assertIsSelected()
        compose.onNodeWithTag(shareMetricTag(ShareMetric.REPS)).assertIsNotSelected()
    }

    @Test
    fun `reset restores the defaults and keeps the chosen template`() {
        runBlocking {
            repository.save(strength, repository.current(strength).copy(template = ShareTemplate.GLASS))
        }
        compose.setContent { Editor(strength) }

        tap(shareBackgroundTag(ShareBackground.CLEAR))
        tap(shareToneTag(ShareTextTone.DARK))
        tap(shareMetricTag(ShareMetric.SETS))
        tap(shareDetailTag(ShareDetail.START_TIME))
        compose.onNodeWithTag(SHARE_CUSTOMIZATION_RESET_TAG).assertIsEnabled()

        tap(SHARE_CUSTOMIZATION_RESET_TAG)

        val defaults = ShareTemplateRegistry.defaultChoice(strength).customization
        assertEquals(ShareTemplateChoice(ShareTemplate.GLASS, defaults), repository.current(strength))
        compose.onNodeWithTag(shareBackgroundTag(ShareBackground.DARK)).assertIsSelected()
        compose.onNodeWithTag(shareMetricTag(ShareMetric.SETS)).assertIsSelected()
        compose.onNodeWithTag(SHARE_CUSTOMIZATION_RESET_TAG).assertIsNotEnabled()
    }

    @Test
    fun `a reset survives closing and reopening the editor`() {
        val visible = mutableStateOf(true)
        compose.setContent { if (visible.value) Editor(strength) }

        tap(shareBackgroundTag(ShareBackground.LIME))
        tap(SHARE_CUSTOMIZATION_RESET_TAG)
        visible.value = false
        compose.waitForIdle()
        visible.value = true
        compose.waitForIdle()

        compose.onNodeWithTag(shareBackgroundTag(ShareBackground.DARK)).assertIsSelected()
    }
}
