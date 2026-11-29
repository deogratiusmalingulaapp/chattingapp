package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.ChatCustomizationEntity
import com.example.data.local.ChatWallpaperPreset
import com.example.data.local.MessageStatus
import com.example.data.repository.MessagingRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LoveChatDatabaseTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: MessagingRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = MessagingRepository(db)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `incoming and outgoing messages with quoted reply and reactions persist correctly`() = runTest {
        val (conv, incoming) = repo.saveIncomingMessage(
            rawAddress = "+255712345678",
            body = "Habari yako leo? ❤️",
            timestamp = 1700000000000L,
            contactName = "My Love"
        )

        val outgoing = repo.createOutgoingMessage(
            conversationId = conv.id,
            address = conv.displayAddress,
            body = "Nzuri sana! 💕",
            subscriptionId = 1,
            simSlotLabel = "SIM 1",
            quotedMessageId = incoming.id,
            quotedSenderName = "My Love",
            quotedBodySnippet = incoming.body
        )

        repo.updateMessageStatus(outgoing.id, MessageStatus.DELIVERED)
        repo.toggleReaction(incoming.id, "❤️")

        val thread = repo.observeMessages(conv.id).first()
        assertEquals(2, thread.size)
        assertEquals(listOf("❤️"), thread[0].reactions.map { it.emoji })
        assertEquals(incoming.id, thread[1].message.quotedMessageId)
        assertEquals(MessageStatus.DELIVERED, thread[1].message.status)
    }

    @Test
    fun `pin archive search and per-chat customization work independently`() = runTest {
        val conv1 = repo.getOrCreateConversation("+255711111111", contactName = "Bestie Jane")
        val conv2 = repo.getOrCreateConversation("+255722222222", contactName = "Work Group")

        repo.saveIncomingMessage("+255711111111", "See you later!", 1700000001000L)
        repo.saveIncomingMessage("+255722222222", "Meeting at 10am", 1700000002000L)

        assertTrue(repo.togglePin(conv1.id))
        repo.setArchived(conv2.id, true)

        val inbox = repo.inboxConversations.first()
        val pinned = repo.pinnedConversations.first()
        val archived = repo.archivedConversations.first()

        assertEquals(1, inbox.size)
        assertEquals(conv1.id, inbox.first().id)
        assertEquals(1, pinned.size)
        assertEquals(1, archived.size)
        assertEquals(conv2.id, archived.first().id)

        // Search
        val searchHits = repo.searchMessages("later").first()
        assertEquals(1, searchHits.size)
        assertEquals(conv1.id, searchHits.first().conversationId)

        // Per-chat customization isolation
        repo.saveCustomization(
            ChatCustomizationEntity(
                conversationId = conv1.id,
                wallpaperId = ChatWallpaperPreset.CRIMSON_SILK.id,
                outgoingBubbleColorHex = 0xFF9B0A2B
            )
        )
        val c1Custom = repo.observeCustomization(conv1.id).first()
        val c2Custom = repo.observeCustomization(conv2.id).first()
        assertNotNull(c1Custom)
        assertEquals(ChatWallpaperPreset.CRIMSON_SILK.id, c1Custom?.wallpaperId)
        assertEquals(null, c2Custom)
    }
}
