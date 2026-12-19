package com.amdbuysell.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.amdbuysell.app.R
import com.amdbuysell.app.data.AuthRepository
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MessagingService : FirebaseMessagingService() {
    @Inject lateinit var auth: AuthRepository

    override fun onNewToken(token: String) {
        CoroutineScope(Dispatchers.IO).launch { runCatching { auth.saveFcmToken(token) } }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("chat", "Chat messages", NotificationManager.IMPORTANCE_HIGH))
        val n = NotificationCompat.Builder(this, "chat").setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(message.notification?.title ?: "AmdBuySell").setContentText(message.notification?.body).setAutoCancel(true).build()
        nm.notify(System.currentTimeMillis().toInt(), n)
    }
}
