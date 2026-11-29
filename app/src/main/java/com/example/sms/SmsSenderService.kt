package com.example.sms

import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Telephony
import android.telephony.SmsManager
import android.telephony.SmsMessage
import com.example.data.local.MessageEntity
import com.example.data.local.MessageStatus
import com.example.data.repository.MessagingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class SmsSegmentInfo(
    val messageCount: Int,
    val codeUnitsUsed: Int,
    val codeUnitsRemaining: Int,
    val isUnicode: Boolean
)

class SmsSenderService(
    private val context: Context,
    private val repository: MessagingRepository,
    private val simManager: SimManager
) {

    fun calculateSegments(text: String): SmsSegmentInfo {
        if (text.isEmpty()) {
            return SmsSegmentInfo(messageCount = 1, codeUnitsUsed = 0, codeUnitsRemaining = 160, isUnicode = false)
        }
        val params = SmsMessage.calculateLength(text, false)
        val msgCount = params[0].coerceAtLeast(1)
        val used = params[1]
        val remaining = params[2]
        val encoding = params[3]
        val isUnicode = encoding == SmsMessage.ENCODING_16BIT
        return SmsSegmentInfo(
            messageCount = msgCount,
            codeUnitsUsed = used,
            codeUnitsRemaining = remaining,
            isUnicode = isUnicode
        )
    }

    private fun resolveSmsManager(subscriptionId: Int?): SmsManager {
        val validSubId = subscriptionId?.takeIf { it > 0 }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val defaultMgr = context.getSystemService(SmsManager::class.java)
            if (validSubId != null) defaultMgr.createForSubscriptionId(validSubId) else defaultMgr
        } else {
            @Suppress("DEPRECATION")
            if (validSubId != null) SmsManager.getSmsManagerForSubscriptionId(validSubId)
            else SmsManager.getDefault()
        }
    }

    suspend fun sendSms(
        conversationId: Long,
        recipientAddress: String,
        body: String,
        subscriptionId: Int? = null,
        requestDeliveryReport: Boolean = true,
        quotedMessageId: Long? = null,
        quotedSenderName: String? = null,
        quotedBodySnippet: String? = null
    ): MessageEntity = withContext(Dispatchers.IO) {
        val simLabel = simManager.resolveSimLabel(subscriptionId)
        val message = repository.createOutgoingMessage(
            conversationId = conversationId,
            address = recipientAddress,
            body = body,
            subscriptionId = subscriptionId,
            simSlotLabel = simLabel,
            isMms = false,
            quotedMessageId = quotedMessageId,
            quotedSenderName = quotedSenderName,
            quotedBodySnippet = quotedBodySnippet
        )

        dispatchSmsMessage(
            message = message,
            requestDeliveryReport = requestDeliveryReport
        )
        message
    }

    suspend fun retryMessage(
        messageId: Long,
        requestDeliveryReport: Boolean = true
    ) = withContext(Dispatchers.IO) {
        val message = repository.getMessageById(messageId) ?: return@withContext
        repository.updateMessageStatus(messageId, MessageStatus.SENDING, null)
        if (message.isMms) {
            val uri = message.mediaUri?.let { Uri.parse(it) }
            dispatchMmsMessage(message, uri, message.mediaMimeType)
        } else {
            dispatchSmsMessage(message, requestDeliveryReport)
        }
    }

    private suspend fun dispatchSmsMessage(
        message: MessageEntity,
        requestDeliveryReport: Boolean
    ) {
        if (!DefaultSmsHelper.hasSendSmsPermission(context)) {
            repository.updateMessageStatus(
                message.id,
                MessageStatus.FAILED,
                "SEND_SMS permission is required to send messages."
            )
            return
        }
        if (!simManager.hasTelephonyHardware()) {
            repository.updateMessageStatus(
                message.id,
                MessageStatus.FAILED,
                "This device has no cellular telephony radio."
            )
            return
        }

        val smsManager = runCatching { resolveSmsManager(message.subscriptionId) }.getOrElse {
            repository.updateMessageStatus(
                message.id,
                MessageStatus.FAILED,
                "Unable to access SIM SmsManager: ${it.localizedMessage}"
            )
            return
        }

        runCatching {
            val wireBody = SmsReplyWireFormat.encode(message.body, message.quotedBodySnippet)
            val parts = smsManager.divideMessage(wireBody)
            val partCount = parts.size.coerceAtLeast(1)

            val sentIntents = ArrayList<PendingIntent>(partCount)
            val deliveryIntents = if (requestDeliveryReport) ArrayList<PendingIntent>(partCount) else null

            for (i in 0 until partCount) {
                val reqCode = ((message.id * 100) + i).toInt()
                val sentIntent = Intent(context, SmsSentReceiver::class.java).apply {
                    putExtra(EXTRA_MESSAGE_ID, message.id)
                    putExtra(EXTRA_PART_INDEX, i)
                    putExtra(EXTRA_PART_COUNT, partCount)
                }
                sentIntents.add(
                    PendingIntent.getBroadcast(
                        context,
                        reqCode,
                        sentIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )

                if (deliveryIntents != null) {
                    val deliveryIntent = Intent(context, SmsDeliveredReceiver::class.java).apply {
                        putExtra(EXTRA_MESSAGE_ID, message.id)
                        putExtra(EXTRA_PART_INDEX, i)
                        putExtra(EXTRA_PART_COUNT, partCount)
                    }
                    deliveryIntents.add(
                        PendingIntent.getBroadcast(
                            context,
                            reqCode + 50000,
                            deliveryIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                    )
                }
            }

            if (partCount <= 1) {
                smsManager.sendTextMessage(
                    message.address,
                    null,
                    wireBody,
                    sentIntents.first(),
                    deliveryIntents?.first()
                )
            } else {
                smsManager.sendMultipartTextMessage(
                    message.address,
                    null,
                    parts,
                    sentIntents,
                    deliveryIntents
                )
            }

            // Persist the same human-readable reply text sent over the carrier.
            if (DefaultSmsHelper.isDefaultSmsApp(context)) {
                writeSentSmsToProvider(message, wireBody)
            }
        }.onFailure { err ->
            repository.updateMessageStatus(
                message.id,
                MessageStatus.FAILED,
                err.localizedMessage ?: "Failed to queue SMS on SIM."
            )
        }
    }

    suspend fun sendMms(
        conversationId: Long,
        recipientAddress: String,
        body: String,
        attachmentUri: Uri?,
        attachmentMimeType: String?,
        subscriptionId: Int? = null,
        quotedMessageId: Long? = null,
        quotedSenderName: String? = null,
        quotedBodySnippet: String? = null
    ): MessageEntity = withContext(Dispatchers.IO) {
        val copiedAttachment = attachmentUri?.let { copyAttachmentLocally(it, attachmentMimeType) }
        val storedUri = copiedAttachment?.first?.toString() ?: attachmentUri?.toString()
        val fileName = copiedAttachment?.second
        val simLabel = simManager.resolveSimLabel(subscriptionId)

        val message = repository.createOutgoingMessage(
            conversationId = conversationId,
            address = recipientAddress,
            body = body,
            subscriptionId = subscriptionId,
            simSlotLabel = simLabel,
            isMms = true,
            mediaUri = storedUri,
            mediaMimeType = attachmentMimeType,
            mediaFileName = fileName,
            quotedMessageId = quotedMessageId,
            quotedSenderName = quotedSenderName,
            quotedBodySnippet = quotedBodySnippet
        )

        dispatchMmsMessage(
            message = message,
            attachmentUri = copiedAttachment?.first ?: attachmentUri,
            attachmentMimeType = attachmentMimeType
        )
        message
    }

    private suspend fun dispatchMmsMessage(
        message: MessageEntity,
        attachmentUri: Uri?,
        attachmentMimeType: String?
    ) {
        if (!DefaultSmsHelper.hasSendSmsPermission(context)) {
            repository.updateMessageStatus(
                message.id,
                MessageStatus.FAILED,
                "SEND_SMS permission is required to send MMS."
            )
            return
        }
        if (!simManager.hasTelephonyHardware()) {
            repository.updateMessageStatus(
                message.id,
                MessageStatus.FAILED,
                "MMS requires cellular telephony hardware and carrier APN."
            )
            return
        }

        val smsManager = runCatching { resolveSmsManager(message.subscriptionId) }.getOrElse {
            repository.updateMessageStatus(
                message.id,
                MessageStatus.FAILED,
                "Unable to access SmsManager for MMS."
            )
            return
        }

        runCatching {
            val contentUri = MmsPduBuilder.buildSendReqPduFile(
                context = context,
                recipient = message.address,
                body = message.body,
                attachmentUri = attachmentUri,
                attachmentMimeType = attachmentMimeType
            )
            val sentIntent = PendingIntent.getBroadcast(
                context,
                (message.id * 1000).toInt(),
                Intent(context, MmsSentReceiver::class.java).apply {
                    putExtra(EXTRA_MESSAGE_ID, message.id)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            smsManager.sendMultimediaMessage(
                context,
                contentUri,
                null,
                null,
                sentIntent
            )
        }.onFailure { err ->
            repository.updateMessageStatus(
                message.id,
                MessageStatus.FAILED,
                "MMS failed (check carrier APN & cellular data): ${err.localizedMessage}"
            )
        }
    }

    private fun writeSentSmsToProvider(message: MessageEntity, wireBody: String) {
        runCatching {
            val values = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, message.address)
                put(Telephony.Sms.BODY, wireBody)
                put(Telephony.Sms.DATE, message.timestamp)
                put(Telephony.Sms.READ, 1)
                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
                if (message.subscriptionId != null && message.subscriptionId > 0) {
                    put(Telephony.Sms.SUBSCRIPTION_ID, message.subscriptionId)
                }
            }
            val inserted = context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values)
            val sysId = inserted?.lastPathSegment?.toLongOrNull()
            if (sysId != null) {
                kotlinx.coroutines.runBlocking {
                    repository.updateMessageSystemSmsId(message.id, sysId)
                }
            }
        }
    }

    private fun copyAttachmentLocally(uri: Uri, mimeType: String?): Pair<Uri, String>? {
        return runCatching {
            val dir = File(context.filesDir, "attachments").apply { mkdirs() }
            val displayName = queryFileName(uri) ?: buildDefaultFileName(mimeType)
            val destFile = File(dir, "${System.currentTimeMillis()}_$displayName")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(destFile) to displayName
        }.getOrNull()
    }

    private fun queryFileName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun buildDefaultFileName(mimeType: String?): String {
        val ext = when {
            mimeType?.contains("png") == true -> "png"
            mimeType?.contains("jpeg") == true || mimeType?.contains("jpg") == true -> "jpg"
            mimeType?.contains("webp") == true -> "webp"
            mimeType?.contains("mp4") == true -> "mp4"
            mimeType?.contains("audio") == true -> "m4a"
            mimeType?.contains("pdf") == true -> "pdf"
            else -> "bin"
        }
        return "lovechat_media.$ext"
    }

    companion object {
        const val EXTRA_MESSAGE_ID = "extra_message_id"
        const val EXTRA_PART_INDEX = "extra_part_index"
        const val EXTRA_PART_COUNT = "extra_part_count"
    }
}
