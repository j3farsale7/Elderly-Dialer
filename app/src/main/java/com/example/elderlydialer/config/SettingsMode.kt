package com.example.elderlydialer.config

import kotlinx.serialization.Serializable

@Serializable
data class SettingsMode(
    val id: String,
    val name: String,
    val isBuiltIn: Boolean,
    val instantTapToCall: Boolean = false,
    val longPressCallMs: Long = 1000L,
    val longPressEditMs: Long = 2000L,
    val releaseGraceMs: Long = 150L,
    val keypadSoundEnabled: Boolean = true,
    val keypadVibrationEnabled: Boolean = true,
    val gridColumns: Int = 3,
    val missedCallMaxAgeHours: Int = 24,
    val missedCallMaxContacts: Int = 5,
    val recentRowCount: Int = 3,
    val frequentRowCount: Int = 3,
    val topContactsLimit: Int = 5
) {
    companion object {
        fun defaultMode() = SettingsMode(
            id = "default",
            name = "Default (Elderly)",
            isBuiltIn = true,
            instantTapToCall = false,
            longPressCallMs = 1000L
        )

        fun youngMode() = SettingsMode(
            id = "young",
            name = "Young / Fast",
            isBuiltIn = true,
            instantTapToCall = true,
            longPressCallMs = 0L,
            longPressEditMs = 1500L,
            releaseGraceMs = 100L,
            gridColumns = 4
        )
    }
}