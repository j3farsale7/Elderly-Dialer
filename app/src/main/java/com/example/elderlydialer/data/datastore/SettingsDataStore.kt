package com.example.elderlydialer.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.elderlydialer.config.AppDefaults
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import androidx.datastore.preferences.core.stringSetPreferencesKey

private val Context.dataStore by preferencesDataStore(name = "settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
        val SORT_MODE = stringPreferencesKey("sort_mode")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val KEYPAD_SOUND = booleanPreferencesKey("keypad_sound")
        val KEYPAD_VIBRATION = booleanPreferencesKey("keypad_vibration")
        val DEFAULT_COUNTRY_CODE = stringPreferencesKey("default_country_code")
        val MISSED_CALLS_CLEARED_BEFORE = longPreferencesKey("missed_calls_cleared_before")
        val DISMISSED_MISSED_CALLS = stringSetPreferencesKey("dismissed_missed_calls")
    }

    val themeMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.THEME_MODE] ?: AppDefaults.DEFAULT_THEME.name
    }

    val languageMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.LANGUAGE_MODE] ?: AppDefaults.DEFAULT_LANGUAGE.name
    }

    val sortMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.SORT_MODE] ?: AppDefaults.DEFAULT_SORT_MODE.name
    }

    val gridColumns: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.GRID_COLUMNS] ?: AppDefaults.GRID_COLUMNS
    }

    val keypadSound: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEYPAD_SOUND] ?: AppDefaults.KEYPAD_SOUND_ENABLED
    }

    val keypadVibration: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.KEYPAD_VIBRATION] ?: AppDefaults.KEYPAD_VIBRATION_ENABLED
    }

    val missedCallsClearedBefore: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[Keys.MISSED_CALLS_CLEARED_BEFORE] ?: 0L
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode }
    }

    suspend fun setLanguageMode(mode: String) {
        context.dataStore.edit { prefs -> prefs[Keys.LANGUAGE_MODE] = mode }
    }

    suspend fun setSortMode(mode: String) {
        context.dataStore.edit { prefs -> prefs[Keys.SORT_MODE] = mode }
    }

    suspend fun setGridColumns(columns: Int) {
        context.dataStore.edit { prefs -> prefs[Keys.GRID_COLUMNS] = columns }
    }

    suspend fun setKeypadSound(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.KEYPAD_SOUND] = enabled }
    }

    suspend fun setKeypadVibration(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.KEYPAD_VIBRATION] = enabled }
    }

    suspend fun clearMissedCalls() {
        context.dataStore.edit { prefs ->
            prefs[Keys.MISSED_CALLS_CLEARED_BEFORE] = System.currentTimeMillis()
        }
    }

    val dismissedMissedCalls: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.DISMISSED_MISSED_CALLS] ?: emptySet()
    }

    suspend fun dismissMissedCall(phoneNumber: String) {
        val normalized = phoneNumber.filter { it.isDigit() || it == '+' }
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.DISMISSED_MISSED_CALLS] ?: emptySet()
            prefs[Keys.DISMISSED_MISSED_CALLS] = current + normalized
        }
    }

    suspend fun clearDismissedMissedCalls() {
        context.dataStore.edit { prefs ->
            prefs[Keys.DISMISSED_MISSED_CALLS] = emptySet()
        }
    }
}