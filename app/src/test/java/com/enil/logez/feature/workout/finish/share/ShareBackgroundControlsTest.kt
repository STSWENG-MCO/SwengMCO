package com.enil.logez.feature.workout.finish.share

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** W5-01: the choose / replace / remove selection flow (the system picker itself is launched by the dialog). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ShareBackgroundControlsTest {
    @get:Rule
    val compose = createComposeRule()

    private val coversHint = "Your photo covers the background colour."
    private val plainHint = "This layout keeps a plain background. Pick another layout to use your photo."

    private fun show(
        hasPhoto: Boolean,
        applies: Boolean = true,
        failed: Boolean = false,
        onChoose: () -> Unit = {},
        onRemove: () -> Unit = {},
    ) {
        compose.setContent { ShareBackgroundControls(hasPhoto, applies, failed, onChoose, onRemove) }
    }

    @Test
    fun `with no photo it offers to choose one and nothing to remove`() {
        show(hasPhoto = false)
        compose.onNodeWithText("Choose photo").assertIsDisplayed()
        compose.onNodeWithTag(SHARE_BACKGROUND_REMOVE_TAG).assertDoesNotExist()
    }

    @Test
    fun `with a photo it offers to replace or remove it`() {
        show(hasPhoto = true)
        compose.onNodeWithText("Replace photo").assertIsDisplayed()
        compose.onNodeWithText("Remove photo").assertIsDisplayed()
    }

    @Test
    fun `tapping choose and remove call back`() {
        var chose = 0
        var removed = 0
        show(hasPhoto = true, onChoose = { chose++ }, onRemove = { removed++ })
        compose.onNodeWithTag(SHARE_BACKGROUND_CHOOSE_TAG).performClick()
        compose.onNodeWithTag(SHARE_BACKGROUND_REMOVE_TAG).performClick()
        assertEquals(1, chose)
        assertEquals(1, removed)
    }

    @Test
    fun `a failed pick says so`() {
        show(hasPhoto = false, failed = true)
        compose.onNodeWithText("Couldn't use that photo. Try another one.").assertIsDisplayed()
    }

    @Test
    fun `a photo on a layout that can show it says it covers the colour`() {
        show(hasPhoto = true, applies = true)
        compose.onNodeWithText(coversHint).assertIsDisplayed()
        compose.onNodeWithText(plainHint).assertDoesNotExist()
    }

    @Test
    fun `a layout that cannot show the photo says so`() {
        show(hasPhoto = true, applies = false)
        compose.onNodeWithText(plainHint).assertIsDisplayed()
        compose.onNodeWithText(coversHint).assertDoesNotExist()
    }

    @Test
    fun `no hint without a photo`() {
        show(hasPhoto = false, applies = false)
        compose.onNodeWithText(plainHint).assertDoesNotExist()
        compose.onNodeWithText(coversHint).assertDoesNotExist()
    }
}
