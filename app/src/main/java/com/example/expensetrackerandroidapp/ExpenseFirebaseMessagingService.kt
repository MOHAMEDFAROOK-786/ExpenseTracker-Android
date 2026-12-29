
package com.example.expensetrackerandroidapp

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

import com.example.expensetrackerandroidapp.data.remote.FcmTokenRepository
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ExpenseFirebaseMessagingService : FirebaseMessagingService() {

    companion object {
        private const val CHANNEL_ID = "expensetrack_group_notifications"
        private const val CHANNEL_NAME = "Group Notifications"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)

        Log.d("FCM_TOKEN", "New Firebase token received")

        registerTokenWithBackend(token)
    }

    private fun registerTokenWithBackend(token: String) {
        CoroutineScope(Dispatchers.IO).launch {
            val success = FcmTokenRepository.registerToken(
                applicationContext,
                token
            )

            Log.d(
                "FCM_TOKEN",
                if (success) "Token registered successfully"
                else "Token registration failed"
            )
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Group expense and payment reminders"
            }

            val manager =
                getSystemService(Context.NOTIFICATION_SERVICE)
                        as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        Log.d("FCM_NOTIFICATION", "Notification received")

        val title = message.notification?.title
            ?: message.data["title"]
            ?: "ExpensTrack"

        val body = message.notification?.body
            ?: message.data["body"]
            ?: "You have a new group reminder."

        val type = message.data["type"].orEmpty()
        val referenceId = message.data["referenceId"].orEmpty()

        Log.d(
            "FCM_NOTIFICATION",
            "Type: $type, Reference ID: $referenceId"
        )

        showNotification(
            title = title,
            body = body,
            type = type,
            referenceId = referenceId
        )
    }

    private fun showNotification(
        title: String,
        body: String,
        type: String,
        referenceId: String
    ) {

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP

            putExtra("notification_type", type)
            putExtra("notification_reference_id", referenceId)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            System.currentTimeMillis().toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(this).notify(
                System.currentTimeMillis().toInt(),
                notification
            )
        } catch (e: SecurityException) {
            Log.e(
                "FCM_NOTIFICATION",
                "Notification permission missing",
                e
            )
        }
    }
}
