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
    onEdit: () -> Unit
): Modifier = this.pointerInput(onCall, onEdit) {
    detectTapGestures(
        onPress = {
            val pressScope = this
            val startTime = System.currentTimeMillis()
            var editFired = false

            coroutineScope {
                val editJob = launch {
                    delay(AppDefaults.LONG_PRESS_EDIT_MS)
                    editFired = true
                    onEdit()
                }

                val releasedNormally = pressScope.tryAwaitRelease()
                val duration = System.currentTimeMillis() - startTime

                editJob.cancel()

                if (releasedNormally && !editFired) {
                    val insideCallWindow =
                        duration >= AppDefaults.LONG_PRESS_CALL_MIN_MS &&
                                duration <= AppDefaults.LONG_PRESS_CALL_MAX_MS

                    if (insideCallWindow) {
                        delay(AppDefaults.LONG_PRESS_RELEASE_GRACE_MS)
                        onCall()
                    }
                }
            }
        }
    )
}