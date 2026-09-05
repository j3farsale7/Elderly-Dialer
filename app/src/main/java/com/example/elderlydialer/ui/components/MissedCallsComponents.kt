package com.example.elderlydialer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.elderlydialer.domain.models.MissedCall
import com.example.elderlydialer.ui.theme.DeclineRed
import com.example.elderlydialer.ui.theme.ElderlyDialerTheme

@Composable
fun MissedCallCircle(
    name: String?,
    photoUri: String?,
    count: Int,
    onCall: () -> Unit = {},
    onEdit: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val displayName = name ?: "Unknown"

    Column(
        modifier = modifier
            .width(88.dp)
            .contactPressGesture(
                onCall = onCall,
                onEdit = onEdit
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(72.dp)
        ) {
            if (photoUri != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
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
                    Text(
                        text = if (displayName.isBlank() || displayName == "Unknown") "?" else displayName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.Call,
                contentDescription = "Missed call",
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

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = displayName,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ClearAllMissedCallsItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(88.dp)
            .height(104.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick),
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
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
    ) {
        Text(
            text = "Missed Calls",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(
                start = 16.dp,
                top = 8.dp,
                end = 16.dp,
                bottom = 4.dp
            )
        )

        LazyRow(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = 8.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(
                items = missedCalls,
                key = { it.id }
            ) { missedCall ->
                MissedCallCircle(
                    name = missedCall.name,
                    photoUri = missedCall.photoUri,
                    count = missedCall.count,
                    onCall = { onMissedCall(missedCall) },
                    onEdit = { onMissedCallEdit(missedCall) }
                )
            }

            item {
                ClearAllMissedCallsItem(
                    onClick = onClearAllClick
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MissedCallCirclePreview() {
    ElderlyDialerTheme {
        MissedCallCircle(
            name = "John Doe",
            photoUri = null,
            count = 3
        )
    }
}

@Preview(showBackground = true, widthDp = 400)
@Composable
fun MissedCallsRowPreview() {
    ElderlyDialerTheme {
        MissedCallsRow(
            missedCalls = listOf(
                MissedCall(
                    id = 1,
                    name = "John Doe",
                    phoneNumber = "123456789",
                    photoUri = null,
                    count = 3,
                    timestamp = System.currentTimeMillis()
                ),
                MissedCall(
                    id = 2,
                    name = "Mary Smith",
                    phoneNumber = "987654321",
                    photoUri = null,
                    count = 1,
                    timestamp = System.currentTimeMillis()
                )
            ),
            onClearAllClick = {}
        )
    }
}