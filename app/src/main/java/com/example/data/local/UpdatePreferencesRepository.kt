package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.updatePrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mi_hiit_update_preferences"
)

data class UpdatePreferences(
    val snoozeUntilEpochMs: Long = 0L,
    val ignoredVersionTag: String? = null
)

class UpdatePreferencesRepository(private val context: Context) {

    private object Keys {
        val SNOOZE_UNTIL_MS = longPreferencesKey("snooze_until_epoch_ms")
        val IGNORED_VERSION_TAG = stringPreferencesKey("ignored_version_tag")
    }

    val preferencesFlow: Flow<UpdatePreferences> = context.updatePrefsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UpdatePreferences(
                snoozeUntilEpochMs = prefs[Keys.SNOOZE_UNTIL_MS] ?: 0L,
                ignoredVersionTag = prefs[Keys.IGNORED_VERSION_TAG]?.takeIf { it.isNotBlank() }
            )
        }

    suspend fun setSnoozeUntil(epochMs: Long) {
        context.updatePrefsDataStore.edit { prefs ->
            prefs[Keys.SNOOZE_UNTIL_MS] = epochMs.coerceAtLeast(0L)
        }
    }

    suspend fun setIgnoredVersionTag(tag: String) {
        context.updatePrefsDataStore.edit { prefs ->
            prefs[Keys.IGNORED_VERSION_TAG] = tag.trim()
        }
    }
}
