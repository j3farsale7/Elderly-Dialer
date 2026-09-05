// app/src/main/java/com/example/elderlydialer/ui/components/ContactCard.kt
package com.example.elderlydialer.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.elderlydialer.config.AppDefaults
import com.example.elderlydialer.ui.theme.ElderlyDialerTheme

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
    val isPressed by interactionSource.collectIsPressedAsState()

    val borderColor by animateColorAsState(
        targetValue = if (isPressed) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        },
        animationSpec = tween(80),
        label = "contactCardBorderColor"
    )

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(80),
        label = "contactCardScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(AppDefaults.CONTACT_CARD_ASPECT_RATIO)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .border(
                width = 3.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .contactPress(
                interactionSource = interactionSource,
                onCall = onCall,
                onEdit = onEdit,
                editPressDuration = editPressDuration
            )
    ) {
        if (photoUri != null) {
            AsyncImage(
                model = photoUri,
                contentDescription = name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                AutoSizeText(
                    text = if (
                        name.isBlank() ||
                        name == "Unknown" ||
                        name.all { it.isDigit() || it == '+' || it == '-' }
                    ) {
                        "?"
                    } else {
                        name.take(1).uppercase()
                    },
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(AppDefaults.CONTACT_NAME_OVERLAY_HEIGHT_FRACTION)
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.7f))
        ) {
            AutoSizeText(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 8.dp)
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 180)
@Composable
fun ContactCardPreview() {
    ElderlyDialerTheme {
        ContactCard("John Doe", null)
    }
}