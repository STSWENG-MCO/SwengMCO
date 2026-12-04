package com.enil.logez.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** In-memory stand-in: the file-backed DataStore fails on Windows after its first write. */
private class FakePreferencesDataStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())
    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        val updated = transform(state.value)
        state.value = updated
        return updated
    }
}

class ShareBackgroundRepositoryImplTest {
    private val dataStore = FakePreferencesDataStore()

    @Test
    fun `no photo is chosen by default`() =
        runBlocking {
            assertNull(ShareBackgroundRepositoryImpl(dataStore).photoPath.first())
        }

    @Test
    fun `the chosen path persists and is read back by a new instance`() =
        runBlocking {
            ShareBackgroundRepositoryImpl(dataStore).setPhotoPath("share_background/a.jpg")
            assertEquals("share_background/a.jpg", ShareBackgroundRepositoryImpl(dataStore).photoPath.first())
        }

    @Test
    fun `choosing another photo replaces the path`() =
        runBlocking {
            val repo = ShareBackgroundRepositoryImpl(dataStore)
            repo.setPhotoPath("share_background/a.jpg")
            repo.setPhotoPath("share_background/b.jpg")
            assertEquals("share_background/b.jpg", repo.photoPath.first())
        }

    @Test
    fun `removing clears the path`() =
        runBlocking {
            val repo = ShareBackgroundRepositoryImpl(dataStore)
            repo.setPhotoPath("share_background/a.jpg")
            repo.setPhotoPath(null)
            assertNull(repo.photoPath.first())
        }
}
