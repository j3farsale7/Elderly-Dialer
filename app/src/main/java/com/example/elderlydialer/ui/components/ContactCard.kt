package com.example.elderlydialer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(AppDefaults.CONTACT_CARD_ASPECT_RATIO)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .contactPressGesture(
                onCall = onCall,
                onEdit = onEdit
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
                Text(
                    text = if (name.isBlank() || name == "Unknown" || isPhoneNumber(name)) {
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
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 8.dp)
            )
        }
    }
}

private fun isPhoneNumber(text: String): Boolean {
    return text.all { it.isDigit() || it == '+' || it == '-' || it == ' ' }
}

@Preview(showBackground = true, widthDp = 180)
@Composable
fun ContactCardPreview() {
    ElderlyDialerTheme {
        ContactCard(
            name = "John Doe",
            photoUri = null
        )
    }
}

@Preview(showBackground = true, widthDp = 180)
@Composable
fun ContactCardUnknownPreview() {
    ElderlyDialerTheme {
        ContactCard(
            name = "+123456789",
            photoUri = null
        )
    }
}