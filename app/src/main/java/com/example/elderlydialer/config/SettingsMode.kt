// app/src/main/java/com/example/elderlydialer/config/SettingsMode.kt
package com.example.elderlydialer.config

import kotlinx.serialization.Serializable

@Serializable
data class SettingsMode(
    val id: String,
    val name: String,
    val isBuiltIn: Boolean,
    val instantTapToCall: Boolean = true,
    val longPressCallMs: Long = 0L,
    val longPressEditMs: Long = 2000L,
    val releaseGraceMs: Long = 100L,
    val keypadSoundEnabled: Boolean = true,
    val keypadVibrationEnabled: Boolean = true,
    val vibrationDurationMs: Int = 50,
    val gridColumns: Int = 3,
    val missedCallMaxAgeHours: Int = 48,
    val missedCallMaxContacts: Int = 15,
    val recentRowCount: Int = 3,
    val frequentRowCount: Int = 3,
    val topContactsLimit: Int = 9
) {
    companion object {
        fun defaultMode() = SettingsMode(
            id = "default",
            name = "Standard",
            isBuiltIn = true,
            instantTapToCall = true,
            longPressCallMs = 0L,
            longPressEditMs = 2000L,
            releaseGraceMs = 100L,
            keypadSoundEnabled = true,
            keypadVibrationEnabled = true,
            vibrationDurationMs = 50,
            gridColumns = 3,
            missedCallMaxAgeHours = 48,
            missedCallMaxContacts = 15,
            recentRowCount = 3,
            frequentRowCount = 3,
            topContactsLimit = 9
        )

        fun elderlyMode() = SettingsMode(
            id = "elderly",
            name = "Elderly",
            isBuiltIn = true,
            instantTapToCall = false,
            longPressCallMs = 2000L, // "First short press"
            longPressEditMs = 2000L,
            releaseGraceMs = 150L,
            keypadSoundEnabled = true,
            keypadVibrationEnabled = true,
            vibrationDurationMs = 100, // Stronger vibration
            gridColumns = 2,
            missedCallMaxAgeHours = 48,
            missedCallMaxContacts = 15,
            recentRowCount = 3,
            frequentRowCount = 3,
            topContactsLimit = 9
        )
    }
}