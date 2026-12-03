package com.enil.logez.feature.workout.finish.share

import org.junit.Assert.assertEquals
import org.junit.Test

/** W5-02: export stays on the 1080×1920 story format; the square variant stays retired. */
class ShareCardFormatTest {
    @Test
    fun `story is the only export format`() {
        assertEquals(listOf(ShareCardFormat.STORY), ShareCardFormat.entries)
    }

    @Test
    fun `story exports at exactly 1080 by 1920 pixels on any device`() {
        val format = ShareCardFormat.STORY
        with(ShareCardExportDensity) {
            assertEquals(1080, format.width.roundToPx())
            assertEquals(1920, format.height.roundToPx())
        }
    }
}
