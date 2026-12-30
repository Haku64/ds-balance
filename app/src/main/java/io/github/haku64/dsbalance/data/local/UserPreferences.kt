package io.github.haku64.dsbalance.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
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
