package com.example.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R

object ToviNotificationHelper {
    const val CHANNEL_SESSIONS = "tovi_sessions"
    const val CHANNEL_CUES = "tovi_return_cues"
    const val CHANNEL_WALLET = "tovi_wallet"

    const val NOTIFICATION_ID_SESSION = 1001
    const val NOTIFICATION_ID_CUE = 1002
    const val NOTIFICATION_ID_WALLET = 1003

    const val EXTRA_OPEN_INTERRUPTION = "extra_open_interruption"
    const val EXTRA_INTERRUPTION_REASON = "extra_interruption_reason"
    const val EXTRA_INTERRUPTION_APP = "extra_interruption_app"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val sessionsChannel = NotificationChannel(
            CHANNEL_SESSIONS,
            context.getString(R.string.channel_sessions_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_sessions_desc)
            setShowBadge(false)
        }

        val cuesChannel = NotificationChannel(
            CHANNEL_CUES,
            context.getString(R.string.channel_cues_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_cues_desc)
        }

        val walletChannel = NotificationChannel(
            CHANNEL_WALLET,
            context.getString(R.string.channel_wallet_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_wallet_desc)
        }

        manager.createNotificationChannels(listOf(sessionsChannel, cuesChannel, walletChannel))
    }

    fun buildSessionOngoingNotification(
        context: Context,
        intention: String,
        remainingText: String,
        isPaused: Boolean
    ): Notification {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusTitle = if (isPaused) "Paused · $intention" else intention
        val body = if (isPaused) "Session paused with $remainingText left" else "$remainingText remaining"

        return NotificationCompat.Builder(context, CHANNEL_SESSIONS)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(statusTitle)
            .setContentText(body)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .build()
    }

    fun postCalmCueNotification(
        context: Context,
        title: String,
        message: String,
        reason: String,
        appLabel: String,
        notificationId: Int = NOTIFICATION_ID_CUE,
        channelId: String = CHANNEL_CUES
    ) {
        if (!SystemPermissionHelper.hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_INTERRUPTION, true)
            putExtra(EXTRA_INTERRUPTION_REASON, reason)
            putExtra(EXTRA_INTERRUPTION_APP, appLabel)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Ignored if permission was revoked between check and post.
        }
    }
}
