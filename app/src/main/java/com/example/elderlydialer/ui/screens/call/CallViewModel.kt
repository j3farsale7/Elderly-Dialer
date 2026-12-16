package com.example.elderlydialer.ui.screens.call

import android.telecom.CallAudioState
import android.telecom.VideoProfile
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.elderlydialer.data.stats.BlockListRepository
import com.example.elderlydialer.telecom.CallManager
import com.example.elderlydialer.telecom.CallUiState
import com.example.elderlydialer.telecom.TelecomBridge
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.example.elderlydialer.data.contacts.ContactsRepository

data class AudioRouteOption(
    val route: Int,
    val label: String
)

@HiltViewModel
class CallViewModel @Inject constructor(
    private val callManager: CallManager,
    private val telecomBridge: TelecomBridge,
    private val blockListRepository: BlockListRepository,
    private val contactsRepository: ContactsRepository
) : ViewModel() {

    val callUiState: StateFlow<CallUiState> = callManager.callUiState
    val availableRoutes: StateFlow<Int> = callManager.availableRoutes
    val currentRoute: StateFlow<Int> = callManager.currentRoute

    init {
        // Look up contact photo when call state changes
        viewModelScope.launch {
            callManager.callUiState.collect { state ->
                if (state.photoUri == null && !state.phoneNumber.isNullOrEmpty()) {
                    val contact = contactsRepository.findContactByNumber(state.phoneNumber)
                    if (contact?.photoUri != null) {
                        callManager.updatePhotoUri(contact.photoUri)
                    }
                }
            }
        }
    }
    fun answerCall() {
        callManager.activeCall.value?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun declineCall() {
        callManager.activeCall.value?.reject(false, null)
    }

    fun endCall() {
        callManager.activeCall.value?.disconnect()
    }

    fun toggleMute() {
        telecomBridge.setMuted(!callUiState.value.isMuted)
    }

    fun toggleSpeaker() {
        telecomBridge.setSpeakerEnabled(!callUiState.value.isSpeakerOn)
    }

    fun toggleHold() {
        val call = callManager.activeCall.value ?: return

        if (callUiState.value.isOnHold) {
            call.unhold()
        } else {
            call.hold()
        }
    }

    fun setAudioRoute(route: Int) {
        telecomBridge.setAudioRoute(route)
    }

    fun getAvailableRouteOptions(): List<AudioRouteOption> {
        val mask = availableRoutes.value
        val options = mutableListOf<AudioRouteOption>()

        if (mask and CallAudioState.ROUTE_EARPIECE != 0) {
            options.add(AudioRouteOption(CallAudioState.ROUTE_EARPIECE, "Earpiece"))
        }
        if (mask and CallAudioState.ROUTE_BLUETOOTH != 0) {
            options.add(AudioRouteOption(CallAudioState.ROUTE_BLUETOOTH, "Bluetooth"))
        }
        if (mask and CallAudioState.ROUTE_WIRED_HEADSET != 0) {
            options.add(AudioRouteOption(CallAudioState.ROUTE_WIRED_HEADSET, "Headset"))
        }
        if (mask and CallAudioState.ROUTE_SPEAKER != 0) {
            options.add(AudioRouteOption(CallAudioState.ROUTE_SPEAKER, "Speaker"))
        }

        return options
    }

    fun blockNumber() {
        val phoneNumber = callUiState.value.phoneNumber ?: return

        viewModelScope.launch {
            blockListRepository.blockNumber(phoneNumber)
            endCall()
        }
    }

    fun sendDtmfTone(digit: Char) {
        val call = callManager.activeCall.value ?: return

        viewModelScope.launch {
            try {
                call.playDtmfTone(digit)
                delay(180)
                call.stopDtmfTone()
            } catch (_: Exception) {
                // Ignore DTMF failures.
            }
        }
    }
}