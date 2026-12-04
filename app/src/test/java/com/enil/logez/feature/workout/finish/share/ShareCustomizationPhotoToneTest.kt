package com.enil.logez.feature.workout.finish.share

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.enil.logez.core.domain.model.ShareTemplateRegistry
import com.enil.logez.core.domain.model.ShareTextTone
import com.enil.logez.core.domain.model.WorkoutKind
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** W5-01: with a photo behind the card, the Light/Dark text choice shows whatever the ground is. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ShareCustomizationPhotoToneTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(hasPhoto: Boolean) {
        // The default ground is Dark, which has no text-tone choice of its own.
        val choice = ShareTemplateRegistry.defaultChoice(WorkoutKind.STRENGTH)
        compose.setContent {
            ShareCustomizationControls(
                kind = WorkoutKind.STRENGTH,
                choice = choice,
                onCustomize = {},
                onReset = {},
                hasPhoto = hasPhoto,
            )
        }
    }

    @Test
    fun `the text choice is hidden on a plain ground without a photo`() {
        show(hasPhoto = false)
        compose.onNodeWithTag(shareToneTag(ShareTextTone.LIGHT)).assertDoesNotExist()
    }

    @Test
    fun `the text choice shows when a photo is behind the card`() {
        show(hasPhoto = true)
        compose.onNodeWithTag(shareToneTag(ShareTextTone.LIGHT)).assertExists()
        compose.onNodeWithTag(shareToneTag(ShareTextTone.DARK)).assertExists()
    }
}
