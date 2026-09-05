// app/src/main/java/com/example/elderlydialer/telecom/CallManager.kt
package com.example.elderlydialer.telecom

import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import com.example.elderlydialer.data.stats.CallStatsRepository
import com.example.elderlydialer.util.NotificationHelper
import com.example.elderlydialer.util.PhoneNumberNormalizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class CallUiState(
    val hasActiveCall: Boolean = false,
    val callState: Int = Call.STATE_DISCONNECTED,
    val callerName: String? = null,
    val phoneNumber: String? = null,
    val photoUri: String? = null,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isOnHold: Boolean = false
)

@Singleton
class CallManager @Inject constructor(
    private val callStatsRepository: CallStatsRepository,
    private val notificationHelper: NotificationHelper
) {
    private val _activeCall = MutableStateFlow<Call?>(null)
    val activeCall: StateFlow<Call?> = _activeCall.asStateFlow()

    private val _callUiState = MutableStateFlow(CallUiState())
    val callUiState: StateFlow<CallUiState> = _callUiState.asStateFlow()

    private val _availableRoutes = MutableStateFlow<Int>(0)
    val availableRoutes: StateFlow<Int> = _availableRoutes.asStateFlow()

    private val _currentRoute = MutableStateFlow(0)
    val currentRoute: StateFlow<Int> = _currentRoute.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var activeCallStartTime: Long = 0L
    private var wasCallActive: Boolean = false
    private var currentCallDirection: Int = 0

    // Missed call tracking
    private var wasRinging = false
    private var wasAnswered = false
    private val missedCallCounts = mutableMapOf<String, Int>()

    fun addCall(call: Call) {
        _activeCall.value = call
        wasCallActive = false
        activeCallStartTime = 0L
        currentCallDirection = 0
        wasRinging = false
        wasAnswered = false
        updateUiState(call)
    }

    fun removeCall(call: Call) {
        if (_activeCall.value == call) {
            _activeCall.value = null
            _callUiState.value = CallUiState()
            notificationHelper.clearOngoingCallNotification()
        }
    }

    fun updateUiState(call: Call) {
        try {
            val details = call.details ?: return
            val callState = call.state

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                currentCallDirection = details.callDirection
            }

            if (callState == Call.STATE_RINGING) {
                wasRinging = true
            }

            if (callState == Call.STATE_ACTIVE) {
                wasAnswered = true
                if (activeCallStartTime == 0L) {
                    activeCallStartTime = System.currentTimeMillis()
                }
                wasCallActive = true
            }

            val callerName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                details.contactDisplayName?.toString()
            } else {
                @Suppress("DEPRECATION")
                details.callerDisplayName?.toString()
            }

            val photoUri = if (Build.VERSION.SDK_INT >= 34) {
                details.contactPhotoUri?.toString()
            } else {
                null
            }

            val phoneNumberUi = details.handle?.schemeSpecificPart

            // Show ongoing call notification
            if (callState == Call.STATE_ACTIVE || callState == Call.STATE_DIALING || callState == Call.STATE_CONNECTING) {
                notificationHelper.showOngoingCallNotification(callerName, phoneNumberUi, photoUri)
            }

            // Handle disconnect
            if (callState == Call.STATE_DISCONNECTED) {
                notificationHelper.clearOngoingCallNotification()

                if (wasRinging && !wasAnswered) {
                    val canonical = PhoneNumberNormalizer.canonical(phoneNumberUi)
                    val currentCount = (missedCallCounts[canonical] ?: 0) + 1
                    missedCallCounts[canonical] = currentCount

                    val stableId = PhoneNumberNormalizer.stableId(phoneNumberUi)
                    notificationHelper.showMissedCallNotification(
                        callerName = callerName,
                        phoneNumber = phoneNumberUi ?: "Unknown",
                        photoUri = photoUri,
                        count = currentCount,
                        notificationId = stableId
                    )
                }

                wasRinging = false
                wasAnswered = false

                val durationSeconds = if (activeCallStartTime > 0L) {
                    (System.currentTimeMillis() - activeCallStartTime) / 1000
                } else {
                    0L
                }

                val phoneNumber = details.handle?.schemeSpecificPart ?: ""
                val callType = when {
                    currentCallDirection == Call.Details.DIRECTION_OUTGOING -> 2
                    currentCallDirection == Call.Details.DIRECTION_INCOMING && wasCallActive -> 1
                    currentCallDirection == Call.Details.DIRECTION_INCOMING && !wasCallActive -> 3
                    else -> 0
                }

                if (phoneNumber.isNotEmpty()) {
                    scope.launch {
                        callStatsRepository.recordCall(
                            phoneNumber = phoneNumber,
                            contactId = null,
                            durationSeconds = durationSeconds,
                            callType = callType
                        )
                    }
                }

                activeCallStartTime = 0L
                wasCallActive = false
                currentCallDirection = 0
            }

            _callUiState.value = _callUiState.value.copy(
                hasActiveCall = true,
                callState = callState,
                callerName = callerName,
                phoneNumber = phoneNumberUi,
                photoUri = photoUri,
                isOnHold = callState == Call.STATE_HOLDING
            )
        } catch (_: Exception) {
            // Ignore errors during call state updates.
        }
    }

    fun updateAudioState(muted: Boolean, route: Int, supportedRoutes: Int) {
        _callUiState.value = _callUiState.value.copy(
            isMuted = muted,
            isSpeakerOn = route == CallAudioState.ROUTE_SPEAKER
        )
        _availableRoutes.value = supportedRoutes
        _currentRoute.value = route
    }

    fun updatePhotoUri(photoUri: String) {
        _callUiState.value = _callUiState.value.copy(photoUri = photoUri)
    }

    fun clearMissedCallCount() {
        missedCallCounts.clear()
    }
}