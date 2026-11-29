package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.ChatCustomizationEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.MessageSearchResult
import com.example.data.local.MessageStatus
import com.example.data.local.MessageWithReactions
import com.example.data.local.ReactionEntity
import kotlinx.coroutines.flow.Flow

object PhoneNormalizer {
    fun canonicalKey(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val hasLetters = trimmed.any { it.isLetter() }
        if (hasLetters) return trimmed.uppercase()
        val hasLeadingPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        if (digits.isEmpty()) return trimmed
        return if (hasLeadingPlus) "+$digits" else digits
    }

    fun numbersMatch(a: String, b: String): Boolean {
        val keyA = canonicalKey(a)
        val keyB = canonicalKey(b)
        if (keyA == keyB) return true
        if (keyA.any { it.isLetter() } || keyB.any { it.isLetter() }) return false
        val digitsA = keyA.filter { it.isDigit() }
        val digitsB = keyB.filter { it.isDigit() }
        if (digitsA.isEmpty() || digitsB.isEmpty()) return false
        if (digitsA == digitsB) return true
        return digitsA.length >= 9 && digitsB.length >= 9 &&
            digitsA.takeLast(9) == digitsB.takeLast(9)
    }
}

class MessagingRepository(private val db: AppDatabase) {

    private val conversationDao = db.conversationDao()
    private val messageDao = db.messageDao()
    private val reactionDao = db.reactionDao()
    private val customizationDao = db.customizationDao()

    val inboxConversations: Flow<List<ConversationEntity>> = conversationDao.observeInboxConversations()
    val pinnedConversations: Flow<List<ConversationEntity>> = conversationDao.observePinnedConversations()
    val archivedConversations: Flow<List<ConversationEntity>> = conversationDao.observeArchivedConversations()
    val allConversations: Flow<List<ConversationEntity>> = conversationDao.observeAllConversations()
    val totalMessageCount: Flow<Int> = messageDao.observeTotalMessageCount()
    val mediaMessageCount: Flow<Int> = messageDao.observeMediaMessageCount()

    fun observeConversation(conversationId: Long): Flow<ConversationEntity?> =
        conversationDao.observeConversationById(conversationId)

    fun observeMessages(conversationId: Long): Flow<List<MessageWithReactions>> =
        messageDao.observeMessagesForConversation(conversationId)

    fun observeMediaMessages(conversationId: Long): Flow<List<MessageEntity>> =
        messageDao.observeMediaMessages(conversationId)

    fun observeCustomization(conversationId: Long): Flow<ChatCustomizationEntity?> =
        customizationDao.observeCustomization(conversationId)

    fun searchConversations(query: String): Flow<List<ConversationEntity>> =
        conversationDao.searchConversations(query)

    fun searchMessages(query: String): Flow<List<MessageSearchResult>> =
        messageDao.searchMessages(query)

    suspend fun getOrCreateConversation(
        rawAddress: String,
        contactName: String? = null,
        contactPhotoUri: String? = null,
        systemThreadId: Long? = null
    ): ConversationEntity {
        val canonical = PhoneNormalizer.canonicalKey(rawAddress)
        val exact = conversationDao.getConversationByAddress(canonical)
        if (exact != null) {
            return updateContactMetadataIfNeeded(exact, contactName, contactPhotoUri, systemThreadId)
        }
        val all = conversationDao.getAllConversationsOnce()
        val matched = all.firstOrNull { PhoneNormalizer.numbersMatch(it.address, canonical) }
        if (matched != null) {
            return updateContactMetadataIfNeeded(matched, contactName, contactPhotoUri, systemThreadId)
        }
        val created = ConversationEntity(
            address = canonical,
            displayAddress = rawAddress.trim().ifEmpty { canonical },
            systemThreadId = systemThreadId,
            contactName = contactName,
            contactPhotoUri = contactPhotoUri,
            lastMessageTimestamp = System.currentTimeMillis()
        )
        val id = conversationDao.insertConversation(created)
        return created.copy(id = id)
    }

    private suspend fun updateContactMetadataIfNeeded(
        existing: ConversationEntity,
        contactName: String?,
        contactPhotoUri: String?,
        systemThreadId: Long?
    ): ConversationEntity {
        val updatedName = contactName ?: existing.contactName
        val updatedPhoto = contactPhotoUri ?: existing.contactPhotoUri
        val updatedThreadId = systemThreadId ?: existing.systemThreadId
        if (updatedName != existing.contactName ||
            updatedPhoto != existing.contactPhotoUri ||
            updatedThreadId != existing.systemThreadId
        ) {
            val updated = existing.copy(
                contactName = updatedName,
                contactPhotoUri = updatedPhoto,
                systemThreadId = updatedThreadId
            )
            conversationDao.updateConversation(updated)
            return updated
        }
        return existing
    }

    suspend fun saveIncomingMessage(
        rawAddress: String,
        body: String,
        timestamp: Long,
        contactName: String? = null,
        contactPhotoUri: String? = null,
        subscriptionId: Int? = null,
        simSlotLabel: String? = null,
        isMms: Boolean = false,
        mediaUri: String? = null,
        mediaMimeType: String? = null,
        mediaFileName: String? = null,
        systemSmsId: Long? = null,
        systemThreadId: Long? = null,
        markAsRead: Boolean = false,
        quotedSenderName: String? = null,
        quotedBodySnippet: String? = null
    ): Pair<ConversationEntity, MessageEntity> {
        if (systemSmsId != null) {
            val existingBySysId = messageDao.getMessageBySystemSmsId(systemSmsId)
            if (existingBySysId != null) {
                val conv = conversationDao.getConversationById(existingBySysId.conversationId)
                    ?: getOrCreateConversation(rawAddress, contactName, contactPhotoUri, systemThreadId)
                return conv to existingBySysId
            }
        }
        val conv = getOrCreateConversation(rawAddress, contactName, contactPhotoUri, systemThreadId)
        val dup = messageDao.findPotentialDuplicate(conv.id, timestamp, body, isIncoming = true)
        if (dup != null) {
            return conv to dup
        }
        val msg = MessageEntity(
            conversationId = conv.id,
            systemSmsId = systemSmsId,
            address = conv.displayAddress,
            body = body,
            timestamp = timestamp,
            isIncoming = true,
            status = MessageStatus.RECEIVED,
            subscriptionId = subscriptionId,
            simSlotLabel = simSlotLabel,
            isMms = isMms,
            mediaUri = mediaUri,
            mediaMimeType = mediaMimeType,
            mediaFileName = mediaFileName,
            quotedSenderName = quotedSenderName,
            quotedBodySnippet = quotedBodySnippet,
            isRead = markAsRead
        )
        val id = messageDao.insertMessage(msg)
        val savedMsg = msg.copy(id = id)

        val snippet = when {
            body.isNotBlank() -> body
            isMms && mediaMimeType?.startsWith("image/") == true -> "📷 Photo"
            isMms -> "📎 Attachment"
            else -> ""
        }
        val shouldUpdateLatest = timestamp >= conv.lastMessageTimestamp || conv.lastMessageSnippet.isEmpty()
        val updatedConv = conv.copy(
            lastMessageSnippet = if (shouldUpdateLatest) snippet else conv.lastMessageSnippet,
            lastMessageTimestamp = if (shouldUpdateLatest) timestamp else conv.lastMessageTimestamp,
            lastMessageIncoming = if (shouldUpdateLatest) true else conv.lastMessageIncoming,
            lastMessageStatus = if (shouldUpdateLatest) MessageStatus.RECEIVED else conv.lastMessageStatus,
            unreadCount = if (markAsRead) conv.unreadCount else conv.unreadCount + 1,
            isArchived = if (!markAsRead) false else conv.isArchived
        )
        conversationDao.updateConversation(updatedConv)
        return updatedConv to savedMsg
    }

    suspend fun createOutgoingMessage(
        conversationId: Long,
        address: String,
        body: String,
        subscriptionId: Int?,
        simSlotLabel: String?,
        isMms: Boolean = false,
        mediaUri: String? = null,
        mediaMimeType: String? = null,
        mediaFileName: String? = null,
        quotedMessageId: Long? = null,
        quotedSenderName: String? = null,
        quotedBodySnippet: String? = null
    ): MessageEntity {
        val now = System.currentTimeMillis()
        val msg = MessageEntity(
            conversationId = conversationId,
            address = address,
            body = body,
            timestamp = now,
            isIncoming = false,
            status = MessageStatus.SENDING,
            subscriptionId = subscriptionId,
            simSlotLabel = simSlotLabel,
            isMms = isMms,
            mediaUri = mediaUri,
            mediaMimeType = mediaMimeType,
            mediaFileName = mediaFileName,
            quotedMessageId = quotedMessageId,
            quotedSenderName = quotedSenderName,
            quotedBodySnippet = quotedBodySnippet,
            isRead = true
        )
        val id = messageDao.insertMessage(msg)
        val saved = msg.copy(id = id)

        val conv = conversationDao.getConversationById(conversationId)
        if (conv != null) {
            val snippet = when {
                body.isNotBlank() -> body
                mediaMimeType?.startsWith("image/") == true -> "📷 Photo"
                else -> "📎 Attachment"
            }
            conversationDao.updateConversation(
                conv.copy(
                    lastMessageSnippet = snippet,
                    lastMessageTimestamp = now,
                    lastMessageIncoming = false,
                    lastMessageStatus = MessageStatus.SENDING,
                    draftText = ""
                )
            )
        }
        return saved
    }

    suspend fun updateMessageStatus(
        messageId: Long,
        status: MessageStatus,
        errorMessage: String? = null
    ) {
        messageDao.updateMessageStatus(messageId, status, errorMessage)
        val msg = messageDao.getMessageById(messageId) ?: return
        val latest = messageDao.getLatestMessageForConversation(msg.conversationId)
        if (latest != null && latest.id == msg.id) {
            val conv = conversationDao.getConversationById(msg.conversationId) ?: return
            conversationDao.updateConversation(conv.copy(lastMessageStatus = status))
        }
    }

    suspend fun updateMessageSystemSmsId(messageId: Long, systemSmsId: Long) {
        val msg = messageDao.getMessageById(messageId) ?: return
        messageDao.updateMessage(msg.copy(systemSmsId = systemSmsId))
    }

    suspend fun getMessageById(messageId: Long): MessageEntity? = messageDao.getMessageById(messageId)

    suspend fun getConversationById(conversationId: Long): ConversationEntity? =
        conversationDao.getConversationById(conversationId)

    suspend fun markConversationRead(conversationId: Long) {
        conversationDao.markConversationRead(conversationId)
        messageDao.markAllMessagesRead(conversationId)
    }

    suspend fun togglePin(conversationId: Long): Boolean {
        val conv = conversationDao.getConversationById(conversationId) ?: return false
        val newPinned = !conv.isPinned
        if (newPinned && conversationDao.getPinnedCount() >= 10) {
            return false
        }
        conversationDao.setPinned(
            conversationId = conversationId,
            pinned = newPinned,
            pinnedAt = if (newPinned) System.currentTimeMillis() else 0L
        )
        return true
    }

    suspend fun setArchived(conversationId: Long, archived: Boolean) {
        conversationDao.setArchived(conversationId, archived)
    }

    suspend fun setPreferredSim(conversationId: Long, subscriptionId: Int?) {
        conversationDao.setPreferredSubscriptionId(conversationId, subscriptionId)
    }

    suspend fun updateDraft(conversationId: Long, draft: String) {
        conversationDao.updateDraft(conversationId, draft)
    }

    suspend fun toggleReaction(messageId: Long, emoji: String) {
        val existing = reactionDao.getReactionsForMessage(messageId)
        if (existing.any { it.emoji == emoji }) {
            reactionDao.removeReaction(messageId, emoji)
        } else {
            reactionDao.insertReaction(ReactionEntity(messageId = messageId, emoji = emoji))
        }
    }

    suspend fun deleteMessages(conversationId: Long, messageIds: List<Long>) {
        if (messageIds.isEmpty()) return
        messageDao.deleteMessagesByIds(messageIds)
        val latest = messageDao.getLatestMessageForConversation(conversationId)
        val conv = conversationDao.getConversationById(conversationId) ?: return
        if (latest != null) {
            val snippet = latest.body.ifBlank { if (latest.isMms) "📎 Attachment" else "" }
            conversationDao.updateConversation(
                conv.copy(
                    lastMessageSnippet = snippet,
                    lastMessageTimestamp = latest.timestamp,
                    lastMessageIncoming = latest.isIncoming,
                    lastMessageStatus = latest.status
                )
            )
        } else {
            conversationDao.updateConversation(
                conv.copy(lastMessageSnippet = "", unreadCount = 0)
            )
        }
    }

    suspend fun deleteConversation(conversationId: Long) {
        conversationDao.deleteConversationById(conversationId)
    }

    suspend fun saveCustomization(customization: ChatCustomizationEntity) {
        customizationDao.upsertCustomization(customization)
    }

    suspend fun resetConversationCustomization(conversationId: Long) {
        customizationDao.deleteCustomization(conversationId)
    }

    suspend fun resetAllCustomizations() {
        customizationDao.resetAllCustomizations()
    }

    suspend fun refreshConversationContactInfo(
        conversationId: Long,
        contactName: String?,
        contactPhotoUri: String?
    ) {
        val conv = conversationDao.getConversationById(conversationId) ?: return
        if (conv.contactName != contactName || conv.contactPhotoUri != contactPhotoUri) {
            conversationDao.updateConversation(
                conv.copy(contactName = contactName, contactPhotoUri = contactPhotoUri)
            )
        }
    }

    suspend fun getMessageBySystemSmsId(systemSmsId: Long): MessageEntity? =
        messageDao.getMessageBySystemSmsId(systemSmsId)
}
