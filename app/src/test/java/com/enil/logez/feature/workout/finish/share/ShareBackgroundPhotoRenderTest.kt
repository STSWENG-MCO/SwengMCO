package com.enil.logez.feature.workout.finish.share

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.enil.logez.core.domain.model.ShareTemplate
import com.enil.logez.core.domain.model.ShareTemplateChoice
import com.enil.logez.core.domain.model.ShareTemplateRegistry
import com.enil.logez.core.domain.model.WorkoutKind
import com.enil.logez.core.domain.model.WorkoutStructure
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** W5-01: the card draws with a photo behind it, and a missing photo is just the normal background. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ShareBackgroundPhotoRenderTest {
    @get:Rule
    val compose = createComposeRule()

    private val photo = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).asImageBitmap()

    private fun card(
        template: ShareTemplate,
        image: ImageBitmap?,
    ) = ShareCardData(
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
        choice = ShareTemplateChoice(template, ShareTemplateRegistry.defaultChoice(WorkoutKind.STRENGTH).customization),
        exercises = listOf(ShareExercise("Bench Press (Barbell)", "72.5 × 8", null, emptyList(), false)),
        backgroundImage = image,
    )

    @Test
    fun `a template that supports photos uses the photo`() {
        assertNotNull(card(ShareTemplate.STACK, photo).backgroundPhoto())
    }

    @Test
    fun `a template that does not support photos ignores it`() {
        assertNull(card(ShareTemplate.SUMMARY, photo).backgroundPhoto())
    }

    @Test
    fun `no photo means no photo`() {
        assertNull(card(ShareTemplate.STACK, null).backgroundPhoto())
    }

    @Test
    fun `the card still draws its content over a photo`() {
        compose.setContent { ShareCard(card(ShareTemplate.STACK, photo), ShareCardFormat.STORY) }
        assertTrue(compose.onAllNodesWithText("Push Day").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `an unsupported template still draws normally when a photo is set`() {
        compose.setContent { ShareCard(card(ShareTemplate.SUMMARY, photo), ShareCardFormat.STORY) }
        assertTrue(compose.onAllNodesWithText("Push Day").fetchSemanticsNodes().isNotEmpty())
    }
}
