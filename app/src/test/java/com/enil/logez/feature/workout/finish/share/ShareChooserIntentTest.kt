package com.enil.logez.feature.workout.finish.share

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * W5-02: intent dispatch for sharing. The image goes out through the generic Android chooser
 * (ACTION_SEND wrapped in ACTION_CHOOSER), so Instagram, Facebook and any other installed app that
 * accepts a PNG appear in it. No app is targeted directly and no Instagram story intent is used
 * (ADR-0002).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShareChooserIntentTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val controller = WorkoutShareController(context)
    private val uri: Uri = Uri.parse("content://com.enil.logez.fileprovider/shared_images/logez_workout_story_1.png")

    private fun launchAndCapture(): Intent {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        controller.launchShareChooser(activity, uri)
        return shadowOf(activity).nextStartedActivity
    }

    @Test
    fun `share opens the system chooser around a png ACTION_SEND`() {
        val chooser = launchAndCapture()

        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        @Suppress("DEPRECATION")
        val send = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull(send)
        assertEquals(Intent.ACTION_SEND, send!!.action)
        assertEquals("image/png", send.type)
    }

    @Test
    fun `the exported image is attached and readable by the app the user picks`() {
        val chooser = launchAndCapture()

        @Suppress("DEPRECATION")
        val send = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!

        @Suppress("DEPRECATION")
        assertEquals(uri, send.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        assertEquals(uri, send.clipData!!.getItemAt(0).uri)
        assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        // The chooser itself also carries the grant, so the picked target can read the file.
        assertEquals(uri, chooser.clipData!!.getItemAt(0).uri)
        assertTrue(chooser.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    }

    @Test
    fun `no app is targeted directly and no Instagram story intent is used`() {
        val chooser = launchAndCapture()

        @Suppress("DEPRECATION")
        val send = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!

        assertNull("the chooser must let the user pick the app", send.`package`)
        assertNull(send.component)
        assertNotEquals("com.instagram.share.ADD_TO_STORY", send.action)
    }
}
