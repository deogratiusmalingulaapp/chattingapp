package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.MessagingRepository
import com.example.sms.DefaultSmsHelper
import com.example.sms.SimManager
import com.example.sms.SmsSenderService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object NotificationHelper {

    const val CHANNEL_ID_MESSAGES = "lovechat_incoming_messages"
    const val EXTRA_CONVERSATION_ID = "extra_conversation_id"
    const val ACTION_MARK_READ = "com.example.lovechat.ACTION_MARK_READ"
    const val ACTION_INLINE_REPLY = "com.example.lovechat.ACTION_INLINE_REPLY"
    const val KEY_TEXT_REPLY = "key_text_reply"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = nm.getNotificationChannel(CHANNEL_ID_MESSAGES)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID_MESSAGES,
                    context.getString(R.string.notification_channel_messages),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_messages_desc)
                    enableVibration(true)
                    enableLights(true)
                    lightColor = 0xFFE91E63.toInt()
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun showIncomingMessageNotification(
        context: Context,
        conversationId: Long,
        senderName: String,
        messageBody: String,
        timestamp: Long,
        prefs: UserPreferences
    ) {
        if (!prefs.notificationsEnabled) return
        if (!DefaultSmsHelper.hasPostNotificationsPermission(context)) return

        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            conversationId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markReadIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_MARK_READ
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
        }
        val markReadPendingIntent = PendingIntent.getBroadcast(
            context,
            (conversationId * 10 + 1).toInt(),
            markReadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val remoteInput = RemoteInput.Builder(KEY_TEXT_REPLY)
            .setLabel("Reply via SMS")
            .build()
        val replyIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_INLINE_REPLY
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            (conversationId * 10 + 2).toInt(),
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        val replyAction = NotificationCompat.Action.Builder(
            R.drawable.ic_launcher_foreground,
            "Reply",
            replyPendingIntent
        ).addRemoteInput(remoteInput).build()

        val previewText = if (prefs.notificationShowPreview) messageBody else "New romantic SMS message"

        val senderPerson = Person.Builder()
            .setName(senderName)
            .build()
        val style = NotificationCompat.MessagingStyle(senderPerson)
            .addMessage(previewText, timestamp, senderPerson)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_MESSAGES)
            .setSmallIcon(android.R.drawable.sym_action_chat)
            .setColor(0xFF9B0A2B.toInt())
            .setStyle(style)
            .setContentTitle(senderName)
            .setContentText(previewText)
            .setWhen(timestamp)
            .setShowWhen(true)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(contentPendingIntent)
            .addAction(replyAction)
            .addAction(0, "Mark as read", markReadPendingIntent)

        if (!prefs.notificationSoundEnabled) {
            builder.setSilent(true)
        }
        if (!prefs.notificationVibrateEnabled) {
            builder.setVibrate(longArrayOf(0L))
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(conversationId.toInt(), builder.build())
        }
    }

    fun cancelConversationNotification(context: Context, conversationId: Long) {
        NotificationManagerCompat.from(context).cancel(conversationId.toInt())
    }

    fun buildNotificationSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL_ID_MESSAGES)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:${context.packageName}")
            }
        }
    }
}

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val conversationId = intent.getLongExtra(NotificationHelper.EXTRA_CONVERSATION_ID, -1L)
        if (conversationId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val repo = MessagingRepository(db)
                val prefsRepo = UserPreferencesRepository(context)
                val prefs = prefsRepo.preferencesFlow.first()

                when (intent.action) {
                    NotificationHelper.ACTION_MARK_READ -> {
                        repo.markConversationRead(conversationId)
                        NotificationHelper.cancelConversationNotification(context, conversationId)
                    }
                    NotificationHelper.ACTION_INLINE_REPLY -> {
                        val results = RemoteInput.getResultsFromIntent(intent)
                        val replyText = results?.getCharSequence(NotificationHelper.KEY_TEXT_REPLY)?.toString()?.trim()
                        if (!replyText.isNullOrEmpty()) {
                            val conv = repo.getConversationById(conversationId)
                            if (conv != null) {
                                val simManager = SimManager(context)
                                val subId = conv.preferredSubscriptionId
                                    ?: prefs.defaultSubscriptionId.takeIf { it > 0 }
                                val senderService = SmsSenderService(context, repo, simManager)
                                senderService.sendSms(
                                    conversationId = conversationId,
                                    recipientAddress = conv.displayAddress,
                                    body = replyText,
                                    subscriptionId = subId,
                                    requestDeliveryReport = prefs.deliveryReportsEnabled
                                )
                                repo.markConversationRead(conversationId)
                            }
                        }
                        NotificationHelper.cancelConversationNotification(context, conversationId)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
