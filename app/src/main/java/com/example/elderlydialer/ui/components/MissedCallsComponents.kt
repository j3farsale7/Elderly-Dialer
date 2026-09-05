// app/src/main/java/com/example/elderlydialer/ui/components/MissedCallsComponents.kt
package com.example.elderlydialer.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.elderlydialer.config.AppDefaults
import com.example.elderlydialer.domain.models.MissedCall
import com.example.elderlydialer.ui.theme.DeclineRed

@Composable
fun MissedCallCircle(
    name: String?,
    photoUri: String?,
    count: Int,
    onCall: () -> Unit = {},
    onEdit: () -> Unit = {},
    editPressDuration: Long = AppDefaults.LONG_PRESS_EDIT_MS,
    modifier: Modifier = Modifier
) {
    val displayName = name ?: "Unknown"

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val borderColor by animateColorAsState(
        targetValue = if (isPressed) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        },
        animationSpec = tween(80),
        label = "missedCallBorderColor"
    )

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(80),
        label = "missedCallScale"
    )

    Column(
        modifier = modifier
            .width(88.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .contactPress(
                interactionSource = interactionSource,
                onCall = onCall,
                onEdit = onEdit,
                editPressDuration = editPressDuration
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .border(
                    width = 3.dp,
                    color = borderColor,
                    shape = CircleShape
                )
        ) {
            if (photoUri != null) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(photoUri)
                        .crossfade(false)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .build(),
                    contentDescription = displayName,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    AutoSizeText(
                        text = if (displayName.isBlank() || displayName == "Unknown") {
                            "?"
                        } else {
                            displayName.take(1).uppercase()
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.Call,
                contentDescription = "Missed",
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(26.dp)
                    .background(DeclineRed, CircleShape)
                    .padding(5.dp)
            )

            if (count > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(24.dp)
                        .background(MaterialTheme.colorScheme.error, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onError
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        AutoSizeText(
            text = displayName,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ClearAllMissedCallsItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val borderColor by animateColorAsState(
        targetValue = if (isPressed) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(80),
        label = "clearAllBorderColor"
    )

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(80),
        label = "clearAllScale"
    )

    Box(
        modifier = modifier
            .width(88.dp)
            .height(104.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Clear All",
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(8.dp)
        )
    }
}

@Composable
fun MissedCallsRow(
    missedCalls: List<MissedCall>,
    onClearAllClick: () -> Unit,
    onMissedCall: (MissedCall) -> Unit = {},
    onMissedCallEdit: (MissedCall) -> Unit = {},
    editPressDuration: Long = AppDefaults.LONG_PRESS_EDIT_MS,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 0.dp,
            bottom = 6.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = missedCalls,
            key = { "missed_${it.normalizedNumber}" } // Hardened Key
        ) { missedCall ->
            MissedCallCircle(
                name = missedCall.name,
                photoUri = missedCall.photoUri,
                count = missedCall.count,
                onCall = { onMissedCall(missedCall) },
                onEdit = { onMissedCallEdit(missedCall) },
                editPressDuration = editPressDuration
            )
        }

        item(key = "clear_all_missed_calls") {
            ClearAllMissedCallsItem(onClick = onClearAllClick)
        }
    }
}