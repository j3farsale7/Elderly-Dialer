// app/src/main/java/com/example/elderlydialer/util/KeypadFeedbackController.kt
package com.example.elderlydialer.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
import com.example.elderlydialer.config.AppDefaults
import com.example.elderlydialer.data.datastore.SettingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class KeypadFeedbackController @Inject constructor(
    @ApplicationContext private val context: Context,
    settingsDataStore: SettingsDataStore
) {
    private val vibrator: Vibrator? = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    private var toneGenerator: ToneGenerator? = null

    var soundEnabled: Boolean = AppDefaults.KEYPAD_SOUND_ENABLED
        private set
    var vibrationEnabled: Boolean = AppDefaults.KEYPAD_VIBRATION_ENABLED
        private set
    var vibrationDurationMs: Int = AppDefaults.VIBRATION_DURATION_MS
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    init {
        scope.launch {
            combine(
                settingsDataStore.keypadSound,
                settingsDataStore.keypadVibration,
                settingsDataStore.vibrationDurationMs
            ) { sound: Boolean, vibration: Boolean, duration: Int ->
                Triple(sound, vibration, duration)
            }.collect { (sound, vibration, duration) ->
                soundEnabled = sound
                vibrationEnabled = vibration
                vibrationDurationMs = duration
            }
        }
    }

    private fun ensureToneGenerator() {
        if (toneGenerator == null) {
            try {
                toneGenerator = ToneGenerator(AudioManager.STREAM_DTMF, 80)
            } catch (_: Exception) {
                toneGenerator = null
            }
        }
    }

    fun playDigit(digit: String) {
        if (!soundEnabled) return
        val tone = when (digit) {
            "0" -> ToneGenerator.TONE_DTMF_0
            "1" -> ToneGenerator.TONE_DTMF_1
            "2" -> ToneGenerator.TONE_DTMF_2
            "3" -> ToneGenerator.TONE_DTMF_3
            "4" -> ToneGenerator.TONE_DTMF_4
            "5" -> ToneGenerator.TONE_DTMF_5
            "6" -> ToneGenerator.TONE_DTMF_6
            "7" -> ToneGenerator.TONE_DTMF_7
            "8" -> ToneGenerator.TONE_DTMF_8
            "9" -> ToneGenerator.TONE_DTMF_9
            "*" -> ToneGenerator.TONE_DTMF_S
            "#" -> ToneGenerator.TONE_DTMF_P
            "+" -> ToneGenerator.TONE_DTMF_0
            else -> return
        }
        try {
            ensureToneGenerator()
            toneGenerator?.startTone(tone, 120)
        } catch (_: Exception) {}
    }

    fun vibrateShort() {
        if (!vibrationEnabled) return
        try {
            vibrator?.vibrate(
                VibrationEffect.createOneShot(
                    vibrationDurationMs.toLong(),
                    VibrationEffect.DEFAULT_AMPLITUDE
                )
            )
        } catch (_: Exception) {}
    }

    fun vibrateLong() {
        if (!vibrationEnabled) return
        try {
            vibrator?.vibrate(
                VibrationEffect.createOneShot(
                    (vibrationDurationMs * 1.5).toLong(),
                    VibrationEffect.DEFAULT_AMPLITUDE
                )
            )
        } catch (_: Exception) {}
    }
}