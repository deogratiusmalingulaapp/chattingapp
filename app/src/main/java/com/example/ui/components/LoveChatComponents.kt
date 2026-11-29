package com.example.ui.components

import android.net.Uri
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.ChatWallpaperPreset
import com.example.data.local.MessageStatus
import com.example.ui.theme.BlushPink
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.DeepRomanticRed
import com.example.ui.theme.LocalLoveChatColors
import com.example.ui.theme.RosePink
import com.example.ui.theme.StatusDeliveredBlue
import com.example.ui.theme.StatusErrorRed
import com.example.ui.theme.StatusSentMuted
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun ContactAvatar(
    name: String?,
    address: String,
    photoUri: String?,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val display = (name?.takeIf { it.isNotBlank() } ?: address).trim()
    val initials = display
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "♥" }

    val gradientColors = listOf(
        listOf(Color(0xFF9B0A2B), Color(0xFFE91E63)),
        listOf(Color(0xFFC2185B), Color(0xFFF48FB1)),
        listOf(Color(0xFF7B0D2C), Color(0xFFD81B60)),
        listOf(Color(0xFFAD1457), Color(0xFFEC407A))
    )
    val palette = gradientColors[abs(display.hashCode()) % gradientColors.size]

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(palette))
            .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!photoUri.isNullOrBlank()) {
            AsyncImage(
                model = Uri.parse(photoUri),
                contentDescription = "Avatar for $display",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MessageStatusIcon(
    status: MessageStatus,
    tintOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    val icon = when (status) {
        MessageStatus.SENDING -> Icons.Default.Schedule
        MessageStatus.SENT -> Icons.Default.Done
        MessageStatus.DELIVERED -> Icons.Default.DoneAll
        MessageStatus.FAILED -> Icons.Default.ErrorOutline
        MessageStatus.RECEIVED -> return
    }
    val tint = when (status) {
        MessageStatus.DELIVERED -> StatusDeliveredBlue
        MessageStatus.FAILED -> StatusErrorRed
        else -> tintOverride ?: StatusSentMuted
    }
    val desc = when (status) {
        MessageStatus.SENDING -> "Sending"
        MessageStatus.SENT -> "Sent"
        MessageStatus.DELIVERED -> "Delivered"
        MessageStatus.FAILED -> "Failed to send"
        MessageStatus.RECEIVED -> "Received"
    }
    Icon(
        imageVector = icon,
        contentDescription = desc,
        tint = tint,
        modifier = modifier.size(15.dp)
    )
}

@Composable
fun ChatWallpaperBackground(
    preset: ChatWallpaperPreset,
    customWallpaperUri: String?,
    customBackgroundColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalLoveChatColors.current
    Box(modifier = modifier.fillMaxSize()) {
        when {
            customBackgroundColor != null && preset == ChatWallpaperPreset.NONE -> {
                Box(modifier = Modifier.fillMaxSize().background(customBackgroundColor))
            }
            preset == ChatWallpaperPreset.CUSTOM_IMAGE && !customWallpaperUri.isNullOrBlank() -> {
                AsyncImage(
                    model = Uri.parse(customWallpaperUri),
                    contentDescription = "Custom chat wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.14f))
                )
            }
            preset == ChatWallpaperPreset.ROSE_GRADIENT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = if (ext.isDark) {
                                    listOf(Color(0xFF281018), Color(0xFF1A0D12), Color(0xFF2D121D))
                                } else {
                                    listOf(Color(0xFFFFE4EC), Color(0xFFFFF4F7), Color(0xFFFCD6E2))
                                }
                            )
                        )
                )
                RomanticPatternOverlay(color = if (ext.isDark) Color(0x22FF5C8D) else Color(0x18E91E63))
            }
            preset == ChatWallpaperPreset.BLUSH_PETALS -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFFFFD8E4), Color(0xFFFFF0F5), Color(0xFFF8BBD0))
                            )
                        )
                )
                PetalBubblesOverlay(Color(0x24D81B60))
            }
            preset == ChatWallpaperPreset.CRIMSON_SILK -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF8C0C2C), Color(0xFF4A0618), Color(0xFF28030D))
                            )
                        )
                )
                RomanticPatternOverlay(color = Color(0x1FFFF8FA))
            }
            preset == ChatWallpaperPreset.SOFT_HEARTS -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFFFEEF3))
                )
                RomanticPatternOverlay(color = Color(0x28E91E63))
            }
            preset == ChatWallpaperPreset.BURGUNDY_NIGHT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF1E0D14), Color(0xFF34121F), Color(0xFF16090F))
                            )
                        )
                )
                PetalBubblesOverlay(Color(0x1EFF4081))
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(customBackgroundColor ?: MaterialTheme.colorScheme.background)
                )
            }
        }
    }
}

@Composable
private fun RomanticPatternOverlay(color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cols = 5
        val rows = 9
        val stepX = size.width / cols
        val stepY = size.height / rows
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cx = (c + 0.5f) * stepX + if (r % 2 == 1) stepX * 0.25f else 0f
                val cy = (r + 0.5f) * stepY
                val heartSize = if ((r + c) % 2 == 0) 22f else 14f
                drawHeartPath(cx, cy, heartSize, color)
            }
        }
    }
}

@Composable
private fun PetalBubblesOverlay(color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val spots = listOf(
            Triple(0.18f, 0.16f, 90f),
            Triple(0.82f, 0.24f, 120f),
            Triple(0.32f, 0.48f, 70f),
            Triple(0.75f, 0.65f, 110f),
            Triple(0.20f, 0.82f, 100f)
        )
        spots.forEach { (fx, fy, radius) ->
            drawCircle(
                color = color,
                radius = radius,
                center = Offset(size.width * fx, size.height * fy)
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHeartPath(
    cx: Float,
    cy: Float,
    s: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(cx, cy + s * 0.35f)
        cubicTo(cx - s, cy - s * 0.2f, cx - s * 0.55f, cy - s * 0.95f, cx, cy - s * 0.35f)
        cubicTo(cx + s * 0.55f, cy - s * 0.95f, cx + s, cy - s * 0.2f, cx, cy + s * 0.35f)
        close()
    }
    drawPath(path = path, color = color)
}

enum class BottomNavTab { CHATS, CONTACTS, SEARCH, SETTINGS }

@Composable
fun LoveChatBottomBar(
    selectedTab: BottomNavTab,
    onSelectTab: (BottomNavTab) -> Unit,
    onNewMessageClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalLoveChatColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(72.dp)
                .padding(horizontal = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                BottomBarItem(
                    label = "Chats",
                    selected = selectedTab == BottomNavTab.CHATS,
                    selectedIcon = Icons.Filled.ChatBubble,
                    unselectedIcon = Icons.Outlined.ChatBubbleOutline,
                    testTag = "nav_chats",
                    onClick = { onSelectTab(BottomNavTab.CHATS) }
                )
                BottomBarItem(
                    label = "Contacts",
                    selected = selectedTab == BottomNavTab.CONTACTS,
                    selectedIcon = Icons.Filled.Contacts,
                    unselectedIcon = Icons.Outlined.Contacts,
                    testTag = "nav_contacts",
                    onClick = { onSelectTab(BottomNavTab.CONTACTS) }
                )

                // Center space for elevated romantic + FAB
                Box(
                    modifier = Modifier
                        .offset(y = (-6).dp)
                        .size(56.dp)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(ext.headerBackground, ext.accentPink)
                            )
                        )
                        .clickable(onClick = onNewMessageClick)
                        .testTag("fab_new_message"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New SMS message",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }

                BottomBarItem(
                    label = "Search",
                    selected = selectedTab == BottomNavTab.SEARCH,
                    selectedIcon = Icons.Filled.Search,
                    unselectedIcon = Icons.Outlined.Search,
                    testTag = "nav_search",
                    onClick = { onSelectTab(BottomNavTab.SEARCH) }
                )
                BottomBarItem(
                    label = "Settings",
                    selected = selectedTab == BottomNavTab.SETTINGS,
                    selectedIcon = Icons.Filled.Settings,
                    unselectedIcon = Icons.Outlined.Settings,
                    testTag = "nav_settings",
                    onClick = { onSelectTab(BottomNavTab.SETTINGS) }
                )
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    label: String,
    selected: Boolean,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = if (selected) activeColor else inactiveColor,
            modifier = Modifier.size(23.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) activeColor else inactiveColor,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun formatConversationTime(millis: Long): String {
    if (millis <= 0L) return ""
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = millis }
    return when {
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) -> {
            SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))
        }
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR) == 1 -> {
            "Yesterday"
        }
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.WEEK_OF_YEAR) == target.get(Calendar.WEEK_OF_YEAR) -> {
            SimpleDateFormat("EEE", Locale.getDefault()).format(Date(millis))
        }
        else -> {
            SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(millis))
        }
    }
}

fun formatMessageTime(millis: Long): String {
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))
}

fun formatDateSeparator(millis: Long): String {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = millis }
    return when {
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) -> {
            "Today, ${SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(millis))}"
        }
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR) == 1 -> {
            "Yesterday"
        }
        else -> {
            SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date(millis))
        }
    }
}

fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024f)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024f * 1024f))
    }
}
