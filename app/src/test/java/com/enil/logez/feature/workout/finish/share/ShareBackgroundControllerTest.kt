package com.enil.logez.feature.workout.finish.share

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import com.enil.logez.core.data.media.ShareBackgroundStore
import com.enil.logez.core.domain.repository.ShareBackgroundRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeBackgroundRepository : ShareBackgroundRepository {
    val path = MutableStateFlow<String?>(null)
    override val photoPath: Flow<String?> = path

    override suspend fun setPhotoPath(relativePath: String?) {
        path.value = relativePath
    }
}

private class FakeBackgroundStore : ShareBackgroundStore {
    val files = mutableMapOf<String, Bitmap>()

    /** What the next copy returns; null makes it fail. */
    var nextCopy: String? = null

    override suspend fun copyToAppStorage(uri: Uri): String? = nextCopy?.also { files[it] = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888) }

    override suspend fun load(relativePath: String): Bitmap? = files[relativePath]

    override suspend fun prune(keep: String?) {
        files.keys.retainAll { it == keep }
    }
}

/** W5-01: persistence, replace, remove and fallback of the background photo. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ShareBackgroundControllerTest {
    private val repo = FakeBackgroundRepository()
    private val store = FakeBackgroundStore()
    private val controller = ShareBackgroundController(repo, store)
    private val uri: Uri = Uri.parse("content://picker/1")

    @Test
    fun `there is no photo until one is chosen`() =
        runBlocking {
            assertNull(controller.photo().first())
        }

    @Test
    fun `a chosen photo is saved and loaded`() =
        runBlocking {
            store.nextCopy = "share_background/a.jpg"
            assertTrue(controller.choose(uri))
            assertEquals("share_background/a.jpg", repo.path.value)
            assertNotNull(controller.photo().first())
        }

    @Test
    fun `the choice is reapplied by a later session`() =
        runBlocking {
            store.nextCopy = "share_background/a.jpg"
            controller.choose(uri)
            // A new controller over the same saved path and files, like the next app launch.
            assertNotNull(ShareBackgroundController(repo, store).photo().first())
        }

    @Test
    fun `replacing the photo keeps only the new file`() =
        runBlocking {
            store.nextCopy = "share_background/a.jpg"
            controller.choose(uri)
            store.nextCopy = "share_background/b.jpg"
            assertTrue(controller.choose(uri))
            assertEquals("share_background/b.jpg", repo.path.value)
            assertEquals(setOf("share_background/b.jpg"), store.files.keys)
        }

    @Test
    fun `a photo that cannot be read leaves the previous one in place`() =
        runBlocking {
            store.nextCopy = "share_background/a.jpg"
            controller.choose(uri)
            store.nextCopy = null
            assertFalse(controller.choose(uri))
            assertEquals("share_background/a.jpg", repo.path.value)
            assertNotNull(controller.photo().first())
        }

    @Test
    fun `removing clears the choice and the file`() =
        runBlocking {
            store.nextCopy = "share_background/a.jpg"
            controller.choose(uri)
            controller.remove()
            assertNull(repo.path.value)
            assertTrue(store.files.isEmpty())
            assertNull(controller.photo().first())
        }

    @Test
    fun `a missing file falls back to no photo`() =
        runBlocking {
            repo.setPhotoPath("share_background/gone.jpg")
            assertNull(controller.photo().first())
        }
}
