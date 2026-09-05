package com.example.elderlydialer.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import com.example.elderlydialer.config.AppDefaults
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

fun Modifier.contactPressGesture(
    onCall: () -> Unit,
    onEdit: () -> Unit,
    callPressDuration: Long = AppDefaults.LONG_PRESS_CALL_MIN_MS,
    editPressDuration: Long = AppDefaults.LONG_PRESS_EDIT_MS
) = this.pointerInput(onCall, onEdit, callPressDuration, editPressDuration) {
    detectTapGestures(
        // onTap ONLY fires if it's a successful tap (finger didn't move/scroll)
        onTap = {
            if (callPressDuration == 0L) {
                onCall()
            }
        },
        onPress = {
            // If it's instant tap mode, we do nothing here and let onTap handle it
            if (callPressDuration == 0L) {
                tryAwaitRelease()
                return@detectTapGestures
            }

            var triggered = false
            coroutineScope {
                val callJob = launch {
                    delay(callPressDuration)
                    if (!triggered) {
                        triggered = true
                        onCall()
                    }
                }
                val editJob = launch {
                    delay(editPressDuration)
                    if (!triggered) {
                        triggered = true
                        onEdit()
                    }
                }

                // tryAwaitRelease returns false if the gesture was cancelled (e.g. by scrolling)
                val released = tryAwaitRelease()
                if (!released || !triggered) {
                    callJob.cancel()
                    editJob.cancel()
                }
            }
        }
    )
}