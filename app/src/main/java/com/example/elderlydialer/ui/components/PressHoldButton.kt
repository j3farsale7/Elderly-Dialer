package com.example.elderlydialer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.elderlydialer.config.AppDefaults
import com.example.elderlydialer.ui.theme.AnswerGreen
import com.example.elderlydialer.ui.theme.ElderlyDialerTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

fun Modifier.pressHoldTrigger(
    durationMs: Long,
    onTrigger: () -> Unit
): Modifier = this.pointerInput(durationMs) {
    detectTapGestures(
        onPress = {
            val pressScope = this
            var triggered = false

            coroutineScope {
                val triggerJob = launch {
                    delay(durationMs)
                    triggered = true
                    onTrigger()
                }

                pressScope.tryAwaitRelease()

                if (!triggered) {
                    triggerJob.cancel()
                }
            }
        }
    )
}

@Composable
fun PressHoldButton(
    text: String,
    containerColor: Color,
    onTrigger: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .pressHoldTrigger(
                durationMs = AppDefaults.DEFAULT_CALL_BUTTON_PRESS_MS,
                onTrigger = onTrigger
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PressHoldButtonPreview() {
    ElderlyDialerTheme {
        PressHoldButton(
            text = "Hold to Answer",
            containerColor = AnswerGreen,
            onTrigger = {}
        )
    }
}