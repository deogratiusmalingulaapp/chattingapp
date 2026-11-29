package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object SplashRoute

@Serializable
object InboxRoute

@Serializable
data class ChatRoute(
    val conversationId: Long,
    val scrollToMessageId: Long? = null
)

@Serializable
data class NewMessageRoute(
    val initialAddress: String? = null,
    val forwardText: String? = null
)

@Serializable
object ContactsRoute

@Serializable
data class ContactDetailsRoute(val conversationId: Long)

@Serializable
object SearchRoute

@Serializable
object PinnedRoute

@Serializable
object ArchivedRoute

@Serializable
data class ChatCustomizationRoute(val conversationId: Long = -1L)

@Serializable
object SimSelectionRoute

@Serializable
object NotificationSettingsRoute

@Serializable
object SettingsRoute

@Serializable
object AboutRoute
