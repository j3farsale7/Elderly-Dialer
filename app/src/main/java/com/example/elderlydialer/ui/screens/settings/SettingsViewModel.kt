package com.example.elderlydialer.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.elderlydialer.config.AppDefaults
import com.example.elderlydialer.config.LanguageMode
import com.example.elderlydialer.config.SortMode
import com.example.elderlydialer.config.ThemeMode
import com.example.elderlydialer.data.datastore.SettingsDataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val themeMode: ThemeMode = AppDefaults.DEFAULT_THEME,
    val languageMode: LanguageMode = AppDefaults.DEFAULT_LANGUAGE,
    val sortMode: SortMode = AppDefaults.DEFAULT_SORT_MODE,
    val gridColumns: Int = AppDefaults.GRID_COLUMNS,
    val keypadSoundEnabled: Boolean = AppDefaults.KEYPAD_SOUND_ENABLED,
    val keypadVibrationEnabled: Boolean = AppDefaults.KEYPAD_VIBRATION_ENABLED,
    val isLoading: Boolean = true
) {
    val largeGridEnabled: Boolean
        get() = gridColumns == AppDefaults.GRID_COLUMNS_LARGE_TEXT
}

private data class SettingsTuple5(
    val theme: String,
    val language: String,
    val sort: String,
    val gridColumns: Int,
    val keypadSound: Boolean
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        observeSettings()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            // Combine the first 5 flows into a tuple
            val firstFive = combine(
                settingsDataStore.themeMode,
                settingsDataStore.languageMode,
                settingsDataStore.sortMode,
                settingsDataStore.gridColumns,
                settingsDataStore.keypadSound
            ) { theme, language, sort, gridColumns, keypadSound ->
                SettingsTuple5(theme, language, sort, gridColumns, keypadSound)
            }

            // Combine the tuple with the 6th flow
            combine(
                firstFive,
                settingsDataStore.keypadVibration
            ) { tuple, keypadVibration ->
                SettingsUiState(
                    themeMode = themeFromString(tuple.theme),
                    languageMode = languageFromString(tuple.language),
                    sortMode = sortFromString(tuple.sort),
                    gridColumns = tuple.gridColumns,
                    keypadSoundEnabled = tuple.keypadSound,
                    keypadVibrationEnabled = keypadVibration,
                    isLoading = false
                )
            }.collect { newState ->
                _state.value = newState
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsDataStore.setThemeMode(mode.name)
        }
    }

    fun setSortMode(mode: SortMode) {
        viewModelScope.launch {
            settingsDataStore.setSortMode(mode.name)
        }
    }

    fun setLargeGridEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val columns = if (enabled) {
                AppDefaults.GRID_COLUMNS_LARGE_TEXT
            } else {
                AppDefaults.GRID_COLUMNS
            }
            settingsDataStore.setGridColumns(columns)
        }
    }

    fun setKeypadSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setKeypadSound(enabled)
        }
    }

    fun setKeypadVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setKeypadVibration(enabled)
        }
    }

    private fun themeFromString(value: String): ThemeMode {
        return ThemeMode.values().firstOrNull { it.name == value }
            ?: AppDefaults.DEFAULT_THEME
    }

    private fun languageFromString(value: String): LanguageMode {
        return LanguageMode.values().firstOrNull { it.name == value }
            ?: AppDefaults.DEFAULT_LANGUAGE
    }

    private fun sortFromString(value: String): SortMode {
        return SortMode.values().firstOrNull { it.name == value }
            ?: AppDefaults.DEFAULT_SORT_MODE
    }
}