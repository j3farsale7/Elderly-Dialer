package com.example.elderlydialer.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.elderlydialer.ui.theme.ContactTileColors
import kotlin.math.abs

/** Spacing scale used across all screens. */
@Immutable
object Spacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

/** Smallest touch target anywhere in the app (Android's minimum is 48dp; old hands need more). */
val MinTouchTarget = 64.dp

/**
 * Scales an element down slightly while pressed. The scale is read inside graphicsLayer,
 * so pressing animates on the draw phase only (no recomposition per frame).
 */
@Composable
fun Modifier.pressScale(interactionSource: MutableInteractionSource, pressedScale: Float = 0.94f): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = tween(90),
        label = "pressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Big round icon button (top bars, call controls). Label is optional and always fits. */
@Composable
fun CircleActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = MinTouchTarget,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .pressScale(interaction)
            .clip(CircleShape)
            .background(if (enabled) containerColor else containerColor.copy(alpha = 0.4f))
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(size * 0.46f)
        )
    }
}

/**
 * The one big button style of the app: full width, at least 72dp tall, optional leading icon,
 * label that shrinks to fit instead of overflowing.
 */
@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = if (containerColor == MaterialTheme.colorScheme.primary) {
        MaterialTheme.colorScheme.onPrimary
    } else if (containerColor == MaterialTheme.colorScheme.surfaceVariant ||
        containerColor == MaterialTheme.colorScheme.primaryContainer
    ) {
        MaterialTheme.colorScheme.onSurface
    } else {
        Color.White
    },
    shape: Shape = MaterialTheme.shapes.medium
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .pressScale(interaction, 0.97f)
            .clip(shape)
            .background(if (enabled) containerColor else containerColor.copy(alpha = 0.45f))
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(30.dp)
            )
            Box(Modifier.size(Spacing.m))
        }
        AutoSizeText(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 2,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

/** Small icon + label above a section (icons let non-readers tell sections apart). */
@Composable
fun SectionHeader(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.xs, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Box(Modifier.size(Spacing.s))
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

/** Stable colour for a contact without photo. */
fun contactTileColor(key: String): Color =
    ContactTileColors[abs(key.hashCode() % ContactTileColors.size)]

fun contactInitial(name: String?): String {
    val n = name?.trim().orEmpty()
    if (n.isEmpty() || n.all { it.isDigit() || it in "+-() " }) return "?"
    return n.first().uppercase()
}

/**
 * Photo of a contact, or a coloured tile with the first letter when there is no photo.
 * Used by cards, missed calls, search, dialer suggestions and the call screen, so a person
 * looks the same everywhere.
 */
@Composable
fun ContactAvatar(
    name: String?,
    photoUri: String?,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    colorKey: String = name.orEmpty()
) {
    if (photoUri != null) {
        val context = LocalContext.current
        val request = remember(photoUri) {
            ImageRequest.Builder(context)
                .data(photoUri)
                .crossfade(false)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            // Neutral colour while the photo decodes, instead of an empty hole.
            modifier = modifier
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
    } else {
        // Coloured tile + big letter, drawn directly: a single layout node with no nested
        // composition. The letter size follows the tile, not the phone's font setting.
        val measurer = rememberTextMeasurer(cacheSize = 1)
        val letter = contactInitial(name)
        val tileColor = contactTileColor(colorKey)
        Spacer(
            modifier = modifier
                .clip(shape)
                .drawWithCache {
                    val layout = measurer.measure(
                        text = letter,
                        style = TextStyle(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = (size.minDimension * 0.45f).toSp()
                        )
                    )
                    val topLeft = Offset(
                        (size.width - layout.size.width) / 2f,
                        (size.height - layout.size.height) / 2f
                    )
                    onDrawBehind {
                        drawRect(tileColor)
                        drawText(layout, topLeft = topLeft)
                    }
                }
                .semantics { contentDescription = name.orEmpty() }
        )
    }
}
