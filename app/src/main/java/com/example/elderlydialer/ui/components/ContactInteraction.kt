// app/src/main/java/com/example/elderlydialer/ui/components/ContactInteraction.kt
package com.example.elderlydialer.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import com.example.elderlydialer.config.AppDefaults
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Unified contact interaction:
 * - tap = call
 * - long press = edit
 *
 * The long-press timing is configurable, but defaults to a normal
 * human-friendly value from AppDefaults.
 */
fun Modifier.contactPress(
    interactionSource: MutableInteractionSource,
    onCall: () -> Unit,
    onEdit: () -> Unit,
    editPressDuration: Long = AppDefaults.LONG_PRESS_EDIT_MS
): Modifier = pointerInput(interactionSource, onCall, onEdit, editPressDuration) {
    var triggered = false

    detectTapGestures(
        onTap = {
            if (!triggered) {
                onCall()
            }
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
                    onEdit()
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