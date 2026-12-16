// app/src/main/java/com/example/elderlydialer/ui/components/MissedCallsComponents.kt
package com.example.elderlydialer.ui.components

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallMissed
import androidx.compose.material.icons.filled.DoneAll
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.elderlydialer.R
import com.example.elderlydialer.config.AppDefaults
import com.example.elderlydialer.domain.models.MissedCall
import com.example.elderlydialer.ui.theme.MissedRed

private val MissedAvatarSize = 84.dp
private val MissedItemWidth = 96.dp

@Composable
fun MissedCallCircle(
    name: String?,
    photoUri: String?,
    count: Int,
    onCall: () -> Unit = {},
    onEdit: () -> Unit = {},
    editPressDuration: Long = AppDefaults.LONG_PRESS_EDIT_MS,
    modifier: Modifier = Modifier,
    colorKey: String = name.orEmpty()
) {
    val displayName = name ?: "?"
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Column(
        modifier = modifier
            .width(MissedItemWidth)
            .pressScale(interactionSource, 0.94f)
            .contactPress(
                interactionSource = interactionSource,
                onCall = onCall,
                onEdit = onEdit,
                editPressDuration = editPressDuration
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(MissedAvatarSize)) {
            // Red ring = "missed" at a glance, no reading needed.
            ContactAvatar(
                name = name,
                photoUri = photoUri,
                colorKey = colorKey,
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = 4.dp,
                        color = if (isPressed) MaterialTheme.colorScheme.primary else MissedRed,
                        shape = CircleShape
                    )
                    .padding(6.dp)
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MissedRed)
                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (count > 1) {
                    Text(
                        text = if (count > 9) "9+" else count.toString(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.dp.toFixedSp(),
                        maxLines = 1
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.CallMissed,
                        contentDescription = stringResource(R.string.missed_call),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        AutoSizeText(
            text = displayName,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun ClearAllMissedCallsItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .width(MissedItemWidth)
            .pressScale(interactionSource, 0.94f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(MissedAvatarSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.DoneAll,
                contentDescription = stringResource(R.string.clear_all),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(38.dp)
            )
        }

        Spacer(Modifier.height(6.dp))

        AutoSizeText(
            text = stringResource(R.string.clear_all),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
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
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(
            items = missedCalls,
            key = { "missed_${it.normalizedNumber}" },
            contentType = { "missed" }
        ) { missedCall ->
            MissedCallCircle(
                name = missedCall.name,
                photoUri = missedCall.photoUri,
                count = missedCall.count,
                colorKey = missedCall.name ?: missedCall.normalizedNumber,
                onCall = { onMissedCall(missedCall) },
                onEdit = { onMissedCallEdit(missedCall) },
                editPressDuration = editPressDuration
            )
        }

        item(key = "clear_all_missed_calls", contentType = "clear") {
            ClearAllMissedCallsItem(onClick = onClearAllClick)
        }
    }
}
