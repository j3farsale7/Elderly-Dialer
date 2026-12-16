package com.example.elderlydialer.telecom

import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.example.elderlydialer.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class AppInCallService : InCallService() {

    @Inject
    lateinit var callManager: CallManager

    @Inject
    lateinit var telecomBridge: TelecomBridge

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call?, state: Int) {
            super.onStateChanged(call, state)
            call?.let {
                callManager.updateUiState(it)

                // When a call starts ringing or connecting, bring the app to foreground
                if (state == Call.STATE_RINGING || state == Call.STATE_DIALING) {
                    launchMainActivity()
                }
            }
        }

        override fun onDetailsChanged(call: Call?, details: Call.Details?) {
            super.onDetailsChanged(call, details)
            call?.let { callManager.updateUiState(it) }
        }
    }

    override fun onCreate() {
        super.onCreate()
        telecomBridge.bind(this)
    }

    override fun onDestroy() {
        telecomBridge.unbind(this)
        super.onDestroy()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        callManager.addCall(call)
        call.registerCallback(callback)

        // Always launch the activity full-screen when a call is added
        launchMainActivity()
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(callback)
        callManager.removeCall(call)
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)

        audioState?.let {
            callManager.updateAudioState(
                muted = it.isMuted,
                route = it.route,
                supportedRoutes = it.supportedRouteMask
            )
        }
    }

    private fun launchMainActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }
        startActivity(intent)
    }
}