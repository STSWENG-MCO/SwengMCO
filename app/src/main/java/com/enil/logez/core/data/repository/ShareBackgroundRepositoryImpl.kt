package com.enil.logez.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.enil.logez.core.domain.repository.ShareBackgroundRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Same DataStore file as the other settings, its own key. */
class ShareBackgroundRepositoryImpl
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : ShareBackgroundRepository {
        private val key = stringPreferencesKey("share.backgroundPhotoPath")

        override val photoPath: Flow<String?> = dataStore.data.map { it[key] }.distinctUntilChanged()

        override suspend fun setPhotoPath(relativePath: String?) {
            dataStore.edit { prefs ->
                if (relativePath == null) prefs.remove(key) else prefs[key] = relativePath
            }
        }
    }
