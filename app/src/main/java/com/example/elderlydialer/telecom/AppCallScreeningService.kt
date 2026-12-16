package com.example.elderlydialer.telecom

import android.telecom.Call
import android.telecom.CallScreeningService
import com.example.elderlydialer.data.stats.BlockListRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AppCallScreeningService : CallScreeningService() {

    @Inject
    lateinit var blockListRepository: BlockListRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onScreenCall(callDetails: Call.Details) {
        val phoneNumber = callDetails.handle?.schemeSpecificPart ?: ""

        scope.launch {
            val isBlocked = blockListRepository.isBlocked(phoneNumber)

            val responseBuilder = CallResponse.Builder()

            if (isBlocked) {
                responseBuilder
                    .setRejectCall(true)
                    .setDisallowCall(true)
                    .setSkipCallLog(true)
                    .setSkipNotification(true)
                    .setSilenceCall(true)
            }

            respondToCall(callDetails, responseBuilder.build())
        }
    }
}