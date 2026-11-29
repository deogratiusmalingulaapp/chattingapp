package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Forward
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.local.MessageEntity
import com.example.data.local.MessageStatus
import com.example.data.local.MessageWithReactions
import com.example.ui.components.MessageStatusIcon
import com.example.ui.components.formatMessageTime
import com.example.ui.theme.LocalLoveChatColors
import kotlin.math.roundToInt

val LoveChatReactionEmojis = listOf("❤️", "😂", "👍", "😢", "😮", "🔥")

val BuiltInRomanticEmojis = listOf(
    "❤️", "💕", "💖", "💘", "💝", "🌹", "😘", "😍", "🥰", "💋",
    "😊", "😂", "🤣", "🥹", "😉", "🤗", "🥳", "😎", "😢", "😭",
    "😮", "🔥", "✨", "🎉", "🙏", "👍", "👏", "💯", "💐", "🫶",
    "💌", "🥂", "🌙", "⭐", "☀️", "🦋", "🍓", "☕", "🎶", "📱"
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ChatMessageBubble(
    item: MessageWithReactions,
    incomingBubbleColor: Color,
    outgoingBubbleColor: Color,
    customTextColor: Color?,
    accentColor: Color,
    isSelected: Boolean,
    isHighlighted: Boolean,
    searchQuery: String,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onSwipeReply: () -> Unit,
    onQuotedClick: (Long) -> Unit,
    onRetryClick: () -> Unit,
    onMediaClick: (String) -> Unit,
    onReactionTap: (String) -> Unit
) {
    val msg = item.message
    val ext = LocalLoveChatColors.current
    val isIncoming = msg.isIncoming
    val bubbleColor = if (isIncoming) incomingBubbleColor else outgoingBubbleColor
    val autoTextColor = if (bubbleColor.luminance() < 0.35f) Color.White else Color(0xFF231117)
    val textColor = customTextColor ?: autoTextColor
    val secondaryTextColor = textColor.copy(alpha = 0.72f)

    var dragOffsetX by remember { mutableFloatStateOf(0f) }

    val highlightBg by animateColorAsState(
        targetValue = when {
            isSelected -> accentColor.copy(alpha = 0.22f)
            isHighlighted -> accentColor.copy(alpha = 0.16f)
            else -> Color.Transparent
        },
        label = "bubble_highlight"
    )

    val bubbleShape = if (isIncoming) {
        RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 18.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomEnd = 18.dp, bottomStart = 18.dp)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(highlightBg)
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .pointerInput(msg.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragOffsetX > 85f) {
                            onSwipeReply()
                        }
                        dragOffsetX = 0f
                    },
                    onDragCancel = { dragOffsetX = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        val next = (dragOffsetX + dragAmount).coerceIn(0f, 130f)
                        dragOffsetX = next
                    }
                )
            }
    ) {
        if (dragOffsetX > 24f) {
            Icon(
                imageVector = Icons.Default.Reply,
                contentDescription = "Swipe to reply",
                tint = accentColor,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(22.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(dragOffsetX.roundToInt(), 0) },
            horizontalAlignment = if (isIncoming) Alignment.Start else Alignment.End
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .clip(bubbleShape)
                    .combinedClickable(
                        onClick = onTap,
                        onLongClick = onLongPress
                    )
                    .testTag("message_bubble_${msg.id}"),
                shape = bubbleShape,
                color = bubbleColor,
                tonalElevation = 1.dp,
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    // Quoted Reply Block
                    if (!msg.quotedBodySnippet.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.06f))
                                .clickable(enabled = msg.quotedMessageId != null) {
                                    msg.quotedMessageId?.let(onQuotedClick)
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.5.dp)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(accentColor)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = msg.quotedSenderName ?: "Reply",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = msg.quotedBodySnippet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryTextColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // MMS / Media Attachment Preview
                    if (!msg.mediaUri.isNullOrBlank()) {
                        val isImage = msg.mediaMimeType?.startsWith("image/") != false
                        if (isImage) {
                            AsyncImage(
                                model = Uri.parse(msg.mediaUri),
                                contentDescription = "Image attachment",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 140.dp, max = 230.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onMediaClick(msg.mediaUri) }
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.06f))
                                    .clickable { onMediaClick(msg.mediaUri) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AttachFile,
                                    contentDescription = null,
                                    tint = accentColor
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = msg.mediaFileName ?: "Media Attachment",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (msg.body.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }

                    // Message Text with optional search highlight
                    if (msg.body.isNotBlank()) {
                        val annotated = if (searchQuery.isNotBlank()) {
                            buildHighlightedText(msg.body, searchQuery, accentColor.copy(alpha = 0.3f))
                        } else {
                            buildAnnotatedString { append(msg.body) }
                        }
                        Text(
                            text = annotated,
                            style = MaterialTheme.typography.bodyLarge,
                            color = textColor
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Metadata row: SIM label + time + delivery status
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!msg.simSlotLabel.isNullOrBlank()) {
                            Text(
                                text = msg.simSlotLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = secondaryTextColor
                            )
                        }
                        Text(
                            text = formatMessageTime(msg.timestamp),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = secondaryTextColor
                        )
                        if (!isIncoming) {
                            MessageStatusIcon(
                                status = msg.status,
                                tintOverride = secondaryTextColor
                            )
                        }
                    }

                    // Failed message inline retry bar
                    if (msg.status == MessageStatus.FAILED) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
                                .clickable(onClick = onRetryClick)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${msg.errorMessage ?: "Failed"} • Tap to retry",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Emoji Reactions Row below bubble
            if (item.reactions.isNotEmpty()) {
                val grouped = item.reactions.groupBy { it.emoji }
                FlowRow(
                    modifier = Modifier.padding(top = 3.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    grouped.forEach { (emoji, list) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .clickable { onReactionTap(emoji) }
                                .border(
                                    1.dp,
                                    ext.dividerRose,
                                    RoundedCornerShape(12.dp)
                                )
                        ) {
                            Text(
                                text = if (list.size > 1) "$emoji ${list.size}" else emoji,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildHighlightedText(text: String, query: String, highlightColor: Color) =
    buildAnnotatedString {
        val lowerText = text.lowercase()
        val lowerQuery = query.lowercase()
        var index = 0
        while (index < text.length) {
            val found = lowerText.indexOf(lowerQuery, index)
            if (found == -1) {
                append(text.substring(index))
                break
            }
            append(text.substring(index, found))
            withStyle(SpanStyle(background = highlightColor, fontWeight = FontWeight.Bold)) {
                append(text.substring(found, found + query.length))
            }
            index = found + query.length
        }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageQuickActionsSheet(
    message: MessageEntity,
    onDismiss: () -> Unit,
    onSelectReaction: (String) -> Unit,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onForward: () -> Unit,
    onShare: () -> Unit,
    onSelectMultiple: () -> Unit,
    onDelete: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            // Emoji Reaction Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LoveChatReactionEmojis.forEach { emoji ->
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable {
                                onSelectReaction(emoji)
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 24.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            SheetActionItem(Icons.Default.Reply, "Reply to message") {
                onReply()
                onDismiss()
            }
            if (message.body.isNotBlank()) {
                SheetActionItem(Icons.Default.ContentCopy, "Copy message text") {
                    onCopy()
                    onDismiss()
                }
            }
            SheetActionItem(Icons.Default.Forward, "Forward message") {
                onForward()
                onDismiss()
            }
            if (message.body.isNotBlank()) {
                SheetActionItem(Icons.Default.AttachFile, "Share via another app") {
                    onShare()
                    onDismiss()
                }
            }
            SheetActionItem(Icons.Default.Description, "Select multiple messages") {
                onSelectMultiple()
                onDismiss()
            }
            SheetActionItem(
                icon = Icons.Default.Delete,
                label = "Delete from device",
                tint = MaterialTheme.colorScheme.error
            ) {
                onDelete()
                onDismiss()
            }
        }
    }
}

@Composable
private fun SheetActionItem(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachFileBottomSheet(
    onDismiss: () -> Unit,
    onPickImage: () -> Unit,
    onCaptureCamera: () -> Unit,
    onPickVideo: () -> Unit,
    onPickAudio: () -> Unit,
    onPickDocument: () -> Unit
) {
    val ext = LocalLoveChatColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            Text(
                text = "Attach File (MMS)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "MMS attachments require carrier MMS APN & active cellular connection.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                AttachmentOptionTile(
                    icon = Icons.Default.PhotoLibrary,
                    title = "Gallery",
                    subtitle = "Images",
                    bg = ext.softContainer,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = { onDismiss(); onPickImage() }
                )
                AttachmentOptionTile(
                    icon = Icons.Default.CameraAlt,
                    title = "Camera",
                    subtitle = "Photo",
                    bg = ext.softContainer,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = { onDismiss(); onCaptureCamera() }
                )
                AttachmentOptionTile(
                    icon = Icons.Default.Videocam,
                    title = "Video",
                    subtitle = "Clip",
                    bg = ext.softContainer,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = { onDismiss(); onPickVideo() }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                AttachmentOptionTile(
                    icon = Icons.Default.AudioFile,
                    title = "Audio",
                    subtitle = "Sound",
                    bg = ext.softContainer,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = { onDismiss(); onPickAudio() }
                )
                AttachmentOptionTile(
                    icon = Icons.Default.Description,
                    title = "Document",
                    subtitle = "File",
                    bg = ext.softContainer,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = { onDismiss(); onPickDocument() }
                )
                Spacer(modifier = Modifier.width(84.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Cancel", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AttachmentOptionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    bg: Color,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = tint, modifier = Modifier.size(26.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        Text(
            text = "($subtitle)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun EmojiPickerPanel(
    onEmojiSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(8),
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            items(BuiltInRomanticEmojis) { emoji ->
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { onEmojiSelected(emoji) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = emoji, fontSize = 24.sp)
                }
            }
        }
    }
}

@Composable
fun FullscreenMediaDialog(
    mediaUri: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AsyncImage(
                model = Uri.parse(mediaUri),
                contentDescription = "Full screen image preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close preview",
                    tint = Color.White
                )
            }
        }
    }
}
