// app/src/main/java/com/example/elderlydialer/data/datastore/SettingsModeRepository.kt
package com.example.elderlydialer.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.elderlydialer.config.SettingsMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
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
        val MODE_VERSION = intPreferencesKey("mode_version")
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        scope.launch {
            migrateIfNeeded()
        }
    }

    val modes: Flow<List<SettingsMode>> = context.settingsModeDataStore.data.map { prefs ->
        decodeModes(prefs[Keys.MODES])
    }

    val activeModeId: Flow<String> = context.settingsModeDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_MODE_ID] ?: "default"
    }

    val activeMode: Flow<SettingsMode> = combine(modes, activeModeId) { allModes, activeId ->
        allModes.find { it.id == activeId } ?: SettingsMode.defaultMode()
    }

    suspend fun saveModes(modes: List<SettingsMode>) {
        context.settingsModeDataStore.edit { prefs ->
            prefs[Keys.MODES] = json.encodeToString(ensureBuiltIns(modes))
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
                    "elderly" -> SettingsMode.elderlyMode()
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
        val modeToDelete = currentModes.find { it.id == modeId }

        if (modeToDelete?.isBuiltIn == true) return

        val updatedModes = currentModes.filter { it.id != modeId }
        saveModes(updatedModes)

        val activeId = getActiveModeId()
        if (activeId == modeId) {
            setActiveMode("default")
        }
    }

    suspend fun migrateIfNeeded() {
        val prefs = context.settingsModeDataStore.data.first()
        val version = prefs[Keys.MODE_VERSION] ?: 0

        if (version >= 3) return

        val currentModes = decodeModes(prefs[Keys.MODES])
        val migratedModes = currentModes.map { mode ->
            when (mode.id) {
                "default" -> SettingsMode.defaultMode()
                "young" -> SettingsMode.elderlyMode() // Migrate young to elderly
                "elderly" -> SettingsMode.elderlyMode()
                else -> mode.copy(longPressEditMs = 2000L) // Update edit time for custom
            }
        }.filter { it.id != "young" } // Remove old young mode

        val activeId = prefs[Keys.ACTIVE_MODE_ID] ?: "default"
        val newActiveId = if (activeId == "young") "elderly" else activeId

        context.settingsModeDataStore.edit { editor ->
            editor[Keys.MODES] = json.encodeToString(migratedModes)
            editor[Keys.ACTIVE_MODE_ID] = newActiveId
            editor[Keys.MODE_VERSION] = 3
        }
    }

    private suspend fun getCurrentModes(): List<SettingsMode> {
        val prefs = context.settingsModeDataStore.data.first()
        return decodeModes(prefs[Keys.MODES])
    }

    private suspend fun getActiveModeId(): String {
        val prefs = context.settingsModeDataStore.data.first()
        return prefs[Keys.ACTIVE_MODE_ID] ?: "default"
    }

    private fun decodeModes(modesJson: String?): List<SettingsMode> {
        val storedModes = if (modesJson != null) {
            try {
                json.decodeFromString<List<SettingsMode>>(modesJson)
            } catch (_: Exception) {
                getDefaultModes()
            }
        } else {
            getDefaultModes()
        }

        return ensureBuiltIns(storedModes)
    }

    private fun ensureBuiltIns(modes: List<SettingsMode>): List<SettingsMode> {
        val result = modes.toMutableList()

        if (result.none { it.id == "default" }) {
            result.add(0, SettingsMode.defaultMode())
        }

        if (result.none { it.id == "elderly" }) {
            val insertIndex = if (result.size > 1) 1 else result.size
            result.add(insertIndex, SettingsMode.elderlyMode())
        }

        return result
    }

    private fun getDefaultModes(): List<SettingsMode> {
        return listOf(
            SettingsMode.defaultMode(),
            SettingsMode.elderlyMode()
        )
    }
}