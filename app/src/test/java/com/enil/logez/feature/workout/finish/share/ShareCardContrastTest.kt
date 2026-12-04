package com.enil.logez.feature.workout.finish.share

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createComposeRule
import com.enil.logez.core.designsystem.LogEzTheme
import com.enil.logez.core.domain.model.ShareBackground
import com.enil.logez.core.domain.model.ShareTemplateRegistry
import com.enil.logez.core.domain.model.ShareTextTone
import com.enil.logez.core.domain.model.WorkoutKind
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * W4-02: every background and text-tone combination the controls can produce keeps readable text.
 * WCAG AA for normal text is a contrast ratio of 4.5. Clear has no fixed background (the card sits
 * on a photo), so there the check is that Light text is light and Dark text is dark.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ShareCardContrastTest {
    @get:Rule
    val compose = createComposeRule()

    private fun contrast(
        a: Color,
        b: Color,
    ): Float {
        val hi = maxOf(a.luminance(), b.luminance())
        val lo = minOf(a.luminance(), b.luminance())
        return (hi + 0.05f) / (lo + 0.05f)
    }

    @Test
    fun `solid backgrounds keep text at AA contrast for every tone`() {
        val failures = mutableListOf<String>()
        compose.setContent {
            LogEzTheme {
                val base = ShareTemplateRegistry.defaultChoice(WorkoutKind.STRENGTH).customization
                listOf(ShareBackground.DARK, ShareBackground.LIME, ShareBackground.LIGHT).forEach { background ->
                    ShareTextTone.entries.forEach { tone ->
                        val palette = sharePalette(base.copy(background = background, textTone = tone))
                        val ratio = contrast(palette.ink, palette.background)
                        if (ratio < 4.5f) failures += "$background/$tone ink contrast $ratio"
                    }
                }
            }
        }
        compose.waitForIdle()
        assertTrue("Unreadable combinations: $failures", failures.isEmpty())
    }

    @Test
    fun `clear background follows the chosen text tone`() {
        var lightInk = Color.Unspecified
        var darkInk = Color.Unspecified
        compose.setContent {
            LogEzTheme {
                val base = ShareTemplateRegistry.defaultChoice(WorkoutKind.STRENGTH).customization
                lightInk = sharePalette(base.copy(background = ShareBackground.CLEAR, textTone = ShareTextTone.LIGHT)).ink
                darkInk = sharePalette(base.copy(background = ShareBackground.CLEAR, textTone = ShareTextTone.DARK)).ink
            }
        }
        compose.waitForIdle()
        assertTrue("Light text should be light", lightInk.luminance() > 0.5f)
        assertTrue("Dark text should be dark", darkInk.luminance() < 0.2f)
    }
}
