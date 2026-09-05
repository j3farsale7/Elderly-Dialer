package com.example.elderlydialer.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.elderlydialer.config.AppDefaults
import com.example.elderlydialer.config.LanguageMode
import com.example.elderlydialer.config.SortMode
import com.example.elderlydialer.config.ThemeMode
import com.example.elderlydialer.data.datastore.SettingsDataStore
import com.example.elderlydialer.data.datastore.SettingsModeRepository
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
    val isLoading: Boolean = true,
    val isAdvancedModeActive: Boolean = false
) {
    val largeGridEnabled: Boolean
        get() = gridColumns == AppDefaults.GRID_COLUMNS_LARGE_TEXT
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    private val settingsModeRepository: SettingsModeRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        observeSettings()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            combine(
                settingsDataStore.themeMode,
                settingsDataStore.languageMode,
                settingsDataStore.sortMode,
                settingsDataStore.gridColumns,
                settingsDataStore.keypadSound,
                settingsDataStore.keypadVibration,
                settingsModeRepository.activeModeId
            ) { values ->
                val theme = values[0] as String
                val language = values[1] as String
                val sort = values[2] as String
                val grid = values[3] as Int
                val sound = values[4] as Boolean
                val vibration = values[5] as Boolean
                val activeModeId = values[6] as String

                SettingsUiState(
                    themeMode = themeFromString(theme),
                    languageMode = languageFromString(language),
                    sortMode = sortFromString(sort),
                    gridColumns = grid,
                    keypadSoundEnabled = sound,
                    keypadVibrationEnabled = vibration,
                    isLoading = false,
                    isAdvancedModeActive = activeModeId != "default"
                )
            }.collect { newState ->
                _state.value = newState
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsDataStore.setThemeMode(mode.name) }
    }

    fun setSortMode(mode: SortMode) {
        viewModelScope.launch { settingsDataStore.setSortMode(mode.name) }
    }

    fun setLargeGridEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val columns = if (enabled) AppDefaults.GRID_COLUMNS_LARGE_TEXT else AppDefaults.GRID_COLUMNS
            settingsDataStore.setGridColumns(columns)
        }
    }

    fun setKeypadSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setKeypadSound(enabled) }
    }

    fun setKeypadVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setKeypadVibration(enabled) }
    }

    private fun themeFromString(value: String): ThemeMode {
        return ThemeMode.values().firstOrNull { it.name == value } ?: AppDefaults.DEFAULT_THEME
    }

    private fun languageFromString(value: String): LanguageMode {
        return LanguageMode.values().firstOrNull { it.name == value } ?: AppDefaults.DEFAULT_LANGUAGE
    }

    private fun sortFromString(value: String): SortMode {
        return SortMode.values().firstOrNull { it.name == value } ?: AppDefaults.DEFAULT_SORT_MODE
    }
}