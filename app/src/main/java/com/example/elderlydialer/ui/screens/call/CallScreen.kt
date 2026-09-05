package com.example.elderlydialer.ui.screens.call

import android.telecom.Call
import android.telecom.CallAudioState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.elderlydialer.telecom.CallUiState
import com.example.elderlydialer.ui.theme.AnswerGreen
import com.example.elderlydialer.ui.theme.DeclineRed
import com.example.elderlydialer.ui.theme.ElderlyDialerTheme

private val dtmfKeys = listOf(
    '1', '2', '3',
    '4', '5', '6',
    '7', '8', '9',
    '*', '0', '#'
)

@Composable
fun CallScreen(
    viewModel: CallViewModel = hiltViewModel()
) {
    val uiState by viewModel.callUiState.collectAsState()
    val currentRoute by viewModel.currentRoute.collectAsState()

    val routeOptions = viewModel.getAvailableRouteOptions()

    CallScreenContent(
        uiState = uiState,
        currentRoute = currentRoute,
        onAnswer = viewModel::answerCall,
        onDecline = viewModel::declineCall,
        onEndCall = viewModel::endCall,
        onToggleMute = viewModel::toggleMute,
        onToggleSpeaker = viewModel::toggleSpeaker,
        onToggleHold = viewModel::toggleHold,
        onDtmfDigit = viewModel::sendDtmfTone,
        onBlockNumber = viewModel::blockNumber,
        onCycleAudioRoute = {
            if (routeOptions.isNotEmpty()) {
                val currentIndex = routeOptions.indexOfFirst { it.route == currentRoute }
                val nextIndex = (currentIndex + 1) % routeOptions.size
                viewModel.setAudioRoute(routeOptions[nextIndex].route)
            }
        }
    )
}

@Composable
fun CallScreenContent(
    uiState: CallUiState,
    currentRoute: Int,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onEndCall: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleHold: () -> Unit,
    onDtmfDigit: (Char) -> Unit,
    onBlockNumber: () -> Unit,
    onCycleAudioRoute: () -> Unit
) {
    var showKeypad by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // ===== CALLER PHOTO AREA - 40% of screen =====
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.40f)
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
                .clip(RoundedCornerShape(24.dp))
                .shadow(12.dp, RoundedCornerShape(24.dp))
        ) {
            // Photo or placeholder
            if (uiState.photoUri != null) {
                AsyncImage(
                    model = uiState.photoUri,
                    contentDescription = "Caller photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(80.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.4f)
                    )
                }
            }

            // Name overlay at bottom (ContactCard style)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.75f)
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column {
                    Text(
                        text = uiState.callerName ?: "Unknown",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!uiState.phoneNumber.isNullOrEmpty()) {
                        Text(
                            text = uiState.phoneNumber ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // ===== CALL STATUS =====
        Text(
            text = getCallStatusText(uiState.callState),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )

        // ===== MIDDLE AREA - Controls & Keypad =====
        Column(
            modifier = Modifier
                .weight(0.60f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (uiState.callState == Call.STATE_RINGING) {
                // Incoming call - Answer/Decline
                Spacer(modifier = Modifier.weight(1f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Decline button
                    RoundCallButton(
                        icon = Icons.Default.Close,
                        label = "Decline",
                        backgroundColor = DeclineRed,
                        onClick = onDecline
                    )

                    Spacer(modifier = Modifier.width(48.dp))

                    // Answer button
                    RoundCallButton(
                        icon = Icons.Default.Call,
                        label = "Answer",
                        backgroundColor = AnswerGreen,
                        onClick = onAnswer
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))
            } else {
                // Active/Dialing/Holding call

                // Control buttons row
                if (uiState.callState == Call.STATE_ACTIVE || uiState.callState == Call.STATE_HOLDING) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        InCallControlButton(
                            icon = Icons.Default.Close,
                            label = if (uiState.isMuted) "Unmute" else "Mute",
                            isActive = uiState.isMuted,
                            onClick = onToggleMute
                        )

                        InCallControlButton(
                            icon = if (uiState.isOnHold) Icons.Default.PlayArrow else Icons.Default.Lock,
                            label = if (uiState.isOnHold) "Resume" else "Hold",
                            isActive = uiState.isOnHold,
                            onClick = onToggleHold
                        )

                        InCallControlButton(
                            icon = Icons.Default.KeyboardArrowUp,
                            label = "Speaker",
                            isActive = uiState.isSpeakerOn,
                            onClick = onToggleSpeaker
                        )

                        InCallControlButton(
                            icon = Icons.Default.Star,
                            label = if (showKeypad) "Hide" else "Keypad",
                            isActive = showKeypad,
                            onClick = { showKeypad = !showKeypad }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Keypad area
                if (showKeypad && (uiState.callState == Call.STATE_ACTIVE || uiState.callState == Call.STATE_HOLDING)) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        // Row 1
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            DtmfKey('1', onDtmfDigit); DtmfKey('2', onDtmfDigit); DtmfKey('3', onDtmfDigit)
                        }
                        // Row 2
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            DtmfKey('4', onDtmfDigit); DtmfKey('5', onDtmfDigit); DtmfKey('6', onDtmfDigit)
                        }
                        // Row 3
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            DtmfKey('7', onDtmfDigit); DtmfKey('8', onDtmfDigit); DtmfKey('9', onDtmfDigit)
                        }
                        // Row 4
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            DtmfKey('*', onDtmfDigit); DtmfKey('0', onDtmfDigit); DtmfKey('#', onDtmfDigit)
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                // ===== END CALL BUTTON - ALWAYS VISIBLE =====
                Spacer(modifier = Modifier.height(8.dp))

                RoundCallButton(
                    icon = Icons.Default.Close,
                    label = "End Call",
                    backgroundColor = DeclineRed,
                    onClick = onEndCall
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

// ===== ROUND CALL BUTTON (Answer / Decline / End) =====
@Composable
private fun RoundCallButton(
    icon: ImageVector,
    label: String,
    backgroundColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = tween(80),
        label = "roundBtnScale"
    )

    val elevation by animateDpAsState(
        targetValue = if (isPressed) 2.dp else 10.dp,
        animationSpec = tween(80),
        label = "roundBtnElevation"
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .shadow(elevation, CircleShape)
                .clip(CircleShape)
                .background(
                    if (isPressed) backgroundColor.copy(alpha = 0.8f) else backgroundColor
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(32.dp),
                tint = Color.White
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

// ===== IN-CALL CONTROL BUTTON (Mute, Hold, Speaker, Keypad) =====
@Composable
private fun InCallControlButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = tween(80),
        label = "ctrlScale"
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .shadow(if (isPressed) 1.dp else 4.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    if (isActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(24.dp),
                tint = if (isActive) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ===== DTMF KEY =====
@Composable
private fun DtmfKey(
    digit: Char,
    onDtmfDigit: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = tween(80),
        label = "dtmfScale"
    )

    Box(
        modifier = modifier
            .size(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(
                if (isPressed) {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onDtmfDigit(digit) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = digit.toString(),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun getCallStatusText(state: Int): String {
    return when (state) {
        Call.STATE_RINGING -> "Incoming call..."
        Call.STATE_DIALING, Call.STATE_CONNECTING -> "Calling..."
        Call.STATE_ACTIVE -> "Active"
        Call.STATE_HOLDING -> "On hold"
        Call.STATE_DISCONNECTING -> "Disconnecting..."
        Call.STATE_DISCONNECTED -> "Disconnected"
        else -> ""
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
fun CallScreenRingingPreview() {
    ElderlyDialerTheme {
        CallScreenContent(
            uiState = CallUiState(
                hasActiveCall = true,
                callState = Call.STATE_RINGING,
                callerName = "John Doe",
                phoneNumber = "+123456789"
            ),
            currentRoute = 0,
            onAnswer = {},
            onDecline = {},
            onEndCall = {},
            onToggleMute = {},
            onToggleSpeaker = {},
            onToggleHold = {},
            onDtmfDigit = {},
            onBlockNumber = {},
            onCycleAudioRoute = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
fun CallScreenActivePreview() {
    ElderlyDialerTheme {
        CallScreenContent(
            uiState = CallUiState(
                hasActiveCall = true,
                callState = Call.STATE_ACTIVE,
                callerName = "John Doe",
                phoneNumber = "+123456789",
                isMuted = false,
                isSpeakerOn = false,
                isOnHold = false
            ),
            currentRoute = 0,
            onAnswer = {},
            onDecline = {},
            onEndCall = {},
            onToggleMute = {},
            onToggleSpeaker = {},
            onToggleHold = {},
            onDtmfDigit = {},
            onBlockNumber = {},
            onCycleAudioRoute = {}
        )
    }
}