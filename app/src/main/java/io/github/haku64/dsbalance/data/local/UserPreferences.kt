package io.github.haku64.dsbalance.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "ds_balance_settings")

interface KeySelectionStore {
    val selectedKeyId: Flow<String?>
    suspend fun setSelectedKeyId(id: String?)
}

class DataStoreKeySelectionStore(private val context: Context) : KeySelectionStore {
    private val selectedKeyIdKey = stringPreferencesKey("selected_key_id")

    override val selectedKeyId: Flow<String?> =
        context.settingsDataStore.data.map { prefs -> prefs[selectedKeyIdKey] }

    override suspend fun setSelectedKeyId(id: String?) {
        context.settingsDataStore.edit { prefs ->
            if (id == null) prefs.remove(selectedKeyIdKey) else prefs[selectedKeyIdKey] = id
        }
    }
}

interface UpdatePreferences {
    val autoCheckEnabled: Flow<Boolean>
    val lastCheckAt: Flow<Long>
    val ignoredVersion: Flow<String?>

    suspend fun setAutoCheckEnabled(enabled: Boolean)
    suspend fun setLastCheckAt(time: Long)
    suspend fun setIgnoredVersion(version: String?)
}

class DataStoreUpdatePreferences(private val context: Context) : UpdatePreferences {
    private val autoCheckKey = booleanPreferencesKey("auto_check_update")
    private val lastCheckKey = longPreferencesKey("last_update_check_at")
    private val ignoredVersionKey = stringPreferencesKey("ignored_update_version")

    override val autoCheckEnabled: Flow<Boolean> =
        context.settingsDataStore.data.map { prefs -> prefs[autoCheckKey] ?: true }

    override val lastCheckAt: Flow<Long> =
        context.settingsDataStore.data.map { prefs -> prefs[lastCheckKey] ?: 0L }

    override val ignoredVersion: Flow<String?> =
        context.settingsDataStore.data.map { prefs -> prefs[ignoredVersionKey] }

    override suspend fun setAutoCheckEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs -> prefs[autoCheckKey] = enabled }
    }

    override suspend fun setLastCheckAt(time: Long) {
        context.settingsDataStore.edit { prefs -> prefs[lastCheckKey] = time }
    }

    override suspend fun setIgnoredVersion(version: String?) {
        context.settingsDataStore.edit { prefs ->
            if (version == null) prefs.remove(ignoredVersionKey) else prefs[ignoredVersionKey] = version
        }
    }
}
