package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class MessageStatus {
    SENDING,
    SENT,
    DELIVERED,
    FAILED,
    RECEIVED
}

enum class ChatWallpaperPreset(val id: String, val label: String) {
    NONE("NONE", "Default"),
    ROSE_GRADIENT("ROSE_GRADIENT", "Rose Dawn"),
    BLUSH_PETALS("BLUSH_PETALS", "Blush Petals"),
    CRIMSON_SILK("CRIMSON_SILK", "Crimson Silk"),
    SOFT_HEARTS("SOFT_HEARTS", "Floating Hearts"),
    BURGUNDY_NIGHT("BURGUNDY_NIGHT", "Velvet Night"),
    CUSTOM_IMAGE("CUSTOM_IMAGE", "Custom Photo");

    companion object {
        fun fromId(id: String?): ChatWallpaperPreset =
            entries.firstOrNull { it.id == id } ?: ROSE_GRADIENT
    }
}

@Entity(
    tableName = "conversations",
    indices = [Index(value = ["address"], unique = true)]
)
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val address: String,
    val displayAddress: String = address,
    val systemThreadId: Long? = null,
    val contactName: String? = null,
    val contactPhotoUri: String? = null,
    val lastMessageSnippet: String = "",
    val lastMessageTimestamp: Long = System.currentTimeMillis(),
    val lastMessageIncoming: Boolean = false,
    val lastMessageStatus: MessageStatus = MessageStatus.SENT,
    val unreadCount: Int = 0,
    val isPinned: Boolean = false,
    val pinnedAt: Long = 0L,
    val isArchived: Boolean = false,
    val preferredSubscriptionId: Int? = null,
    val draftText: String = ""
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["conversationId"]),
        Index(value = ["systemSmsId"]),
        Index(value = ["timestamp"])
    ]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val systemSmsId: Long? = null,
    val address: String,
    val body: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isIncoming: Boolean,
    val status: MessageStatus,
    val subscriptionId: Int? = null,
    val simSlotLabel: String? = null,
    val isMms: Boolean = false,
    val mediaUri: String? = null,
    val mediaMimeType: String? = null,
    val mediaFileName: String? = null,
    val quotedMessageId: Long? = null,
    val quotedSenderName: String? = null,
    val quotedBodySnippet: String? = null,
    val isRead: Boolean = true,
    val errorMessage: String? = null
)

@Entity(
    tableName = "reactions",
    foreignKeys = [
        ForeignKey(
            entity = MessageEntity::class,
            parentColumns = ["id"],
            childColumns = ["messageId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["messageId"])]
)
data class ReactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val messageId: Long,
    val emoji: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_customizations",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ChatCustomizationEntity(
    @PrimaryKey val conversationId: Long,
    val themePresetId: String = "ROMANTIC_RED",
    val wallpaperId: String = ChatWallpaperPreset.ROSE_GRADIENT.id,
    val customWallpaperUri: String? = null,
    val chatBackgroundColorHex: Long? = null,
    val incomingBubbleColorHex: Long? = null,
    val outgoingBubbleColorHex: Long? = null,
    val messageTextColorHex: Long? = null,
    val accentColorHex: Long? = null
)

data class MessageWithReactions(
    @Embedded val message: MessageEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "messageId"
    )
    val reactions: List<ReactionEntity>
)

data class MessageSearchResult(
    val messageId: Long,
    val conversationId: Long,
    val contactName: String?,
    val address: String,
    val body: String,
    val timestamp: Long
)
