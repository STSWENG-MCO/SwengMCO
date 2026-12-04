package com.enil.logez.feature.workout.finish.share

import android.graphics.Bitmap
import android.net.Uri
import com.enil.logez.core.data.media.ShareBackgroundStore
import com.enil.logez.core.domain.repository.ShareBackgroundRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * W5-01: choosing, replacing, removing and loading the share-card background photo. The path
 * lives in the repository (so the choice persists and is reapplied to every later summary), the
 * file in the store. A missing or unreadable file is simply "no photo", so the card falls back to
 * the template's normal background.
 */
@Singleton
class ShareBackgroundController
    @Inject
    constructor(
        private val repository: ShareBackgroundRepository,
        private val store: ShareBackgroundStore,
    ) {
        /** The photo, or null when none is chosen or its file is missing or unreadable. */
        @OptIn(ExperimentalCoroutinesApi::class)
        fun photo(): Flow<Bitmap?> = repository.photoPath.mapLatest { path -> path?.let { store.load(it) } }

        /**
         * Copies [uri] in and makes it the photo. True when it worked; on failure the previous photo
         * (if any) stays. Not cancellable, so leaving the screen mid-copy cannot strand a file.
         */
        suspend fun choose(uri: Uri): Boolean =
            withContext(NonCancellable) {
                val newPath = store.copyToAppStorage(uri) ?: return@withContext false
                repository.setPhotoPath(newPath)
                // After the path is saved, so a crash in between leaves a stray file, never a dangling path.
                store.prune(keep = newPath)
                true
            }

        suspend fun remove() {
            withContext(NonCancellable) {
                repository.setPhotoPath(null)
                store.prune(keep = null)
            }
        }
    }
