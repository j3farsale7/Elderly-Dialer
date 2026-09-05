package com.example.elderlydialer.config

import kotlinx.serialization.Serializable

@Serializable
data class SettingsMode(
    val id: String,
    val name: String,
    val isBuiltIn: Boolean,
    val longPressCallMs: Long = AppDefaults.LONG_PRESS_CALL_MIN_MS,
    val longPressEditMs: Long = AppDefaults.LONG_PRESS_EDIT_MS,
    val releaseGraceMs: Long = AppDefaults.LONG_PRESS_RELEASE_GRACE_MS,
    val keypadSoundEnabled: Boolean = AppDefaults.KEYPAD_SOUND_ENABLED,
    val keypadVibrationEnabled: Boolean = AppDefaults.KEYPAD_VIBRATION_ENABLED,
    val gridColumns: Int = AppDefaults.GRID_COLUMNS,
    val missedCallMaxAgeHours: Int = AppDefaults.MISSED_CALL_MAX_AGE_HOURS,
    val missedCallMaxContacts: Int = AppDefaults.MISSED_CALL_MAX_CONTACTS,
    val recentRowCount: Int = AppDefaults.RECENT_ROW_COUNT,
    val frequentRowCount: Int = AppDefaults.FREQUENT_ROW_COUNT,
    val topContactsLimit: Int = AppDefaults.TOP_CONTACTS_LIMIT
) {
    companion object {
        fun defaultMode() = SettingsMode(
            id = "default",
            name = "Default (Elderly)",
            isBuiltIn = true
        )

        fun youngMode() = SettingsMode(
            id = "young",
            name = "Young / Fast",
            isBuiltIn = true,
            longPressCallMs = 500,
            longPressEditMs = 2000,
            releaseGraceMs = 100,
            gridColumns = 4,
            recentRowCount = 5,
            frequentRowCount = 5,
            topContactsLimit = 12
        )
    }
}