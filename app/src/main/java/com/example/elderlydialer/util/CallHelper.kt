package com.example.elderlydialer.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CallHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun placeCall(number: String, simHandle: PhoneAccountHandle? = null): Boolean {
        val trimmedNumber = number.trim()

        if (trimmedNumber.isEmpty()) {
            return false
        }

        val telUri = Uri.fromParts("tel", trimmedNumber, null)

        val hasCallPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasCallPermission) {
            return openSystemDialer(telUri)
        }

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                val extras = Bundle()

                if (simHandle != null) {
                    extras.putParcelable(
                        TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE,
                        simHandle
                    )
                }

                telecomManager.placeCall(telUri, extras)
                true
            } else {
                placeCallViaIntent(telUri)
            }
        } catch (e: SecurityException) {
            openSystemDialer(telUri)
        } catch (e: Exception) {
            placeCallViaIntent(telUri)
        }
    }

    private fun placeCallViaIntent(telUri: Uri): Boolean {
        return try {
            val callIntent = Intent(Intent.ACTION_CALL, telUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(callIntent)
            true
        } catch (_: Exception) {
            openSystemDialer(telUri)
        }
    }

    private fun openSystemDialer(telUri: Uri): Boolean {
        return try {
            val dialIntent = Intent(Intent.ACTION_DIAL, telUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(dialIntent)
            true
        } catch (_: Exception) {
            false
        }
    }
}