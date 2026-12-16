package com.example.elderlydialer.util

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.telecom.TelecomManager
import android.widget.Toast

object RoleHelper {

    fun isDefaultDialer(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
                roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun openDialerSwitchScreen(context: Context) {
        // 1. Try opening the Default Apps screen directly.
        if (startSafely(
                context,
                Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
            )
        ) {
            toast(context, "Open Phone app, then select ElderlyDialer.")
            return
        }

        // 2. Try the official RoleManager prompt.
        if (tryRoleManager(context)) {
            return
        }

        // 3. Try the Telecom default dialer changer.
        if (tryTelecomDialerChanger(context)) {
            return
        }

        // 4. Fallback to the normal Settings app.
        if (startSafely(context, Intent(Settings.ACTION_SETTINGS))) {
            toast(context, "Go to Apps → Default apps → Phone app, then select ElderlyDialer.")
            return
        }

        toast(context, "Could not open settings.")
    }

    private fun tryRoleManager(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
                val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)

                if (startSafely(context, intent)) {
                    toast(context, "Please select ElderlyDialer as the default Phone app.")
                    true
                } else {
                    false
                }
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun tryTelecomDialerChanger(context: Context): Boolean {
        return try {
            val intent = Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                putExtra(
                    TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME,
                    context.packageName
                )
            }

            if (startSafely(context, intent)) {
                toast(context, "Please select ElderlyDialer as the default Phone app.")
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun startSafely(context: Context, intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun toast(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }
}