package com.example.sms

import android.content.ContentValues
import android.content.Context
import android.provider.Telephony
import com.example.contacts.ContactsRepository
import com.example.data.local.MessageEntity
import com.example.data.local.MessageStatus
import com.example.data.local.AppDatabase
import com.example.data.repository.MessagingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SystemSmsSyncManager(
    private val context: Context,
    private val db: AppDatabase,
    private val repository: MessagingRepository,
    private val contactsRepository: ContactsRepository,
    private val simManager: SimManager
) {

    suspend fun syncFromSystemSmsProvider(limit: Int = 400): Int = withContext(Dispatchers.IO) {
        if (!DefaultSmsHelper.hasReadSmsPermission(context)) return@withContext 0
        var syncedCount = 0

        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.THREAD_ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.TYPE,
            Telephony.Sms.READ,
            Telephony.Sms.SUBSCRIPTION_ID
        )

        val contactCache = HashMap<String, Pair<String?, String?>>()

        runCatching {
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(Telephony.Sms._ID)
                val threadIdx = cursor.getColumnIndex(Telephony.Sms.THREAD_ID)
                val addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)
                val typeIdx = cursor.getColumnIndex(Telephony.Sms.TYPE)
                val readIdx = cursor.getColumnIndex(Telephony.Sms.READ)
                val subIdx = cursor.getColumnIndex(Telephony.Sms.SUBSCRIPTION_ID)

                while (cursor.moveToNext() && syncedCount < limit) {
                    val sysId = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    if (repository.getMessageBySystemSmsId(sysId) != null) continue

                    val address = if (addrIdx >= 0) cursor.getString(addrIdx)?.trim().orEmpty() else ""
                    if (address.isEmpty()) continue

                    val body = if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty() else ""
                    val date = if (dateIdx >= 0) cursor.getLong(dateIdx) else System.currentTimeMillis()
                    val threadId = if (threadIdx >= 0) cursor.getLong(threadIdx) else null
                    val type = if (typeIdx >= 0) cursor.getInt(typeIdx) else Telephony.Sms.MESSAGE_TYPE_INBOX
                    val isRead = if (readIdx >= 0) cursor.getInt(readIdx) == 1 else true
                    val subId = if (subIdx >= 0) cursor.getInt(subIdx).takeIf { it > 0 } else null

                    val isIncoming = type == Telephony.Sms.MESSAGE_TYPE_INBOX
                    val contactPair = contactCache.getOrPut(address) {
                        contactsRepository.lookupContactByNumber(address)
                    }
                    val simLabel = simManager.resolveSimLabel(subId)

                    if (isIncoming) {
                        repository.saveIncomingMessage(
                            rawAddress = address,
                            body = body,
                            timestamp = date,
                            contactName = contactPair.first,
                            contactPhotoUri = contactPair.second,
                            subscriptionId = subId,
                            simSlotLabel = simLabel,
                            systemSmsId = sysId,
                            systemThreadId = threadId,
                            markAsRead = isRead
                        )
                    } else {
                        val conv = repository.getOrCreateConversation(
                            rawAddress = address,
                            contactName = contactPair.first,
                            contactPhotoUri = contactPair.second,
                            systemThreadId = threadId
                        )
                        val status = when (type) {
                            Telephony.Sms.MESSAGE_TYPE_FAILED -> MessageStatus.FAILED
                            Telephony.Sms.MESSAGE_TYPE_OUTBOX, Telephony.Sms.MESSAGE_TYPE_QUEUED -> MessageStatus.SENDING
                            else -> MessageStatus.SENT
                        }
                        val dup = db.messageDao().findPotentialDuplicate(conv.id, date, body, isIncoming = false)
                        if (dup == null) {
                            db.messageDao().insertMessage(
                                MessageEntity(
                                    conversationId = conv.id,
                                    systemSmsId = sysId,
                                    address = conv.displayAddress,
                                    body = body,
                                    timestamp = date,
                                    isIncoming = false,
                                    status = status,
                                    subscriptionId = subId,
                                    simSlotLabel = simLabel,
                                    isRead = true
                                )
                            )
                            if (date >= conv.lastMessageTimestamp || conv.lastMessageSnippet.isEmpty()) {
                                db.conversationDao().updateConversation(
                                    conv.copy(
                                        lastMessageSnippet = body,
                                        lastMessageTimestamp = date,
                                        lastMessageIncoming = false,
                                        lastMessageStatus = status
                                    )
                                )
                            }
                        }
                    }
                    syncedCount++
                }
            }
        }
        syncedCount
    }

    suspend fun markSystemThreadRead(threadId: Long?) = withContext(Dispatchers.IO) {
        if (threadId == null || !DefaultSmsHelper.isDefaultSmsApp(context)) return@withContext
        runCatching {
            val values = ContentValues().apply {
                put(Telephony.Sms.READ, 1)
                put(Telephony.Sms.SEEN, 1)
            }
            context.contentResolver.update(
                Telephony.Sms.CONTENT_URI,
                values,
                "${Telephony.Sms.THREAD_ID} = ? AND ${Telephony.Sms.READ} = 0",
                arrayOf(threadId.toString())
            )
        }
    }

    suspend fun deleteSystemThread(threadId: Long?) = withContext(Dispatchers.IO) {
        if (threadId == null || !DefaultSmsHelper.isDefaultSmsApp(context)) return@withContext
        runCatching {
            context.contentResolver.delete(
                Telephony.Sms.CONTENT_URI,
                "${Telephony.Sms.THREAD_ID} = ?",
                arrayOf(threadId.toString())
            )
        }
    }
}
