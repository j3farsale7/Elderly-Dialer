// app/src/main/java/com/example/elderlydialer/data/datastore/SettingsDataStore.kt
package com.example.elderlydialer.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.elderlydialer.config.AppDefaults
import com.example.elderlydialer.util.PhoneNumberNormalizer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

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
        val VIBRATION_DURATION_MS = intPreferencesKey("vibration_duration_ms")
        val DEFAULT_COUNTRY_CODE = stringPreferencesKey("default_country_code")
        val MISSED_CALLS_CLEARED_BEFORE = longPreferencesKey("missed_calls_cleared_before")
        val DISMISSED_MISSED_CALLS = stringSetPreferencesKey("dismissed_missed_calls")
        val LONG_PRESS_CALL_MS = longPreferencesKey("long_press_call_ms")
        val LONG_PRESS_EDIT_MS = longPreferencesKey("long_press_edit_ms")
    }

    val themeMode: Flow<String> = context.dataStore.data.map { it[Keys.THEME_MODE] ?: AppDefaults.DEFAULT_THEME.name }
    val languageMode: Flow<String> = context.dataStore.data.map { it[Keys.LANGUAGE_MODE] ?: AppDefaults.DEFAULT_LANGUAGE.name }
    val sortMode: Flow<String> = context.dataStore.data.map { it[Keys.SORT_MODE] ?: AppDefaults.DEFAULT_SORT_MODE.name }
    val gridColumns: Flow<Int> = context.dataStore.data.map { it[Keys.GRID_COLUMNS] ?: AppDefaults.GRID_COLUMNS }
    val keypadSound: Flow<Boolean> = context.dataStore.data.map { it[Keys.KEYPAD_SOUND] ?: AppDefaults.KEYPAD_SOUND_ENABLED }
    val keypadVibration: Flow<Boolean> = context.dataStore.data.map { it[Keys.KEYPAD_VIBRATION] ?: AppDefaults.KEYPAD_VIBRATION_ENABLED }
    val vibrationDurationMs: Flow<Int> = context.dataStore.data.map { it[Keys.VIBRATION_DURATION_MS] ?: AppDefaults.VIBRATION_DURATION_MS }
    val missedCallsClearedBefore: Flow<Long> = context.dataStore.data.map { it[Keys.MISSED_CALLS_CLEARED_BEFORE] ?: 0L }
    val dismissedMissedCalls: Flow<Set<String>> = context.dataStore.data.map { it[Keys.DISMISSED_MISSED_CALLS] ?: emptySet() }
    val longPressCallMs: Flow<Long> = context.dataStore.data.map { it[Keys.LONG_PRESS_CALL_MS] ?: AppDefaults.LONG_PRESS_CALL_MIN_MS }
    val longPressEditMs: Flow<Long> = context.dataStore.data.map { it[Keys.LONG_PRESS_EDIT_MS] ?: AppDefaults.LONG_PRESS_EDIT_MS }

    suspend fun setThemeMode(mode: String) { context.dataStore.edit { it[Keys.THEME_MODE] = mode } }
    suspend fun setLanguageMode(mode: String) { context.dataStore.edit { it[Keys.LANGUAGE_MODE] = mode } }
    suspend fun setSortMode(mode: String) { context.dataStore.edit { it[Keys.SORT_MODE] = mode } }
    suspend fun setGridColumns(columns: Int) { context.dataStore.edit { it[Keys.GRID_COLUMNS] = columns } }
    suspend fun setKeypadSound(enabled: Boolean) { context.dataStore.edit { it[Keys.KEYPAD_SOUND] = enabled } }
    suspend fun setKeypadVibration(enabled: Boolean) { context.dataStore.edit { it[Keys.KEYPAD_VIBRATION] = enabled } }
    suspend fun setVibrationDurationMs(ms: Int) { context.dataStore.edit { it[Keys.VIBRATION_DURATION_MS] = ms } }
    suspend fun clearMissedCalls() { context.dataStore.edit { it[Keys.MISSED_CALLS_CLEARED_BEFORE] = System.currentTimeMillis() } }

    suspend fun dismissMissedCall(phoneNumber: String) {
        val normalized = PhoneNumberNormalizer.canonical(phoneNumber)
        if (normalized.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.DISMISSED_MISSED_CALLS] ?: emptySet()
            prefs[Keys.DISMISSED_MISSED_CALLS] = current + normalized
        }
    }

    suspend fun setLongPressCallMs(ms: Long) { context.dataStore.edit { it[Keys.LONG_PRESS_CALL_MS] = ms } }
    suspend fun setLongPressEditMs(ms: Long) { context.dataStore.edit { it[Keys.LONG_PRESS_EDIT_MS] = ms } }
}