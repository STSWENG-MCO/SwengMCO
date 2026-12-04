package com.enil.logez.core.data.media

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * W5-01: the real file handling. Native graphics mode so the JPEGs are real and decode for real.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareBackgroundStoreImplTest {
    @get:Rule val temp = TemporaryFolder()

    private val context get() = RuntimeEnvironment.getApplication()
    private val store by lazy { ShareBackgroundStoreImpl(context) }

    private fun photo(
        width: Int,
        height: Int,
        orientation: Int? = null,
    ): Uri {
        val file = temp.newFile("source-${System.nanoTime()}.jpg")
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        if (orientation != null) {
            ExifInterface(file).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
                saveAttributes()
            }
        }
        return Uri.fromFile(file)
    }

    @Test
    fun `a picked photo is copied into the share_background folder in filesDir`() =
        runBlocking {
            val path = store.copyToAppStorage(photo(800, 600))!!
            assertTrue(path.startsWith("share_background/") && path.endsWith(".jpg"))
            assertTrue(File(context.filesDir, path).isFile)
        }

    @Test
    fun `a large photo is downsampled`() =
        runBlocking {
            val path = store.copyToAppStorage(photo(4096, 2304))!!
            val loaded = store.load(path)!!
            assertTrue("long edge was ${maxOf(loaded.width, loaded.height)}", maxOf(loaded.width, loaded.height) <= 2048)
        }

    @Test
    fun `a small photo keeps its size`() =
        runBlocking {
            val loaded = store.load(store.copyToAppStorage(photo(800, 600))!!)!!
            assertEquals(800, loaded.width)
            assertEquals(600, loaded.height)
        }

    @Test
    fun `exif orientation is baked into the stored pixels`() =
        runBlocking {
            // A 600x400 photo tagged "rotate 90" is a 400x600 portrait once upright.
            val loaded = store.load(store.copyToAppStorage(photo(600, 400, ExifInterface.ORIENTATION_ROTATE_90))!!)!!
            assertEquals(400, loaded.width)
            assertEquals(600, loaded.height)
        }

    @Test
    fun `an unreadable source returns null and leaves no file behind`() =
        runBlocking {
            assertNull(store.copyToAppStorage(Uri.fromFile(File(temp.root, "does-not-exist.jpg"))))
            val notAnImage = temp.newFile("notes.txt").apply { writeText("not an image") }
            assertNull(store.copyToAppStorage(Uri.fromFile(notAnImage)))
            assertTrue(File(context.filesDir, "share_background").listFiles().orEmpty().isEmpty())
        }

    @Test
    fun `a missing, corrupt or out-of-folder path loads as null`() =
        runBlocking {
            assertNull(store.load("share_background/gone.jpg"))
            File(context.filesDir, "share_background").mkdirs()
            File(context.filesDir, "share_background/bad.jpg").writeText("garbage")
            assertNull(store.load("share_background/bad.jpg"))
            assertNull(store.load("../bad.jpg"))
            assertNull(store.load("exercise_media/a.jpg"))
        }

    @Test
    fun `prune keeps only the named file`() =
        runBlocking {
            val first = store.copyToAppStorage(photo(100, 100))!!
            val second = store.copyToAppStorage(photo(100, 100))!!
            store.prune(keep = second)
            assertNull(store.load(first))
            assertNotNull(store.load(second))
            store.prune(keep = null)
            assertNull(store.load(second))
        }
}
