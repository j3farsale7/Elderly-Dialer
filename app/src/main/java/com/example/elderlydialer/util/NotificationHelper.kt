// app/src/main/java/com/example/elderlydialer/util/NotificationHelper.kt
package com.example.elderlydialer.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.example.elderlydialer.MainActivity
import com.example.elderlydialer.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val ongoingChannelId = "ongoing_call_channel"
    private val missedChannelId = "missed_calls_channel"
    private val ongoingNotificationId = 2001

    private fun createChannels() {
        val notificationManager = context.getSystemService(NotificationManager::class.java)

        val ongoingChannel = NotificationChannel(
            ongoingChannelId,
            "Ongoing Calls",
            NotificationManager.IMPORTANCE_HIGH // Top Priority
        ).apply {
            description = "Shows when a call is active"
            setShowBadge(false)
            setSound(null, null) // Silent but high priority visually
            enableVibration(false)
        }

        val missedChannel = NotificationChannel(
            missedChannelId,
            "Missed Calls",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Shows missed calls"
            setShowBadge(true)
        }

        notificationManager.createNotificationChannels(listOf(ongoingChannel, missedChannel))
    }

    fun showOngoingCallNotification(callerName: String?, phoneNumber: String?, photoUri: String?) {
        createChannels()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("NAVIGATE_TO_CALL", true) // Deep link to Call Screen
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = callerName ?: phoneNumber ?: "Unknown"
        val photo = loadBitmapFromUri(photoUri)

        val builder = NotificationCompat.Builder(context, ongoingChannelId)
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.ongoing_call))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH) // Top Priority
            .setContentIntent(pendingIntent)
            .setCategory(NotificationCompat.CATEGORY_CALL)

        if (photo != null) {
            builder.setLargeIcon(photo)
        }

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(ongoingNotificationId, builder.build())
    }

    fun clearOngoingCallNotification() {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(ongoingNotificationId)
    }

    fun showMissedCallNotification(
        callerName: String?,
        phoneNumber: String,
        photoUri: String?,
        notificationId: Int
    ) {
        createChannels()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, notificationId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = callerName ?: phoneNumber
        val text = context.getString(R.string.missed_call)
        val photo = loadBitmapFromUri(photoUri)

        val builder = NotificationCompat.Builder(context, missedChannelId)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)

        if (photo != null) {
            builder.setLargeIcon(photo)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(photo)
                    .bigLargeIcon(null as Bitmap?) // Hides small icon when expanded
            )
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(text))
        }

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(notificationId, builder.build())
    }

    fun clearMissedCallNotification(notificationId: Int) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(notificationId)
    }

    private fun loadBitmapFromUri(uriString: String?): Bitmap? {
        if (uriString.isNullOrEmpty()) return null
        return try {
            val uri = Uri.parse(uriString)
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                BitmapFactory.decodeStream(inputStream)
            }
        } catch (_: Exception) {
            null
        }
    }
}