package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Forward
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.ChatWallpaperPreset
import com.example.data.local.MessageEntity
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.ContactAvatar
import com.example.ui.components.formatDateSeparator
import com.example.ui.theme.LocalLoveChatColors
import com.example.ui.viewmodel.ChatViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    scrollToMessageId: Long? = null,
    onBack: () -> Unit,
    onOpenContactDetails: (Long) -> Unit,
    onOpenCustomizeChat: (Long) -> Unit,
    onForwardText: (String) -> Unit,
    onDeleteConversation: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ext = LocalLoveChatColors.current

    val conversation by viewModel.conversation.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val customization by viewModel.customization.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val activeSims by viewModel.activeSims.collectAsStateWithLifecycle()
    val selectedSimId by viewModel.selectedSubscriptionId.collectAsStateWithLifecycle()
    val replyingTo by viewModel.replyingTo.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedMessageIds.collectAsStateWithLifecycle()
    val inChatSearchActive by viewModel.inChatSearchActive.collectAsStateWithLifecycle()
    val inChatSearchQuery by viewModel.inChatSearchQuery.collectAsStateWithLifecycle()
    val highlightedId by viewModel.highlightedMessageId.collectAsStateWithLifecycle()
    val uiFeedback by viewModel.uiFeedback.collectAsStateWithLifecycle()

    var inputText by remember(conversation?.id) { mutableStateOf(conversation?.draftText.orEmpty()) }
    var draftInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(conversation?.id, conversation?.draftText) {
        if (!draftInitialized && conversation != null) {
            inputText = conversation?.draftText.orEmpty()
            draftInitialized = true
        }
    }

    var showEmojiPanel by remember { mutableStateOf(false) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSimDialog by remember { mutableStateOf(false) }
    var showDeleteConvDialog by remember { mutableStateOf(false) }
    var actionSheetMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var fullscreenMediaUri by remember { mutableStateOf<String?>(null) }
    var pendingAttachmentUri by remember { mutableStateOf<Uri?>(null) }
    var pendingAttachmentMime by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val listState = rememberLazyListState()

    // Handle hardware back cleanly when in selection mode, emoji panel, or in-chat search
    BackHandler(enabled = selectedIds.isNotEmpty() || showEmojiPanel || inChatSearchActive) {
        when {
            selectedIds.isNotEmpty() -> viewModel.clearSelection()
            showEmojiPanel -> showEmojiPanel = false
            inChatSearchActive -> viewModel.toggleInChatSearch()
        }
    }

    LaunchedEffect(uiFeedback) {
        uiFeedback?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearFeedback()
        }
    }

    // Scroll to requested message or latest message
    LaunchedEffect(messages.size, scrollToMessageId) {
        if (messages.isNotEmpty()) {
            if (scrollToMessageId != null) {
                val idx = messages.indexOfFirst { it.message.id == scrollToMessageId }
                if (idx >= 0) {
                    listState.animateScrollToItem(idx)
                    viewModel.highlightMessage(scrollToMessageId)
                    delay(1400)
                    viewModel.highlightMessage(null)
                    return@LaunchedEffect
                }
            }
            listState.scrollToItem(messages.lastIndex)
        }
    }

    // Android Photo Picker (Images & Video) + Camera + Document Pickers
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingAttachmentUri = uri
            pendingAttachmentMime = context.contentResolver.getType(uri) ?: "image/jpeg"
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingAttachmentUri = uri
            pendingAttachmentMime = context.contentResolver.getType(uri) ?: "video/mp4"
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUri != null) {
            pendingAttachmentUri = pendingCameraUri
            pendingAttachmentMime = "image/jpeg"
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingAttachmentUri = uri
            pendingAttachmentMime = context.contentResolver.getType(uri) ?: "audio/*"
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingAttachmentUri = uri
            pendingAttachmentMime = context.contentResolver.getType(uri) ?: "application/octet-stream"
        }
    }

    // Resolve per-conversation customization falling back to global preferences
    val wallpaperPreset = ChatWallpaperPreset.fromId(
        customization?.wallpaperId ?: prefs.globalWallpaperPreset.id
    )
    val wallpaperUri = customization?.customWallpaperUri ?: prefs.globalCustomWallpaperUri
    val customBgColor = customization?.chatBackgroundColorHex?.let { Color(it.toInt()) }
    val incomingBubble = customization?.incomingBubbleColorHex?.let { Color(it.toInt()) }
        ?: prefs.globalIncomingBubbleHex?.let { Color(it.toInt()) }
        ?: ext.incomingBubble
    val outgoingBubble = customization?.outgoingBubbleColorHex?.let { Color(it.toInt()) }
        ?: prefs.globalOutgoingBubbleHex?.let { Color(it.toInt()) }
        ?: ext.outgoingBubble
    val customTextColor = customization?.messageTextColorHex?.let { Color(it.toInt()) }
        ?: prefs.globalTextColorHex?.let { Color(it.toInt()) }
    val accentColor = customization?.accentColorHex?.let { Color(it.toInt()) }
        ?: MaterialTheme.colorScheme.primary

    val segmentInfo = remember(inputText) { viewModel.calculateSegments(inputText) }
    val currentSimInfo = activeSims.firstOrNull { it.subscriptionId == selectedSimId } ?: activeSims.firstOrNull()

    fun copyTextToClipboard(text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("LoveChat SMS", text))
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    fun shareText(text: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share message"))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Wallpaper Layer
            ChatWallpaperBackground(
                preset = wallpaperPreset,
                customWallpaperUri = wallpaperUri,
                customBackgroundColor = customBgColor
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Top Bar (Selection Mode vs Standard Chat Header)
                if (selectedIds.isNotEmpty()) {
                    Surface(
                        color = ext.headerBackground,
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .height(60.dp)
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.clearSelection() }) {
                                Icon(Icons.Default.Close, contentDescription = "Cancel selection", tint = Color.White)
                            }
                            Text(
                                text = "${selectedIds.size} selected",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { viewModel.selectAllMessages() }) {
                                Icon(Icons.Default.SelectAll, contentDescription = "Select all", tint = Color.White)
                            }
                            if (selectedIds.size == 1) {
                                val single = messages.firstOrNull { it.message.id == selectedIds.first() }?.message
                                if (single != null) {
                                    IconButton(onClick = { viewModel.startReply(single) }) {
                                        Icon(Icons.Default.Reply, contentDescription = "Reply", tint = Color.White)
                                    }
                                    IconButton(onClick = {
                                        viewModel.clearSelection()
                                        onForwardText(single.body)
                                    }) {
                                        Icon(Icons.Default.Forward, contentDescription = "Forward", tint = Color.White)
                                    }
                                }
                            }
                            IconButton(onClick = {
                                val joined = messages
                                    .filter { selectedIds.contains(it.message.id) && it.message.body.isNotBlank() }
                                    .joinToString("\n") { it.message.body }
                                if (joined.isNotBlank()) copyTextToClipboard(joined)
                                viewModel.clearSelection()
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = Color.White)
                            }
                            IconButton(onClick = {
                                val joined = messages
                                    .filter { selectedIds.contains(it.message.id) && it.message.body.isNotBlank() }
                                    .joinToString("\n") { it.message.body }
                                if (joined.isNotBlank()) shareText(joined)
                                viewModel.clearSelection()
                            }) {
                                Icon(Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                            }
                            IconButton(onClick = { viewModel.deleteSelectedMessages() }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete selected", tint = Color.White)
                            }
                        }
                    }
                } else {
                    Surface(
                        color = ext.headerBackground,
                        shadowElevation = 6.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.statusBars)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        viewModel.saveDraft(inputText)
                                        onBack()
                                    },
                                    modifier = Modifier.testTag("chat_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to inbox",
                                        tint = Color.White
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            conversation?.id?.let { onOpenContactDetails(it) }
                                        }
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ContactAvatar(
                                        name = conversation?.contactName,
                                        address = conversation?.displayAddress.orEmpty(),
                                        photoUri = conversation?.contactPhotoUri,
                                        size = 42.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = conversation?.contactName
                                                ?: conversation?.displayAddress
                                                ?: "Chat",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val subtitle = buildString {
                                            append(conversation?.displayAddress.orEmpty())
                                            if (currentSimInfo != null) {
                                                append(" • ${currentSimInfo.slotLabel}")
                                            }
                                        }
                                        Text(
                                            text = subtitle.ifBlank { "Offline SMS" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        val addr = conversation?.displayAddress
                                        if (!addr.isNullOrBlank()) {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(addr)}"))
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("chat_call_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Call,
                                        contentDescription = "Call contact",
                                        tint = Color.White
                                    )
                                }

                                Box {
                                    IconButton(
                                        onClick = { showOverflowMenu = true },
                                        modifier = Modifier.testTag("chat_menu_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "Conversation options",
                                            tint = Color.White
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showOverflowMenu,
                                        onDismissRequest = { showOverflowMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Customize Chat") },
                                            leadingIcon = { Icon(Icons.Default.Palette, null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                onOpenCustomizeChat(viewModel.conversationId)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Search in Chat") },
                                            leadingIcon = { Icon(Icons.Default.Search, null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                viewModel.toggleInChatSearch()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Contact Details") },
                                            leadingIcon = { Icon(Icons.Default.Person, null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                onOpenContactDetails(viewModel.conversationId)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(if (conversation?.isPinned == true) "Unpin Chat" else "Pin Chat")
                                            },
                                            leadingIcon = { Icon(Icons.Default.PushPin, null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                viewModel.togglePin()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Select SIM Card") },
                                            leadingIcon = { Icon(Icons.Default.SimCard, null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                showSimDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "Delete Conversation",
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    null,
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                showDeleteConvDialog = true
                                            }
                                        )
                                    }
                                }
                            }

                            // In-Chat Search Bar
                            AnimatedVisibility(visible = inChatSearchActive) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = inChatSearchQuery,
                                        onValueChange = viewModel::updateInChatSearchQuery,
                                        placeholder = { Text("Search messages...", color = Color.White.copy(0.75f)) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = Color.White,
                                            unfocusedBorderColor = Color.White.copy(0.6f),
                                            cursorColor = Color.White
                                        )
                                    )
                                    IconButton(onClick = { viewModel.toggleInChatSearch() }) {
                                        Icon(Icons.Default.Close, contentDescription = "Close search", tint = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }

                // Messages List
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    itemsIndexed(messages, key = { _, item -> item.message.id }) { index, item ->
                        val prev = messages.getOrNull(index - 1)?.message
                        if (prev == null || !isSameCalendarDay(prev.timestamp, item.message.timestamp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                    shadowElevation = 2.dp
                                ) {
                                    Text(
                                        text = formatDateSeparator(item.message.timestamp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        ChatMessageBubble(
                            item = item,
                            incomingBubbleColor = incomingBubble,
                            outgoingBubbleColor = outgoingBubble,
                            customTextColor = customTextColor,
                            accentColor = accentColor,
                            isSelected = selectedIds.contains(item.message.id),
                            isHighlighted = highlightedId == item.message.id,
                            searchQuery = inChatSearchQuery,
                            onTap = {
                                if (selectedIds.isNotEmpty()) {
                                    viewModel.toggleSelection(item.message.id)
                                } else {
                                    actionSheetMessage = item.message
                                }
                            },
                            onLongPress = {
                                viewModel.toggleSelection(item.message.id)
                            },
                            onSwipeReply = {
                                viewModel.startReply(item.message)
                            },
                            onQuotedClick = { targetId ->
                                val targetIdx = messages.indexOfFirst { it.message.id == targetId }
                                if (targetIdx >= 0) {
                                    scope.launch {
                                        listState.animateScrollToItem(targetIdx)
                                        viewModel.highlightMessage(targetId)
                                        delay(1400)
                                        viewModel.highlightMessage(null)
                                    }
                                }
                            },
                            onRetryClick = {
                                viewModel.retryMessage(item.message.id)
                            },
                            onMediaClick = { uri ->
                                fullscreenMediaUri = uri
                            },
                            onReactionTap = { emoji ->
                                viewModel.toggleReaction(item.message.id, emoji)
                            }
                        )
                    }
                }

                // Quoted Reply Banner above Composer
                AnimatedVisibility(visible = replyingTo != null) {
                    replyingTo?.let { replyMsg ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(accentColor)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (replyMsg.isIncoming) {
                                            conversation?.contactName ?: conversation?.displayAddress ?: "Contact"
                                        } else {
                                            "Replying to yourself"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accentColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = replyMsg.body.ifBlank { "📎 Attachment" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { viewModel.cancelReply() }) {
                                    Icon(Icons.Default.Close, contentDescription = "Cancel reply")
                                }
                            }
                        }
                    }
                }

                // Pending Attachment Preview Bar
                AnimatedVisibility(visible = pendingAttachmentUri != null) {
                    pendingAttachmentUri?.let { uri ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (pendingAttachmentMime?.startsWith("image/") == true) {
                                    AsyncImage(
                                        model = uri,
                                        contentDescription = "Selected attachment",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AttachFile,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "MMS Attachment Ready",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = pendingAttachmentMime ?: "Media file",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = {
                                    pendingAttachmentUri = null
                                    pendingAttachmentMime = null
                                }) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove attachment")
                                }
                            }
                        }
                    }
                }

                // Bottom Composer Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    tonalElevation = 4.dp,
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        // SIM Selector + SMS Character/Segment Info Strip
                        if (activeSims.isNotEmpty() || inputText.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (activeSims.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { showSimDialog = true }
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SimCard,
                                            contentDescription = "Select SIM",
                                            tint = accentColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = currentSimInfo?.fullLabel ?: "Default SIM",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accentColor,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.width(1.dp))
                                }

                                if (inputText.isNotEmpty()) {
                                    val enc = if (segmentInfo.isUnicode) "Unicode" else "GSM"
                                    Text(
                                        text = "${segmentInfo.codeUnitsUsed}/${segmentInfo.codeUnitsUsed + segmentInfo.codeUnitsRemaining} • ${segmentInfo.messageCount} SMS ($enc)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(26.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { showEmojiPanel = !showEmojiPanel },
                                        modifier = Modifier.testTag("chat_emoji_button")
                                    ) {
                                        Icon(
                                            imageVector = if (showEmojiPanel) Icons.Default.Keyboard else Icons.Default.EmojiEmotions,
                                            contentDescription = "Toggle emoji picker",
                                            tint = accentColor
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (inputText.isEmpty()) {
                                            Text(
                                                text = "Type a message...",
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        BasicTextField(
                                            value = inputText,
                                            onValueChange = { inputText = it },
                                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            cursorBrush = SolidColor(accentColor),
                                            maxLines = 5,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("chat_message_input")
                                        )
                                    }

                                    IconButton(
                                        onClick = { showAttachSheet = true },
                                        modifier = Modifier.testTag("chat_attach_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AttachFile,
                                            contentDescription = "Attach media for MMS",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            val canSend = inputText.isNotBlank() || pendingAttachmentUri != null
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (canSend) accentColor else accentColor.copy(alpha = 0.45f)
                                    )
                                    .clickable(enabled = canSend) {
                                        val attach = pendingAttachmentUri
                                        if (attach != null) {
                                            viewModel.sendMediaMessage(inputText, attach, pendingAttachmentMime)
                                            pendingAttachmentUri = null
                                            pendingAttachmentMime = null
                                        } else {
                                            viewModel.sendTextMessage(inputText)
                                        }
                                        inputText = ""
                                    }
                                    .testTag("chat_send_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send SMS",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = showEmojiPanel) {
                            EmojiPickerPanel(
                                onEmojiSelected = { emoji -> inputText += emoji },
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Message Long-press / Tap Quick Actions & Reaction Picker
    actionSheetMessage?.let { targetMsg ->
        MessageQuickActionsSheet(
            message = targetMsg,
            onDismiss = { actionSheetMessage = null },
            onSelectReaction = { emoji -> viewModel.toggleReaction(targetMsg.id, emoji) },
            onReply = { viewModel.startReply(targetMsg) },
            onCopy = { copyTextToClipboard(targetMsg.body) },
            onForward = { onForwardText(targetMsg.body) },
            onShare = { shareText(targetMsg.body) },
            onSelectMultiple = { viewModel.toggleSelection(targetMsg.id) },
            onDelete = {
                viewModel.toggleSelection(targetMsg.id)
                viewModel.deleteSelectedMessages()
            }
        )
    }

    // Attach File Bottom Sheet
    if (showAttachSheet) {
        AttachFileBottomSheet(
            onDismiss = { showAttachSheet = false },
            onPickImage = {
                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onCaptureCamera = {
                val camDir = File(context.cacheDir, "camera").apply { mkdirs() }
                val photoFile = File(camDir, "cam_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
            },
            onPickVideo = {
                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
            onPickAudio = {
                audioPicker.launch(arrayOf("audio/*"))
            },
            onPickDocument = {
                documentPicker.launch(arrayOf("*/*"))
            }
        )
    }

    // SIM Picker Dialog
    if (showSimDialog) {
        AlertDialog(
            onDismissRequest = { showSimDialog = false },
            title = { Text("Select SIM Card for This Chat") },
            text = {
                if (activeSims.isEmpty()) {
                    Text(
                        "No active SIM card detected or READ_PHONE_STATE permission not granted. " +
                            "Messages will use the device's default SIM if available."
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeSims.forEach { sim ->
                            val selected = sim.subscriptionId == selectedSimId
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) ext.softContainer else MaterialTheme.colorScheme.surfaceVariant.copy(0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.setSelectedSim(sim.subscriptionId)
                                        showSimDialog = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.SimCard, contentDescription = null, tint = accentColor)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(sim.fullLabel, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = sim.phoneNumber ?: "Subscription ID ${sim.subscriptionId}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSimDialog = false }) { Text("Close") }
            }
        )
    }

    if (showDeleteConvDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConvDialog = false },
            title = { Text("Delete Conversation?") },
            text = {
                Text(
                    "This permanently deletes messages from your local device storage only. " +
                        "Recipients keep their copies on their phones."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConvDialog = false
                    onDeleteConversation()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConvDialog = false }) { Text("Cancel") }
            }
        )
    }

    fullscreenMediaUri?.let { uri ->
        FullscreenMediaDialog(mediaUri = uri, onDismiss = { fullscreenMediaUri = null })
    }
}

private fun isSameCalendarDay(t1: Long, t2: Long): Boolean {
    val c1 = Calendar.getInstance().apply { timeInMillis = t1 }
    val c2 = Calendar.getInstance().apply { timeInMillis = t2 }
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
        c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
}
