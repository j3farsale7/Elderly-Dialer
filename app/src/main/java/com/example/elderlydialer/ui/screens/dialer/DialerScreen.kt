@file:OptIn(ExperimentalFoundationApi::class)

package com.example.elderlydialer.ui.screens.dialer

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.elderlydialer.domain.models.Contact
import com.example.elderlydialer.ui.theme.AnswerGreen
import com.example.elderlydialer.ui.theme.ElderlyDialerTheme
import com.example.elderlydialer.util.SimInfo

private val dialKeysWithLetters = listOf(
    "1" to "",
    "2" to "ABC",
    "3" to "DEF",
    "4" to "GHI",
    "5" to "JKL",
    "6" to "MNO",
    "7" to "PQRS",
    "8" to "TUV",
    "9" to "WXYZ",
    "*" to "",
    "0" to "+",
    "#" to ""
)

@Composable
fun DialerScreen(
    onAddClick: (String) -> Unit,
    onOpenContactsSearch: () -> Unit,
    onSettingsClick: () -> Unit,
    viewModel: DialerViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val availableSims by viewModel.availableSims.collectAsState()

    DialerScreenContent(
        enteredNumber = uiState.enteredNumber,
        searchResults = uiState.searchResults,
        availableSims = availableSims,
        onDigit = viewModel::onDigit,
        onBackspace = viewModel::onBackspace,
        onLongBackspace = viewModel::onLongBackspace,
        onAddClick = { onAddClick(uiState.enteredNumber) },
        onOpenContactsSearch = onOpenContactsSearch,
        onSettingsClick = onSettingsClick,
        onCallClick = viewModel::onCallPressed,
        onCallWithSim = viewModel::onCallWithSim,
        onContactSelected = viewModel::onContactSelected
    )
}

@Composable
fun DialerScreenContent(
    enteredNumber: String,
    searchResults: List<Contact>,
    availableSims: List<SimInfo>,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onLongBackspace: () -> Unit,
    onAddClick: () -> Unit,
    onOpenContactsSearch: () -> Unit,
    onSettingsClick: () -> Unit,
    onCallClick: () -> Unit,
    onCallWithSim: (Int) -> Unit,
    onContactSelected: (Contact) -> Unit
) {
    // Pre-calculate how many results to show (max 2)
    val displayResults = searchResults.take(2)
    val hasResults = displayResults.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // ===== TOP BAR - Title left, icons adapt to theme =====
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Dialer",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp)
            )

            Spacer(modifier = Modifier.weight(1f))

            IconButton(onClick = onAddClick) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Add contact",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onOpenContactsSearch) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = "Search contacts",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onSettingsClick) {
                Icon(
                    Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // ===== SEARCH RESULTS AREA - Fixed height, max 2 results =====
        if (hasResults) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                displayResults.forEach { contact ->
                    DialerSearchResultRow(
                        contact = contact,
                        onClick = { onContactSelected(contact) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        // ===== NUMBER + DELETE ROW =====
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = enteredNumber.ifEmpty { "" },
                fontSize = getDynamicFontSize(enteredNumber.length),
                color = if (enteredNumber.isEmpty()) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Visible,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(12.dp))

            DeleteButton(
                onClick = onBackspace,
                onLongClick = onLongBackspace
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // ===== DIAL PAD - Fixed grid, NO scrolling =====
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            // Row 1: 1, 2, 3
            DialPadRow(
                keys = dialKeysWithLetters.subList(0, 3),
                onDigit = onDigit
            )
            // Row 2: 4, 5, 6
            DialPadRow(
                keys = dialKeysWithLetters.subList(3, 6),
                onDigit = onDigit
            )
            // Row 3: 7, 8, 9
            DialPadRow(
                keys = dialKeysWithLetters.subList(6, 9),
                onDigit = onDigit
            )
            // Row 4: *, 0, #
            DialPadRow(
                keys = dialKeysWithLetters.subList(9, 12),
                onDigit = onDigit
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // ===== CALL BUTTON(S) =====
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (availableSims.size >= 2) {
                DialCallButton(
                    text = "Call SIM 1",
                    containerColor = AnswerGreen,
                    onClick = { onCallWithSim(0) },
                    modifier = Modifier.weight(1f)
                )
                DialCallButton(
                    text = "Call SIM 2",
                    containerColor = AnswerGreen,
                    onClick = { onCallWithSim(1) },
                    modifier = Modifier.weight(1f)
                )
            } else {
                DialCallButton(
                    text = "Call",
                    containerColor = AnswerGreen,
                    onClick = onCallClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun DialPadRow(
    keys: List<Pair<String, String>>,
    onDigit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        keys.forEach { (key, letters) ->
            if (key == "0") {
                DialPadButton(
                    label = key,
                    subLabel = letters,
                    onClick = { onDigit("0") },
                    onLongClick = { onDigit("+") }
                )
            } else {
                DialPadButton(
                    label = key,
                    subLabel = letters.ifEmpty { null },
                    onClick = { onDigit(key) },
                    onLongClick = null
                )
            }
        }
    }
}

@Composable
private fun DialerSearchResultRow(
    contact: Contact,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = tween(80),
        label = "resultScale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isPressed) {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = contact.phoneNumber,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DialPadButton(
    label: String,
    subLabel: String?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = tween(80),
        label = "dialScale"
    )

    val elevation by animateDpAsState(
        targetValue = if (isPressed) 1.dp else 6.dp,
        animationSpec = tween(80),
        label = "dialElevation"
    )

    Box(
        modifier = modifier
            .size(72.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(elevation, CircleShape)
            .clip(CircleShape)
            .background(
                if (isPressed) {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subLabel != null) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
private fun DeleteButton(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.85f else 1f,
        animationSpec = tween(80),
        label = "deleteScale"
    )

    Box(
        modifier = modifier
            .size(64.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(if (isPressed) 1.dp else 4.dp, CircleShape)
            .clip(CircleShape)
            .background(
                if (isPressed) {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "⌫",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DialCallButton(
    text: String,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = tween(80),
        label = "callScale"
    )

    val elevation by animateDpAsState(
        targetValue = if (isPressed) 2.dp else 8.dp,
        animationSpec = tween(80),
        label = "callElevation"
    )

    Box(
        modifier = modifier
            .height(72.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(elevation, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (isPressed) {
                    containerColor.copy(alpha = 0.8f)
                } else {
                    containerColor
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Call,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = Color.White
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

private fun getDynamicFontSize(length: Int): TextUnit {
    return when {
        length <= 7 -> 36.sp
        length <= 10 -> 32.sp
        length <= 13 -> 28.sp
        length <= 16 -> 24.sp
        length <= 20 -> 20.sp
        else -> 16.sp
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
fun DialerScreenContentPreview() {
    ElderlyDialerTheme {
        DialerScreenContent(
            enteredNumber = "+123456789",
            searchResults = emptyList(),
            availableSims = emptyList(),
            onDigit = {},
            onBackspace = {},
            onLongBackspace = {},
            onAddClick = {},
            onOpenContactsSearch = {},
            onSettingsClick = {},
            onCallClick = {},
            onCallWithSim = {},
            onContactSelected = {}
        )
    }
}