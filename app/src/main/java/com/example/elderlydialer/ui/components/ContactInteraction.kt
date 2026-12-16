// app/src/main/java/com/example/elderlydialer/ui/components/ContactInteraction.kt
package com.example.elderlydialer.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.elderlydialer.config.AppDefaults
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Unified contact interaction:
 * - tap = call
 * - long press (configurable, default 2 s) = edit, confirmed with a vibration
 *
 * The callbacks are read through rememberUpdatedState, so the gesture detector is NOT torn down
 * and restarted every time the parent recomposes (it used to be keyed on the lambdas, which are
 * new objects on every recomposition — extra work on every visible card while scrolling).
 */
@Composable
fun Modifier.contactPress(
    interactionSource: MutableInteractionSource,
    onCall: () -> Unit,
    onEdit: () -> Unit,
    editPressDuration: Long = AppDefaults.LONG_PRESS_EDIT_MS
): Modifier {
    // A plain @Composable modifier (not `composed {}`), which re-materialised a modifier
    // chain for every card on every recomposition.
    val currentOnCall by rememberUpdatedState(onCall)
    val currentOnEdit by rememberUpdatedState(onEdit)
    val haptics = LocalHapticFeedback.current

    return this.pointerInput(interactionSource, editPressDuration) {
        var triggered = false

        detectTapGestures(
            onTap = {
                if (!triggered) currentOnCall()
            },
            onPress = { offset ->
                triggered = false

                val pressInteraction = PressInteraction.Press(offset)
                interactionSource.tryEmit(pressInteraction)

                var releasedNormally = false

                coroutineScope {
                    val editJob = launch {
                        delay(editPressDuration)
                        triggered = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentOnEdit()
                    }

                    releasedNormally = tryAwaitRelease()
                    editJob.cancel()
                }

                interactionSource.tryEmit(
                    if (releasedNormally) {
                        PressInteraction.Release(pressInteraction)
                    } else {
                        PressInteraction.Cancel(pressInteraction)
                    }
                )
            }
        )
    }
}
