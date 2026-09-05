package com.example.elderlydialer.config

enum class SortMode {
    ALPHABETICAL,
    FREQUENCY
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class LanguageMode {
    SYSTEM,
    ENGLISH,
    ARABIC
}

enum class MinFontScaleMode {
    SYSTEM_FLOOR
}

enum class EmergencyFallbackMode {
    SYSTEM_DIALER_OR_MANUAL
}

object AppDefaults {

    // Long-press gesture timing.
    const val LONG_PRESS_CALL_TARGET_MS = 1000L
    const val LONG_PRESS_CALL_MIN_MS = 800L
    const val LONG_PRESS_CALL_MAX_MS = 2200L
    const val LONG_PRESS_RELEASE_GRACE_MS = 200L
    const val LONG_PRESS_EDIT_MS = 4000L

    // Call screen button press duration.
    const val DEFAULT_CALL_BUTTON_PRESS_MS = 1000L

    // Missed calls section.
    const val MISSED_CALL_MAX_AGE_HOURS = 48
    const val MISSED_CALL_MAX_CONTACTS = 15
    const val MISSED_CALL_SECTION_MAX_HEIGHT_FRACTION = 0.25f
    const val ENABLE_APP_LOCAL_CALL_HISTORY_FALLBACK = true

    // Contact grid.
    const val GRID_COLUMNS = 3
    const val GRID_COLUMNS_LARGE_TEXT = 2

    // Contact card layout.
    // Blueprint uses 3:4. In Compose, aspectRatio expects width / height.
    const val CONTACT_CARD_ASPECT_RATIO = 0.75f
    const val CONTACT_CARD_ASPECT_RATIO_WIDTH = 3
    const val CONTACT_CARD_ASPECT_RATIO_HEIGHT = 4

    // Contact name overlay.
    const val CONTACT_NAME_OVERLAY_HEIGHT_FRACTION = 0.25f
    const val CONTACT_NAME_MARQUEE_DELAY_MS = 1000L

    // Contact image.
    const val MAX_CONTACT_IMAGE_SIZE_MB = 5

    // Recent and frequent contacts.
    const val TOP_CONTACTS_LIMIT = 9
    const val RECENT_ROW_COUNT = 3
    const val FREQUENT_ROW_COUNT = 3

    // Sorting.
    val DEFAULT_SORT_MODE = SortMode.ALPHABETICAL

    // Dialer.
    const val DEFAULT_COUNTRY_CODE = "AUTO"
    val EMERGENCY_FALLBACK_MODE = EmergencyFallbackMode.SYSTEM_DIALER_OR_MANUAL
    const val DISABLE_CALL_BUTTON_WHEN_NO_SIM = true
    const val KEYPAD_SOUND_ENABLED = true
    const val KEYPAD_VIBRATION_ENABLED = true

    // SIM display.
    const val SHOW_SIM_OPERATOR_LABELS = true

    // Appearance.
    val DEFAULT_THEME = ThemeMode.SYSTEM
    val DEFAULT_LANGUAGE = LanguageMode.SYSTEM
    val MIN_FONT_SCALE_MODE = MinFontScaleMode.SYSTEM_FLOOR

    // Privacy.
    const val ENABLE_ANALYTICS = false
    const val ENABLE_CRASH_REPORTING = false
}