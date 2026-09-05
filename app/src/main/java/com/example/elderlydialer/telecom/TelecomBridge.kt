package com.example.elderlydialer.telecom

import android.telecom.CallAudioState
import android.telecom.InCallService
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TelecomBridge @Inject constructor() {

    private var service: InCallService? = null

    fun bind(service: InCallService) {
        this.service = service
    }

    fun unbind(service: InCallService) {
        if (this.service === service) {
            this.service = null
        }
    }

    fun setMuted(muted: Boolean) {
        try {
            service?.setMuted(muted)
        } catch (_: Exception) {
            // Ignore control failures.
        }
    }

    fun setAudioRoute(route: Int) {
        try {
            service?.setAudioRoute(route)
        } catch (_: Exception) {
            // Ignore control failures.
        }
    }

    fun setSpeakerEnabled(enabled: Boolean) {
        val route = if (enabled) {
            CallAudioState.ROUTE_SPEAKER
        } else {
            CallAudioState.ROUTE_EARPIECE
        }
        setAudioRoute(route)
    }
}