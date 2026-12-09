@file:OptIn(ExperimentalFoundationApi::class)

package com.example.elderlydialer.ui.screens.dialer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.elderlydialer.R
import com.example.elderlydialer.domain.models.Contact
import com.example.elderlydialer.ui.components.AutoSizeText
import com.example.elderlydialer.ui.components.BigButton
import com.example.elderlydialer.ui.components.CircleActionButton
import com.example.elderlydialer.ui.components.ContactAvatar
import com.example.elderlydialer.ui.components.Spacing
import com.example.elderlydialer.ui.components.pressScale
import com.example.elderlydialer.ui.components.toFixedSp
import com.example.elderlydialer.ui.theme.AnswerGreen
import com.example.elderlydialer.ui.theme.ElderlyDialerTheme
import com.example.elderlydialer.ui.theme.Sim1Color
import com.example.elderlydialer.ui.theme.Sim2Color
import com.example.elderlydialer.util.SimInfo

private val dialKeysWithLetters = listOf(
    "1" to "", "2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ", "*" to "", "0" to "+", "#" to ""
)

@Composable
fun DialerScreen(
    onAddClick: (String) -> Unit,
    onOpenContactsSearch: () -> Unit,
    onSettingsClick: () -> Unit,
    viewModel: DialerViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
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
        onContactSelected = viewModel::onContactSelected,
        modifier = modifier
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
    onContactSelected: (Contact) -> Unit,
    modifier: Modifier = Modifier
) {
    val displayResults = searchResults.take(2)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // ===== TOP BAR =====
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.l, vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CircleActionButton(
                icon = Icons.Default.Search,
                contentDescription = stringResource(R.string.search),
                onClick = onOpenContactsSearch
            )
            CircleActionButton(
                icon = Icons.Default.Settings,
                contentDescription = stringResource(R.string.settings),
                onClick = onSettingsClick,
                size = 52.dp,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
            CircleActionButton(
                icon = Icons.Default.PersonAdd,
                contentDescription = stringResource(R.string.add_contact),
                onClick = onAddClick
            )
        }

        // ===== MATCHING CONTACTS (fixed height so the keypad never jumps) =====
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.s)
        ) {
            displayResults.forEach { contact ->
                DialerSearchResultRow(contact = contact, onClick = { onContactSelected(contact) })
            }
        }

        // ===== NUMBER + DELETE =====
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .padding(horizontal = Spacing.xl),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Phone numbers are always left-to-right, even in Arabic.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                AutoSizeText(
                    text = enteredNumber,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 40.dp.toFixedSp(),
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    minFontSize = 18.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.size(Spacing.m))
            BackspaceButton(
                visible = enteredNumber.isNotEmpty(),
                onClick = onBackspace,
                onLongClick = onLongBackspace
            )
        }

        // ===== DIAL PAD: keys sized from the space actually available =====
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.xl, vertical = Spacing.s),
                contentAlignment = Alignment.Center
            ) {
                val gap = 14.dp
                val keySize: Dp = min(
                    (maxWidth - gap * 2) / 3,
                    (maxHeight - gap * 3) / 4
                ).coerceAtMost(96.dp)

                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    for (rowKeys in dialKeysWithLetters.chunked(3)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            rowKeys.forEach { (key, letters) ->
                                DialPadButton(
                                    label = key,
                                    subLabel = letters.ifEmpty { null },
                                    size = keySize,
                                    onClick = { onDigit(key) },
                                    onLongClick = if (key == "0") ({ onDigit("+") }) else null
                                )
                            }
                        }
                    }
                }
            }
        }

        // ===== CALL BUTTON(S) =====
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xl, vertical = Spacing.l),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m)
        ) {
            if (availableSims.size >= 2) {
                SimCallButton(simIndex = 1, simColor = Sim1Color, onClick = { onCallWithSim(0) }, modifier = Modifier.weight(1f))
                SimCallButton(simIndex = 2, simColor = Sim2Color, onClick = { onCallWithSim(1) }, modifier = Modifier.weight(1f))
            } else {
                BigButton(
                    text = stringResource(R.string.call),
                    icon = Icons.Default.Call,
                    onClick = onCallClick,
                    containerColor = AnswerGreen,
                    contentColor = Color.White,
                    shape = CircleShape
                )
            }
        }
    }
}

@Composable
private fun SimCallButton(simIndex: Int, simColor: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .heightIn(min = 76.dp)
            .pressScale(interactionSource, 0.95f)
            .clip(CircleShape)
            .background(AnswerGreen)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = Spacing.m),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
        Spacer(Modifier.size(Spacing.s))
        // The SIM number sits in a coloured circle: works without reading.
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(simColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = simIndex.toString(),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 22.dp.toFixedSp()
            )
        }
    }
}

@Composable
private fun DialerSearchResultRow(contact: Contact, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .pressScale(interactionSource, 0.97f)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ContactAvatar(
            name = contact.name,
            photoUri = contact.photoUri,
            shape = MaterialTheme.shapes.extraSmall,
            modifier = Modifier.size(52.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            AutoSizeText(
                text = contact.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )
            AutoSizeText(
                text = contact.phoneNumber,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Icon(Icons.Default.Call, contentDescription = null, tint = AnswerGreen, modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun DialPadButton(
    label: String,
    subLabel: String?,
    size: Dp,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = Modifier
            .size(size)
            .pressScale(interactionSource, 0.9f)
            .clip(CircleShape)
            .background(
                if (isPressed) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // Sizes are fractions of the key, NOT system-font based: they can never overflow it.
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                fontSize = (size * 0.42f).toFixedSp(),
                lineHeight = (size * 0.46f).toFixedSp(),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (subLabel != null) {
                Text(
                    text = subLabel,
                    fontSize = (size * 0.13f).toFixedSp(),
                    lineHeight = (size * 0.15f).toFixedSp(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun BackspaceButton(visible: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(64.dp)
            .pressScale(interactionSource, 0.88f)
            .clip(CircleShape)
            .background(if (visible) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = visible,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (visible) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Backspace,
                contentDescription = "Delete",
                modifier = Modifier.size(30.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
fun DialerScreenContentPreview() {
    ElderlyDialerTheme {
        DialerScreenContent(
            enteredNumber = "+123456789", searchResults = emptyList(), availableSims = emptyList(),
            onDigit = {}, onBackspace = {}, onLongBackspace = {}, onAddClick = {}, onOpenContactsSearch = {},
            onSettingsClick = {}, onCallClick = {}, onCallWithSim = {}, onContactSelected = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 320, heightDp = 560, fontScale = 1.5f)
@Composable
fun DialerScreenSmallBigFontPreview() {
    ElderlyDialerTheme {
        DialerScreenContent(
            enteredNumber = "0991234567", searchResults = emptyList(), availableSims = emptyList(),
            onDigit = {}, onBackspace = {}, onLongBackspace = {}, onAddClick = {}, onOpenContactsSearch = {},
            onSettingsClick = {}, onCallClick = {}, onCallWithSim = {}, onContactSelected = {}
        )
    }
}
