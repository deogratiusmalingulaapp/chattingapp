package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query(
        "SELECT * FROM conversations WHERE isArchived = 0 " +
            "ORDER BY isPinned DESC, pinnedAt DESC, lastMessageTimestamp DESC"
    )
    fun observeInboxConversations(): Flow<List<ConversationEntity>>

    @Query(
        "SELECT * FROM conversations WHERE isPinned = 1 AND isArchived = 0 " +
            "ORDER BY pinnedAt DESC, lastMessageTimestamp DESC"
    )
    fun observePinnedConversations(): Flow<List<ConversationEntity>>

    @Query(
        "SELECT * FROM conversations WHERE isArchived = 1 " +
            "ORDER BY lastMessageTimestamp DESC"
    )
    fun observeArchivedConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations ORDER BY lastMessageTimestamp DESC")
    fun observeAllConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id")
    fun observeConversationById(id: Long): Flow<ConversationEntity?>

    @Query("SELECT * FROM conversations WHERE id = :id")
    suspend fun getConversationById(id: Long): ConversationEntity?

    @Query("SELECT * FROM conversations WHERE address = :address LIMIT 1")
    suspend fun getConversationByAddress(address: String): ConversationEntity?

    @Query("SELECT * FROM conversations")
    suspend fun getAllConversationsOnce(): List<ConversationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: ConversationEntity): Long

    @Update
    suspend fun updateConversation(conversation: ConversationEntity)

    @Query("UPDATE conversations SET unreadCount = 0 WHERE id = :conversationId")
    suspend fun markConversationRead(conversationId: Long)

    @Query("UPDATE conversations SET isPinned = :pinned, pinnedAt = :pinnedAt WHERE id = :conversationId")
    suspend fun setPinned(conversationId: Long, pinned: Boolean, pinnedAt: Long)

    @Query("UPDATE conversations SET isArchived = :archived WHERE id = :conversationId")
    suspend fun setArchived(conversationId: Long, archived: Boolean)

    @Query("UPDATE conversations SET preferredSubscriptionId = :subId WHERE id = :conversationId")
    suspend fun setPreferredSubscriptionId(conversationId: Long, subId: Int?)

    @Query("UPDATE conversations SET draftText = :draft WHERE id = :conversationId")
    suspend fun updateDraft(conversationId: Long, draft: String)

    @Query("SELECT COUNT(*) FROM conversations WHERE isPinned = 1 AND isArchived = 0")
    suspend fun getPinnedCount(): Int

    @Query("DELETE FROM conversations WHERE id = :conversationId")
    suspend fun deleteConversationById(conversationId: Long)

    @Query(
        "SELECT * FROM conversations WHERE " +
            "LOWER(COALESCE(contactName, '')) LIKE '%' || LOWER(:query) || '%' OR " +
            "LOWER(displayAddress) LIKE '%' || LOWER(:query) || '%' OR " +
            "LOWER(lastMessageSnippet) LIKE '%' || LOWER(:query) || '%' " +
            "ORDER BY lastMessageTimestamp DESC"
    )
    fun searchConversations(query: String): Flow<List<ConversationEntity>>
}

@Dao
interface MessageDao {
    @Transaction
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC, id ASC")
    fun observeMessagesForConversation(conversationId: Long): Flow<List<MessageWithReactions>>

    @Query("SELECT * FROM messages WHERE id = :messageId")
    suspend fun getMessageById(messageId: Long): MessageEntity?

    @Query("SELECT * FROM messages WHERE systemSmsId = :systemSmsId LIMIT 1")
    suspend fun getMessageBySystemSmsId(systemSmsId: Long): MessageEntity?

    @Query(
        "SELECT * FROM messages WHERE conversationId = :conversationId " +
            "AND ABS(timestamp - :timestamp) < 3000 AND body = :body AND isIncoming = :isIncoming LIMIT 1"
    )
    suspend fun findPotentialDuplicate(
        conversationId: Long,
        timestamp: Long,
        body: String,
        isIncoming: Boolean
    ): MessageEntity?

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp DESC, id DESC LIMIT 1")
    suspend fun getLatestMessageForConversation(conversationId: Long): MessageEntity?

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId AND mediaUri IS NOT NULL")
    fun observeMediaMessages(conversationId: Long): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Update
    suspend fun updateMessage(message: MessageEntity)

    @Query("UPDATE messages SET status = :status, errorMessage = :errorMessage WHERE id = :messageId")
    suspend fun updateMessageStatus(messageId: Long, status: MessageStatus, errorMessage: String? = null)

    @Query("UPDATE messages SET isRead = 1 WHERE conversationId = :conversationId")
    suspend fun markAllMessagesRead(conversationId: Long)

    @Query("DELETE FROM messages WHERE id IN (:messageIds)")
    suspend fun deleteMessagesByIds(messageIds: List<Long>)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(conversationId: Long)

    @Query("SELECT COUNT(*) FROM messages")
    fun observeTotalMessageCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM messages WHERE mediaUri IS NOT NULL")
    fun observeMediaMessageCount(): Flow<Int>

    @Query(
        "SELECT m.id AS messageId, m.conversationId AS conversationId, c.contactName AS contactName, " +
            "c.displayAddress AS address, m.body AS body, m.timestamp AS timestamp " +
            "FROM messages m INNER JOIN conversations c ON m.conversationId = c.id " +
            "WHERE LOWER(m.body) LIKE '%' || LOWER(:query) || '%' " +
            "ORDER BY m.timestamp DESC LIMIT 100"
    )
    fun searchMessages(query: String): Flow<List<MessageSearchResult>>
}

@Dao
interface ReactionDao {
    @Query("SELECT * FROM reactions WHERE messageId = :messageId")
    suspend fun getReactionsForMessage(messageId: Long): List<ReactionEntity>

    @Query("DELETE FROM reactions WHERE messageId = :messageId AND emoji = :emoji")
    suspend fun removeReaction(messageId: Long, emoji: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReaction(reaction: ReactionEntity): Long
}

@Dao
interface CustomizationDao {
    @Query("SELECT * FROM chat_customizations WHERE conversationId = :conversationId")
    fun observeCustomization(conversationId: Long): Flow<ChatCustomizationEntity?>

    @Query("SELECT * FROM chat_customizations WHERE conversationId = :conversationId")
    suspend fun getCustomization(conversationId: Long): ChatCustomizationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomization(customization: ChatCustomizationEntity)

    @Query("DELETE FROM chat_customizations WHERE conversationId = :conversationId")
    suspend fun deleteCustomization(conversationId: Long)

    @Query("DELETE FROM chat_customizations")
    suspend fun resetAllCustomizations()
}
