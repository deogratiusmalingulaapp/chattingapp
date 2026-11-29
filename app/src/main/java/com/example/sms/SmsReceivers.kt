package com.example.sms

import android.app.Activity
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.provider.Telephony
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import com.example.contacts.ContactsRepository
import com.example.data.local.AppDatabase
import com.example.data.local.MessageStatus
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.MessagingRepository
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val isDefault = DefaultSmsHelper.isDefaultSmsApp(context)

        // When LoveChat is the Default SMS App, ignore SMS_RECEIVED to avoid duplicate processing with SMS_DELIVER
        if (action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION && isDefault) return
        if (action != Telephony.Sms.Intents.SMS_DELIVER_ACTION &&
            action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION
        ) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val subId = extractSubscriptionId(intent)
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val repo = MessagingRepository(db)
                val contactsRepo = ContactsRepository(context)
                val simManager = SimManager(context)
                val prefs = UserPreferencesRepository(context).preferencesFlow.first()

                val grouped = LinkedHashMap<String, StringBuilder>()
                var timestamp = System.currentTimeMillis()
                for (sms in messages) {
                    val sender = sms.originatingAddress ?: "Unknown"
                    timestamp = sms.timestampMillis.takeIf { it > 0 } ?: timestamp
                    grouped.getOrPut(sender) { StringBuilder() }.append(sms.messageBody.orEmpty())
                }

                val simLabel = simManager.resolveSimLabel(subId)

                for ((sender, bodyBuilder) in grouped) {
                    val wireBody = bodyBuilder.toString()
                    val parsedReply = SmsReplyWireFormat.decode(wireBody)
                    val body = parsedReply?.body ?: wireBody
                    val (contactName, photoUri) = contactsRepo.lookupContactByNumber(sender)

                    var sysSmsId: Long? = null
                    if (action == Telephony.Sms.Intents.SMS_DELIVER_ACTION && isDefault) {
                        sysSmsId = writeIncomingSmsToSystemProvider(
                            context = context,
                            sender = sender,
                            body = wireBody,
                            timestamp = timestamp,
                            subId = subId
                        )
                    }

                    val (conv, _) = repo.saveIncomingMessage(
                        rawAddress = sender,
                        body = body,
                        timestamp = timestamp,
                        contactName = contactName,
                        contactPhotoUri = photoUri,
                        subscriptionId = subId,
                        simSlotLabel = simLabel,
                        isMms = false,
                        systemSmsId = sysSmsId,
                        markAsRead = false,
                        quotedSenderName = parsedReply?.let { "Replied to" },
                        quotedBodySnippet = parsedReply?.quotedText
                    )

                    NotificationHelper.showIncomingMessageNotification(
                        context = context,
                        conversationId = conv.id,
                        senderName = conv.contactName ?: conv.displayAddress,
                        messageBody = body,
                        timestamp = timestamp,
                        prefs = prefs
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun extractSubscriptionId(intent: Intent): Int? {
        val keys = listOf(
            "subscription",
            SubscriptionManager.EXTRA_SUBSCRIPTION_INDEX,
            "android.telephony.extra.SUBSCRIPTION_INDEX",
            "simId"
        )
        for (key in keys) {
            val value = intent.getIntExtra(key, -1)
            if (value > 0) return value
        }
        return null
    }

    private fun writeIncomingSmsToSystemProvider(
        context: Context,
        sender: String,
        body: String,
        timestamp: Long,
        subId: Int?
    ): Long? {
        return runCatching {
            val values = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, sender)
                put(Telephony.Sms.BODY, body)
                put(Telephony.Sms.DATE, timestamp)
                put(Telephony.Sms.READ, 0)
                put(Telephony.Sms.SEEN, 0)
                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
                if (subId != null && subId > 0) {
                    put(Telephony.Sms.SUBSCRIPTION_ID, subId)
                }
            }
            val uri = context.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)
            uri?.lastPathSegment?.toLongOrNull()
        }.getOrNull()
    }
}

class MmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val isDefault = DefaultSmsHelper.isDefaultSmsApp(context)
        if (action == Telephony.Sms.Intents.WAP_PUSH_RECEIVED_ACTION && isDefault) return
        if (action != Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION &&
            action != Telephony.Sms.Intents.WAP_PUSH_RECEIVED_ACTION
        ) return

        val data = intent.dataString
        val pushData = intent.getByteArrayExtra("data")
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val repo = MessagingRepository(db)
                val prefs = UserPreferencesRepository(context).preferencesFlow.first()
                val sender = parseMmsSenderHint(pushData) ?: "MMS Message"
                val preview = "Multimedia message received${if (!data.isNullOrBlank()) " ($data)" else ""}. Carrier MMS download depends on device APN."
                val now = System.currentTimeMillis()
                val (conv, _) = repo.saveIncomingMessage(
                    rawAddress = sender,
                    body = preview,
                    timestamp = now,
                    isMms = true,
                    markAsRead = false
                )
                NotificationHelper.showIncomingMessageNotification(
                    context = context,
                    conversationId = conv.id,
                    senderName = conv.contactName ?: conv.displayAddress,
                    messageBody = "📷 Multimedia message (MMS)",
                    timestamp = now,
                    prefs = prefs
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun parseMmsSenderHint(pdu: ByteArray?): String? {
        if (pdu == null || pdu.isEmpty()) return null
        val text = String(pdu, Charsets.ISO_8859_1)
        val regex = Regex("""\+?\d{7,15}""")
        return regex.find(text)?.value
    }
}

class SmsSentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val messageId = intent.getLongExtra(SmsSenderService.EXTRA_MESSAGE_ID, -1L)
        if (messageId <= 0L) return

        val resultCode = resultCode
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = MessagingRepository(AppDatabase.getInstance(context))
                if (resultCode == Activity.RESULT_OK) {
                    val current = repo.getMessageById(messageId)
                    // Do not overwrite DELIVERED if delivery callback arrived early
                    if (current?.status != MessageStatus.DELIVERED) {
                        repo.updateMessageStatus(messageId, MessageStatus.SENT, null)
                    }
                } else {
                    val reason = when (resultCode) {
                        SmsManager.RESULT_ERROR_NO_SERVICE -> "No cellular signal / SIM service unavailable"
                        SmsManager.RESULT_ERROR_RADIO_OFF -> "Cellular radio is off (Airplane mode?)"
                        SmsManager.RESULT_ERROR_NULL_PDU -> "Invalid SMS PDU payload"
                        SmsManager.RESULT_ERROR_GENERIC_FAILURE -> "Carrier rejected or failed to send SMS"
                        SmsManager.RESULT_ERROR_LIMIT_EXCEEDED -> "SMS rate limit exceeded"
                        else -> "SMS send failed (code $resultCode)"
                    }
                    repo.updateMessageStatus(messageId, MessageStatus.FAILED, reason)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class SmsDeliveredReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val messageId = intent.getLongExtra(SmsSenderService.EXTRA_MESSAGE_ID, -1L)
        if (messageId <= 0L) return

        val resultCode = resultCode
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (resultCode == Activity.RESULT_OK) {
                    val repo = MessagingRepository(AppDatabase.getInstance(context))
                    repo.updateMessageStatus(messageId, MessageStatus.DELIVERED, null)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class MmsSentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val messageId = intent.getLongExtra(SmsSenderService.EXTRA_MESSAGE_ID, -1L)
        if (messageId <= 0L) return

        val resultCode = resultCode
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = MessagingRepository(AppDatabase.getInstance(context))
                if (resultCode == Activity.RESULT_OK) {
                    repo.updateMessageStatus(messageId, MessageStatus.SENT, null)
                } else {
                    repo.updateMessageStatus(
                        messageId,
                        MessageStatus.FAILED,
                        "MMS send failed (code $resultCode). Verify carrier APN & mobile data."
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class HeadlessSmsSendService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == android.telephony.TelephonyManager.ACTION_RESPOND_VIA_MESSAGE) {
            val recipient = intent.data?.schemeSpecificPart?.substringBefore("?")?.trim()
            val message = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!recipient.isNullOrBlank() && !message.isNullOrBlank()) {
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val db = AppDatabase.getInstance(this@HeadlessSmsSendService)
                        val repo = MessagingRepository(db)
                        val contactsRepo = ContactsRepository(this@HeadlessSmsSendService)
                        val simManager = SimManager(this@HeadlessSmsSendService)
                        val prefs = UserPreferencesRepository(this@HeadlessSmsSendService).preferencesFlow.first()
                        val (name, photo) = contactsRepo.lookupContactByNumber(recipient)
                        val conv = repo.getOrCreateConversation(recipient, name, photo)
                        val subId = conv.preferredSubscriptionId ?: prefs.defaultSubscriptionId.takeIf { it > 0 }
                        SmsSenderService(this@HeadlessSmsSendService, repo, simManager).sendSms(
                            conversationId = conv.id,
                            recipientAddress = conv.displayAddress,
                            body = message,
                            subscriptionId = subId,
                            requestDeliveryReport = prefs.deliveryReportsEnabled
                        )
                    } finally {
                        stopSelf(startId)
                    }
                }
                return START_NOT_STICKY
            }
        }
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
