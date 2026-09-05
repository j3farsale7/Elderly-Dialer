package com.example.elderlydialer.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.elderlydialer.config.SettingsMode
import com.example.elderlydialer.data.datastore.SettingsModeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsModeViewModel @Inject constructor(
    private val settingsModeRepository: SettingsModeRepository
) : ViewModel() {

    private val _modes = MutableStateFlow<List<SettingsMode>>(emptyList())
    val modes: StateFlow<List<SettingsMode>> = _modes.asStateFlow()

    private val _activeModeId = MutableStateFlow("default")
    val activeModeId: StateFlow<String> = _activeModeId.asStateFlow()

    init {
        loadModes()
        loadActiveModeId()
    }

    private fun loadModes() {
        viewModelScope.launch {
            settingsModeRepository.modes.collect { modeList ->
                _modes.value = modeList
            }
        }
    }

    private fun loadActiveModeId() {
        viewModelScope.launch {
            settingsModeRepository.activeModeId.collect { id ->
                _activeModeId.value = id
            }
        }
    }

    fun setActiveMode(modeId: String) {
        viewModelScope.launch {
            settingsModeRepository.setActiveMode(modeId)
        }
    }

    fun updateMode(mode: SettingsMode) {
        viewModelScope.launch {
            val currentModes = _modes.value.toMutableList()
            val index = currentModes.indexOfFirst { it.id == mode.id }
            if (index >= 0) {
                currentModes[index] = mode
                settingsModeRepository.saveModes(currentModes)
            }
        }
    }

    fun resetMode(modeId: String) {
        viewModelScope.launch {
            settingsModeRepository.resetMode(modeId)
        }
    }

    fun deleteMode(modeId: String) {
        viewModelScope.launch {
            settingsModeRepository.deleteMode(modeId)
        }
    }

    fun addCustomMode(): Boolean {
        val currentModes = _modes.value
        if (currentModes.size >= 3) return false

        val customMode = SettingsMode(
            id = "custom_${System.currentTimeMillis()}",
            name = "Custom ${currentModes.count { it.id.startsWith("custom") } + 1}",
            isBuiltIn = false
        )

        viewModelScope.launch {
            settingsModeRepository.saveModes(currentModes + customMode)
        }
        return true
    }
}