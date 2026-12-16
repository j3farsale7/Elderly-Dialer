// app/src/main/java/com/example/elderlydialer/ui/components/ContactCard.kt
package com.example.elderlydialer.ui.components

import androidx.compose.foundation.background
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.elderlydialer.config.AppDefaults
import com.example.elderlydialer.ui.theme.ElderlyDialerTheme

/** Created once, shared by every card (was rebuilt per card per frame before). */
private val NameScrim = Brush.verticalGradient(
    0f to Color.Transparent,
    0.35f to Color.Black.copy(alpha = 0.35f),
    1f to Color.Black.copy(alpha = 0.82f)
)

/**
 * The big photo tile: the heart of the app. Photo fills the card, name sits on a soft dark
 * gradient at the bottom (always readable on any photo). No photo = coloured tile + letter.
 */
@Composable
fun ContactCard(
    name: String,
    photoUri: String?,
    onCall: () -> Unit = {},
    onEdit: () -> Unit = {},
    editPressDuration: Long = AppDefaults.LONG_PRESS_EDIT_MS,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    // One press listener per card (it used to be two), and the pressed look is applied in the
    // layer/draw phase only, so pressing never recomposes the card.
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.96f else 1f, tween(90), label = "cardScale")
    val shape = MaterialTheme.shapes.medium
    val pressColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(AppDefaults.CONTACT_CARD_ASPECT_RATIO)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.shape = shape
                clip = true
            }
            .drawWithContent {
                drawContent()
                if (isPressed) {
                    drawRect(pressColor, style = Stroke(width = 4.dp.toPx() * 2))
                }
            }
            .contactPress(
                interactionSource = interactionSource,
                onCall = onCall,
                onEdit = onEdit,
                editPressDuration = editPressDuration
            )
    ) {
        ContactAvatar(
            name = name,
            photoUri = photoUri,
            shape = RectangleShape,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.34f)
                .align(Alignment.BottomCenter)
                .background(NameScrim)
        )

        AutoSizeText(
            text = name,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 8.dp, vertical = 10.dp)
        )
    }
}

@Preview(showBackground = true, widthDp = 180)
@Composable
fun ContactCardPreview() {
    ElderlyDialerTheme {
        ContactCard("John Doe", null)
    }
}
