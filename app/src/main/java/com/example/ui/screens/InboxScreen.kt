package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ConversationEntity
import com.example.ui.components.BottomNavTab
import com.example.ui.components.ContactAvatar
import com.example.ui.components.LoveChatBottomBar
import com.example.ui.components.MessageStatusIcon
import com.example.ui.components.formatConversationTime
import com.example.ui.theme.LocalLoveChatColors
import com.example.ui.theme.UnreadBadgeRed

@Composable
fun InboxScreen(
    inboxConversations: List<ConversationEntity>,
    pinnedConversations: List<ConversationEntity>,
    archivedConversations: List<ConversationEntity>,
    isDefaultSmsApp: Boolean,
    hasSmsPermission: Boolean,
    bannerDismissed: Boolean,
    isSyncing: Boolean,
    onRequestDefaultSms: () -> Unit,
    onRequestPermissions: () -> Unit,
    onDismissBanner: () -> Unit,
    onSyncSms: () -> Unit,
    onOpenConversation: (Long) -> Unit,
    onNewMessage: () -> Unit,
    onNavigateTab: (BottomNavTab) -> Unit,
    onOpenPinnedScreen: () -> Unit,
    onOpenArchivedScreen: () -> Unit,
    onOpenCustomizeGlobal: () -> Unit,
    onOpenCustomizeChat: (Long) -> Unit,
    onTogglePin: (Long) -> Unit,
    onSetArchived: (Long, Boolean) -> Unit,
    onDeleteConversation: (Long) -> Unit
) {
    val ext = LocalLoveChatColors.current
    var selectedSegment by remember { mutableIntStateOf(0) } // 0 = All, 1 = Pinned, 2 = Archived
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showNavMenu by remember { mutableStateOf(false) }
    var contextConversation by remember { mutableStateOf<ConversationEntity?>(null) }
    var confirmDeleteConversation by remember { mutableStateOf<ConversationEntity?>(null) }

    val displayedList = when (selectedSegment) {
        1 -> pinnedConversations
        2 -> archivedConversations
        else -> inboxConversations
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            LoveChatBottomBar(
                selectedTab = BottomNavTab.CHATS,
                onSelectTab = onNavigateTab,
                onNewMessageClick = onNewMessage
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Deep Romantic Red Header
            Surface(
                color = ext.headerBackground,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(ext.headerBackground, ext.headerBackground.copy(alpha = 0.94f))
                            )
                        )
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(bottom = 14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            IconButton(
                                onClick = { showNavMenu = true },
                                modifier = Modifier.testTag("inbox_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = "Quick navigation menu",
                                    tint = Color.White
                                )
                            }
                            DropdownMenu(
                                expanded = showNavMenu,
                                onDismissRequest = { showNavMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Pinned Conversations") },
                                    leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                    onClick = {
                                        showNavMenu = false
                                        onOpenPinnedScreen()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Archived Conversations") },
                                    leadingIcon = { Icon(Icons.Default.Archive, contentDescription = null) },
                                    onClick = {
                                        showNavMenu = false
                                        onOpenArchivedScreen()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Chat Customization") },
                                    leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null) },
                                    onClick = {
                                        showNavMenu = false
                                        onOpenCustomizeGlobal()
                                    }
                                )
                            }
                        }

                        Text(
                            text = "Inbox",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(
                            onClick = { onNavigateTab(BottomNavTab.SEARCH) },
                            modifier = Modifier.testTag("inbox_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search messages",
                                tint = Color.White
                            )
                        }

                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.testTag("inbox_overflow_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "More options",
                                    tint = Color.White
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Sync System SMS") },
                                    leadingIcon = { Icon(Icons.Default.Sync, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onSyncSms()
                                    }
                                )
                                if (!isDefaultSmsApp) {
                                    DropdownMenuItem(
                                        text = { Text("Set as Default SMS App") },
                                        leadingIcon = { Icon(Icons.Default.Sms, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onRequestDefaultSms()
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Pinned Chats") },
                                    leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenPinnedScreen()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Archived Chats") },
                                    leadingIcon = { Icon(Icons.Default.Archive, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenArchivedScreen()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Settings") },
                                    onClick = {
                                        showOverflowMenu = false
                                        onNavigateTab(BottomNavTab.SETTINGS)
                                    }
                                )
                            }
                        }
                    }

                    // Pill Tabs: All Chats | Pinned | Archived
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InboxSegmentPill(
                            text = "All Chats (${inboxConversations.size})",
                            selected = selectedSegment == 0,
                            onClick = { selectedSegment = 0 },
                            modifier = Modifier.weight(1f).testTag("tab_all_chats")
                        )
                        InboxSegmentPill(
                            text = "Pinned (${pinnedConversations.size})",
                            selected = selectedSegment == 1,
                            onClick = { selectedSegment = 1 },
                            modifier = Modifier.weight(1f).testTag("tab_pinned_chats")
                        )
                        InboxSegmentPill(
                            text = "Archived (${archivedConversations.size})",
                            selected = selectedSegment == 2,
                            onClick = { selectedSegment = 2 },
                            modifier = Modifier.weight(1f).testTag("tab_archived_chats")
                        )
                    }
                }
            }

            // Adaptive centered content column
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                // Default SMS App / Permissions Banner
                AnimatedVisibility(visible = (!isDefaultSmsApp || !hasSmsPermission) && !bannerDismissed) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = ext.softContainer)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Sms,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (!isDefaultSmsApp) {
                                        "Make LoveChat your Default SMS App"
                                    } else {
                                        "Enable SMS & Contacts Permissions"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (!isDefaultSmsApp) {
                                    "Send, receive, and manage cellular SMS & MMS messages offline via your SIM card."
                                } else {
                                    "Grant SMS, Contacts, and Phone permissions so LoveChat can send and display your messages."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        if (!isDefaultSmsApp) onRequestDefaultSms() else onRequestPermissions()
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.testTag("banner_primary_action")
                                ) {
                                    Text(if (!isDefaultSmsApp) "Set Default SMS" else "Grant Access")
                                }
                                if (isDefaultSmsApp && !hasSmsPermission) {
                                    // nothing extra
                                } else if (!hasSmsPermission) {
                                    OutlinedButton(
                                        onClick = onRequestPermissions,
                                        shape = RoundedCornerShape(20.dp)
                                    ) {
                                        Text("Permissions")
                                    }
                                }
                                TextButton(onClick = onDismissBanner) {
                                    Text("Later")
                                }
                            }
                        }
                    }
                }

                if (displayedList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(ext.softContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (selectedSegment) {
                                        1 -> Icons.Default.PushPin
                                        2 -> Icons.Default.Archive
                                        else -> Icons.Default.Favorite
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = when (selectedSegment) {
                                    1 -> "No Pinned Conversations"
                                    2 -> "No Archived Conversations"
                                    else -> "Your Romantic Inbox is Ready"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when (selectedSegment) {
                                    1 -> "Long-press any chat to pin your favorite people at the top."
                                    2 -> "Archived conversations stay safely stored here out of your main inbox."
                                    else -> "Tap + below to send an offline SMS via your SIM card, or sync existing device messages."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (selectedSegment == 0) {
                                Spacer(modifier = Modifier.height(18.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = onNewMessage,
                                        shape = RoundedCornerShape(22.dp)
                                    ) {
                                        Text("New SMS")
                                    }
                                    OutlinedButton(
                                        onClick = onSyncSms,
                                        enabled = !isSyncing,
                                        shape = RoundedCornerShape(22.dp)
                                    ) {
                                        Text(if (isSyncing) "Syncing..." else "Sync SMS")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        items(displayedList, key = { it.id }) { conversation ->
                            ConversationRowItem(
                                conversation = conversation,
                                onClick = { onOpenConversation(conversation.id) },
                                onLongClick = { contextConversation = conversation }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                                color = ext.dividerRose.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }
    }

    // Long-press Conversation Action Dialog
    contextConversation?.let { conv ->
        AlertDialog(
            onDismissRequest = { contextConversation = null },
            title = {
                Text(
                    text = conv.contactName ?: conv.displayAddress,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ListDialogAction(
                        icon = Icons.Default.PushPin,
                        label = if (conv.isPinned) "Unpin conversation" else "Pin conversation",
                        onClick = {
                            onTogglePin(conv.id)
                            contextConversation = null
                        }
                    )
                    ListDialogAction(
                        icon = if (conv.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                        label = if (conv.isArchived) "Unarchive conversation" else "Archive conversation",
                        onClick = {
                            onSetArchived(conv.id, !conv.isArchived)
                            contextConversation = null
                        }
                    )
                    ListDialogAction(
                        icon = Icons.Default.Palette,
                        label = "Customize chat theme & wallpaper",
                        onClick = {
                            val id = conv.id
                            contextConversation = null
                            onOpenCustomizeChat(id)
                        }
                    )
                    ListDialogAction(
                        icon = Icons.Default.DeleteOutline,
                        label = "Delete conversation locally",
                        tint = MaterialTheme.colorScheme.error,
                        onClick = {
                            confirmDeleteConversation = conv
                            contextConversation = null
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { contextConversation = null }) {
                    Text("Close")
                }
            }
        )
    }

    confirmDeleteConversation?.let { conv ->
        AlertDialog(
            onDismissRequest = { confirmDeleteConversation = null },
            title = { Text("Delete Conversation?") },
            text = {
                Text(
                    "Delete messages with ${conv.contactName ?: conv.displayAddress} from this device? " +
                        "This removes the local copy on your phone only and cannot delete messages already received on another device."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteConversation(conv.id)
                        confirmDeleteConversation = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteConversation = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun InboxSegmentPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = if (selected) Color.White else Color.White.copy(alpha = 0.16f),
        shape = RoundedCornerShape(18.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConversationRowItem(
    conversation: ConversationEntity,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("conversation_item_${conversation.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ContactAvatar(
            name = conversation.contactName,
            address = conversation.displayAddress,
            photoUri = conversation.contactPhotoUri,
            size = 52.dp
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = conversation.contactName ?: conversation.displayAddress,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (conversation.unreadCount > 0) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (conversation.isPinned) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = "Pinned",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(15.dp)
                    )
                }
                Text(
                    text = formatConversationTime(conversation.lastMessageTimestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (conversation.unreadCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (conversation.unreadCount > 0) FontWeight.Bold else FontWeight.Normal
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!conversation.lastMessageIncoming && conversation.lastMessageSnippet.isNotBlank()) {
                    MessageStatusIcon(
                        status = conversation.lastMessageStatus,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }

                val previewText = if (conversation.draftText.isNotBlank()) {
                    "Draft: ${conversation.draftText}"
                } else {
                    conversation.lastMessageSnippet.ifBlank { conversation.displayAddress }
                }
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (conversation.draftText.isNotBlank()) {
                        MaterialTheme.colorScheme.primary
                    } else if (conversation.unreadCount > 0) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (conversation.unreadCount > 0) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (conversation.unreadCount > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(UnreadBadgeRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (conversation.unreadCount > 99) "99+" else conversation.unreadCount.toString(),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ListDialogAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}
