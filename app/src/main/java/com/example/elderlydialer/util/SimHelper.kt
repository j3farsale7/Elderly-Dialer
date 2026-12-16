package com.example.elderlydialer.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class SimInfo(
    val handle: PhoneAccountHandle,
    val label: String,
    val slotIndex: Int
)

@Singleton
class SimHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun getAvailableSims(): List<SimInfo> {
        return try {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_PHONE_STATE
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasPermission) return emptyList()

            val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            val phoneAccounts = telecomManager.callCapablePhoneAccounts

            if (phoneAccounts.size <= 1) return emptyList()

            phoneAccounts.mapIndexed { index, handle ->
                val label = "SIM ${index + 1}"
                SimInfo(
                    handle = handle,
                    label = label,
                    slotIndex = index
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun hasMultipleSims(): Boolean {
        return getAvailableSims().size > 1
    }
}