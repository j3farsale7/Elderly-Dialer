package com.example.elderlydialer.ui.screens.call

import android.content.Context
import android.os.PowerManager
import android.telecom.Call
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.elderlydialer.R
import com.example.elderlydialer.telecom.CallUiState
import com.example.elderlydialer.ui.components.AutoSizeText
import com.example.elderlydialer.ui.components.BigButton
import com.example.elderlydialer.ui.components.ContactAvatar
import com.example.elderlydialer.ui.components.Spacing
import com.example.elderlydialer.ui.components.pressScale
import com.example.elderlydialer.ui.components.toFixedSp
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

    // Proximity Sensor Logic
    val context = LocalContext.current
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    var wakeLock by remember { mutableStateOf<PowerManager.WakeLock?>(null) }

    DisposableEffect(uiState.callState, uiState.isSpeakerOn) {
        val isActive = uiState.callState == Call.STATE_ACTIVE ||
                uiState.callState == Call.STATE_DIALING ||
                uiState.callState == Call.STATE_CONNECTING
        val shouldLock = isActive && !uiState.isSpeakerOn

        if (shouldLock) {
            if (wakeLock == null) {
                wakeLock = powerManager.newWakeLock(
                    PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK,
                    "ElderlyDialer:Proximity"
                )
                wakeLock?.acquire()
            }
        } else {
            wakeLock?.let {
                if (it.isHeld) it.release()
            }
            wakeLock = null
        }

        onDispose {
            wakeLock?.let {
                if (it.isHeld) it.release()
            }
        }
    }

    // Show controls during dialing, connecting, active, and holding
    val showControls = uiState.callState == Call.STATE_ACTIVE ||
            uiState.callState == Call.STATE_HOLDING ||
            uiState.callState == Call.STATE_DIALING ||
            uiState.callState == Call.STATE_CONNECTING

    // Hold only works during active call
    val showHold = uiState.callState == Call.STATE_ACTIVE || uiState.callState == Call.STATE_HOLDING
    val isRinging = uiState.callState == Call.STATE_RINGING

    var dtmfTyped by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = Spacing.l)
    ) {
        // ===== CALLER: the photo is the biggest thing on screen =====
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (showKeypad && showControls) 0.26f else 0.46f)
                .padding(top = Spacing.l)
                .shadow(10.dp, MaterialTheme.shapes.large)
                .clip(MaterialTheme.shapes.large)
        ) {
            ContactAvatar(
                name = uiState.callerName ?: uiState.phoneNumber,
                photoUri = uiState.photoUri,
                shape = RectangleShape,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(CallerScrim)
                    .padding(horizontal = Spacing.l, vertical = Spacing.m)
            ) {
                AutoSizeText(
                    text = uiState.callerName ?: uiState.phoneNumber ?: stringResource(R.string.unknown_caller),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!uiState.phoneNumber.isNullOrEmpty() && uiState.callerName != null) {
                    Text(
                        text = uiState.phoneNumber ?: "",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // ===== STATUS =====
        CallStatusPill(
            text = getCallStatusText(uiState.callState),
            ringing = isRinging,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(vertical = Spacing.m)
        )

        if (isRinging) {
            // ===== INCOMING: two huge buttons, red left / green right =====
            Spacer(Modifier.weight(0.25f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.l)
            ) {
                BigRoundCallButton(
                    icon = Icons.Default.CallEnd,
                    label = stringResource(R.string.decline),
                    color = DeclineRed,
                    onClick = onDecline,
                    modifier = Modifier.weight(1f)
                )
                BigRoundCallButton(
                    icon = Icons.Default.Call,
                    label = stringResource(R.string.answer),
                    color = AnswerGreen,
                    onClick = onAnswer,
                    pulse = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.weight(0.29f))
        } else {
            if (showControls) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s)
                ) {
                    InCallControlButton(
                        icon = if (uiState.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        label = stringResource(if (uiState.isMuted) R.string.unmute else R.string.mute),
                        isActive = uiState.isMuted,
                        onClick = onToggleMute,
                        modifier = Modifier.weight(1f)
                    )
                    if (showHold) {
                        InCallControlButton(
                            icon = if (uiState.isOnHold) Icons.Default.PlayArrow else Icons.Default.Pause,
                            label = stringResource(if (uiState.isOnHold) R.string.resume else R.string.hold),
                            isActive = uiState.isOnHold,
                            onClick = onToggleHold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    InCallControlButton(
                        icon = if (uiState.isSpeakerOn) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        label = stringResource(R.string.speaker),
                        isActive = uiState.isSpeakerOn,
                        onClick = onToggleSpeaker,
                        modifier = Modifier.weight(1f)
                    )
                    InCallControlButton(
                        icon = Icons.Default.Dialpad,
                        label = stringResource(if (showKeypad) R.string.hide else R.string.keypad),
                        isActive = showKeypad,
                        onClick = { showKeypad = !showKeypad },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ===== KEYPAD: fills exactly the space left, keys never overflow =====
            if (showKeypad && showControls) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxWidth()
                            .padding(top = Spacing.s),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AutoSizeText(
                            text = dtmfTyped.takeLast(20),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                        )
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            val gap = 10.dp
                            val keySize = min(
                                (maxWidth - gap * 2) / 3,
                                (maxHeight - gap * 3) / 4
                            ).coerceIn(36.dp, 84.dp)

                            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                                for (row in dtmfKeys.chunked(3)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                                        row.forEach { digit ->
                                            DtmfKey(
                                                digit = digit,
                                                size = keySize,
                                                onDtmfDigit = {
                                                    dtmfTyped += it
                                                    onDtmfDigit(it)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(0.54f))
            }

            // ===== END CALL — always visible, always the same place =====
            BigButton(
                text = stringResource(R.string.end_call),
                icon = Icons.Default.CallEnd,
                onClick = onEndCall,
                containerColor = DeclineRed,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.padding(top = Spacing.m, bottom = Spacing.xl)
            )
        }
    }
}

private val CallerScrim = Brush.verticalGradient(
    listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
)

@Composable
private fun CallStatusPill(text: String, ringing: Boolean, modifier: Modifier = Modifier) {
    if (text.isEmpty()) {
        Spacer(modifier.height(40.dp))
        return
    }
    val alpha = if (ringing) {
        val transition = rememberInfiniteTransition(label = "ringPulse")
        val a by transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
            label = "ringAlpha"
        )
        a
    } else {
        1f
    }
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .graphicsLayer { this.alpha = alpha }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = Spacing.l, vertical = Spacing.s)
    )
}

/** Answer / decline. The circle scales with the available width; label fits underneath. */
@Composable
private fun BigRoundCallButton(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pulse: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pulseScale = if (pulse) {
        val transition = rememberInfiniteTransition(label = "answerPulse")
        val s by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
            label = "answerScale"
        )
        s
    } else {
        1f
    }

    Column(
        modifier = modifier
            .pressScale(interactionSource, 0.9f)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .widthIn(max = 120.dp)
                .aspectRatio(1f)
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                }
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.fillMaxSize(0.45f))
        }
        Spacer(Modifier.height(Spacing.s))
        AutoSizeText(
            text = label,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** One of the equal-width controls (mute / hold / speaker / keypad). */
@Composable
private fun InCallControlButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .pressScale(interactionSource, 0.9f)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .widthIn(max = 76.dp)
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(
                    if (isActive) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.fillMaxSize(0.45f),
                tint = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(Spacing.xs))
        AutoSizeText(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun DtmfKey(
    digit: Char,
    size: Dp,
    onDtmfDigit: (Char) -> Unit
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
                else MaterialTheme.colorScheme.surfaceVariant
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
            fontSize = (size * 0.42f).toFixedSp(),
            lineHeight = (size * 0.46f).toFixedSp(),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun getCallStatusText(state: Int): String {
    val res = when (state) {
        Call.STATE_RINGING -> R.string.incoming_call
        Call.STATE_DIALING, Call.STATE_CONNECTING -> R.string.calling
        Call.STATE_ACTIVE -> R.string.active
        Call.STATE_HOLDING -> R.string.on_hold
        Call.STATE_DISCONNECTING -> R.string.disconnecting
        Call.STATE_DISCONNECTED -> R.string.disconnected
        else -> return ""
    }
    return stringResource(res)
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