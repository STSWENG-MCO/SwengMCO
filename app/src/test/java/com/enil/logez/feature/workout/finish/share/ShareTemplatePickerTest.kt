package com.enil.logez.feature.workout.finish.share

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.enil.logez.core.designsystem.LogEzTheme
import com.enil.logez.core.domain.model.ShareTemplate
import com.enil.logez.core.domain.model.WorkoutKind
import com.enil.logez.core.domain.model.WorkoutStructure
import com.enil.logez.fakes.FakeShareTemplateRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * W4-01: picking a template in the picker changes the card the preview draws, saves the choice,
 * and the choice is still applied when the editor is closed and reopened. Wired the way
 * ShareSummaryDialog wires it: the saved choice flows into the card and the picker.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ShareTemplatePickerTest {
    @get:Rule
    val compose = createComposeRule()

    private val repository = FakeShareTemplateRepository()

    private val workout =
        ShareCardData(
            title = "Push Day",
            dateLine = "Fri 9 Oct 2026",
            durationText = "52m",
            volumeText = "4,382 kg",
            setsText = "13",
            repsText = "117",
            muscleIntensity = emptyMap(),
            muscleBalance = emptyList(),
            prs = emptyList(),
            exerciseLines = emptyList(),
            structure = WorkoutStructure.REGULAR,
            rounds = 0,
            records = listOf(ShareRecord("Bench Press (Barbell)", "Heaviest weight", "72.5 kg")),
        )

    @Composable
    private fun PickerAndCard() {
        LogEzTheme {
            val state = rememberShareTemplateState(WorkoutKind.STRENGTH, repository)
            val shown = workout.copy(choice = state.choice)
            Column {
                ShareTemplatePicker(shown.selectableTemplates(), shown.resolvedChoice().template, state.select)
                ShareCard(shown, ShareCardFormat.STORY, Modifier.testTag(SHARE_CARD_TAG))
            }
        }
    }

    private fun label(template: ShareTemplate): String = RuntimeEnvironment.getApplication().getString(template.labelRes())

    private fun pick(template: ShareTemplate) {
        compose.onNodeWithTag(SHARE_TEMPLATE_PICKER_TAG).performScrollToNode(hasText(label(template)))
        compose.onNodeWithText(label(template)).performClick()
        compose.waitForIdle()
    }

    private fun cardShows(text: String): Boolean = compose.onAllNodesWithText(text, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `the card starts on the default template`() {
        compose.setContent { PickerAndCard() }

        assertTrue(cardShows("WORKOUT COMPLETE"))
        assertFalse(cardShows("NEW PERSONAL RECORD"))
        compose.onNodeWithText(label(ShareTemplate.STACK)).assertIsSelected()
    }

    @Test
    fun `picking a template changes the card and saves the choice`() {
        compose.setContent { PickerAndCard() }

        pick(ShareTemplate.RECORDS)

        assertTrue(cardShows("NEW PERSONAL RECORD"))
        compose.onNodeWithText(label(ShareTemplate.RECORDS)).assertIsSelected()
        assertEquals(ShareTemplate.RECORDS, repository.current(WorkoutKind.STRENGTH).template)
    }

    @Test
    fun `the picked template is still applied after the editor is closed and reopened`() {
        val visible = mutableStateOf(true)
        compose.setContent { if (visible.value) PickerAndCard() }

        pick(ShareTemplate.RECORDS)
        visible.value = false
        compose.waitForIdle()
        visible.value = true
        compose.waitForIdle()

        assertTrue(cardShows("NEW PERSONAL RECORD"))
        compose.onNodeWithText(label(ShareTemplate.RECORDS)).assertIsSelected()
    }
}
