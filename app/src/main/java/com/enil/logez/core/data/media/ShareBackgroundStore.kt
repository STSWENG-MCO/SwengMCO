package com.enil.logez.core.data.media

import android.graphics.Bitmap
import android.net.Uri

/**
 * W5-01: the share-card background photo, kept in app-private storage (`filesDir/share_background/`,
 * not the cache, so it survives cache cleanup) and never uploaded. An interface so tests can use a
 * fake instead of a real Context.
 */
interface ShareBackgroundStore {
    /**
     * Copies the picked image into app-private storage, downsampled and upright; returns the path
     * relative to filesDir, or null when the image could not be read.
     */
    suspend fun copyToAppStorage(uri: Uri): String?

    /** The stored photo, or null when the file is missing or unreadable. */
    suspend fun load(relativePath: String): Bitmap?

    /** Deletes every stored photo except [keep] (all of them when null). */
    suspend fun prune(keep: String?)

    companion object {
        const val DIR = "share_background"
    }
}
