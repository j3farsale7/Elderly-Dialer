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
    callPressDuration: Long = AppDefaults.LONG_PRESS_CALL_MIN_MS,
    editPressDuration: Long = AppDefaults.LONG_PRESS_EDIT_MS,
    modifier: Modifier = Modifier
) {
    val displayName = name ?: "Unknown"
    Column(
        modifier = modifier.width(88.dp).contactPressGesture(onCall, onEdit, callPressDuration, editPressDuration),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(72.dp)) {
            if (photoUri != null) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(photoUri)
                        .crossfade(false)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .build(),
                    contentDescription = displayName,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    AutoSizeText(
                        text = if (displayName.isBlank() || displayName == "Unknown") "?" else displayName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                Icons.Default.Call,
                "Missed",
                tint = Color.White,
                modifier = Modifier.align(Alignment.BottomStart).size(26.dp).background(DeclineRed, CircleShape).padding(5.dp)
            )
            if (count > 1) {
                Box(
                    modifier = Modifier.align(Alignment.TopEnd).size(24.dp).background(MaterialTheme.colorScheme.error, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(count.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onError)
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
fun ClearAllMissedCallsItem(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(88.dp)
            .height(104.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text("Clear All", style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(8.dp))
    }
}

@Composable
fun MissedCallsRow(
    missedCalls: List<MissedCall>,
    onClearAllClick: () -> Unit,
    onMissedCall: (MissedCall) -> Unit = {},
    onMissedCallEdit: (MissedCall) -> Unit = {},
    callPressDuration: Long = AppDefaults.LONG_PRESS_CALL_MIN_MS,
    editPressDuration: Long = AppDefaults.LONG_PRESS_EDIT_MS,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            "Missed Calls",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 4.dp)
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(missedCalls, key = { it.id }) { m ->
                MissedCallCircle(m.name, m.photoUri, m.count, { onMissedCall(m) }, { onMissedCallEdit(m) }, callPressDuration, editPressDuration)
            }
            item { ClearAllMissedCallsItem(onClearAllClick) }
        }
    }
}