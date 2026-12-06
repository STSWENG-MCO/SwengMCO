package com.enil.logez.core.domain.repository

import kotlinx.coroutines.flow.Flow

/** W5-01: where the user's chosen share-card background photo lives. One photo, for every workout. */
interface ShareBackgroundRepository {
    /** The photo's path relative to filesDir, or null when none is chosen. */
    val photoPath: Flow<String?>

    suspend fun setPhotoPath(relativePath: String?)
}
