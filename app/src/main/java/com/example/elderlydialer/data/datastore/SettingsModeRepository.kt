package com.example.elderlydialer.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.elderlydialer.config.SettingsMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsModeDataStore by preferencesDataStore(name = "settings_modes")

@Singleton
class SettingsModeRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val MODES = stringPreferencesKey("modes_json")
        val ACTIVE_MODE_ID = stringPreferencesKey("active_mode_id")
    }

    private val json = Json { ignoreUnknownKeys = true }

    val modes: Flow<List<SettingsMode>> = context.settingsModeDataStore.data.map { prefs ->
        val modesJson = prefs[Keys.MODES]
        if (modesJson != null) {
            try {
                json.decodeFromString<List<SettingsMode>>(modesJson)
            } catch (e: Exception) {
                getDefaultModes()
            }
        } else {
            getDefaultModes()
        }
    }

    val activeModeId: Flow<String> = context.settingsModeDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_MODE_ID] ?: "default"
    }

    val activeMode: Flow<SettingsMode> = context.settingsModeDataStore.data.map { prefs ->
        val activeId = prefs[Keys.ACTIVE_MODE_ID] ?: "default"
        val modesJson = prefs[Keys.MODES]
        val allModes = if (modesJson != null) {
            try {
                json.decodeFromString<List<SettingsMode>>(modesJson)
            } catch (e: Exception) {
                getDefaultModes()
            }
        } else {
            getDefaultModes()
        }
        allModes.find { it.id == activeId } ?: SettingsMode.defaultMode()
    }

    suspend fun saveModes(modes: List<SettingsMode>) {
        context.settingsModeDataStore.edit { prefs ->
            prefs[Keys.MODES] = json.encodeToString(modes)
        }
    }

    suspend fun setActiveMode(modeId: String) {
        context.settingsModeDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_MODE_ID] = modeId
        }
    }

    suspend fun resetMode(modeId: String) {
        val currentModes = getCurrentModes()
        val updatedModes = currentModes.map { mode ->
            if (mode.id == modeId) {
                when (modeId) {
                    "default" -> SettingsMode.defaultMode()
                    "young" -> SettingsMode.youngMode()
                    else -> mode
                }
            } else {
                mode
            }
        }
        saveModes(updatedModes)
    }

    suspend fun deleteMode(modeId: String) {
        val currentModes = getCurrentModes()
        val updatedModes = currentModes.filter { it.id != modeId }
        saveModes(updatedModes)

        val activeId = getActiveModeId()
        if (activeId == modeId) {
            setActiveMode("default")
        }
    }

    private suspend fun getCurrentModes(): List<SettingsMode> {
        var result = getDefaultModes()
        context.settingsModeDataStore.edit { prefs ->
            val modesJson = prefs[Keys.MODES]
            if (modesJson != null) {
                try {
                    result = json.decodeFromString<List<SettingsMode>>(modesJson)
                } catch (e: Exception) {
                    result = getDefaultModes()
                }
            }
        }
        return result
    }

    private suspend fun getActiveModeId(): String {
        var result = "default"
        context.settingsModeDataStore.edit { prefs ->
            result = prefs[Keys.ACTIVE_MODE_ID] ?: "default"
        }
        return result
    }

    private fun getDefaultModes(): List<SettingsMode> {
        return listOf(
            SettingsMode.defaultMode(),
            SettingsMode.youngMode()
        )
    }
}