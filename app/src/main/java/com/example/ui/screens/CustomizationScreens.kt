package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ChatCustomizationEntity
import com.example.data.local.ChatWallpaperPreset
import com.example.data.preferences.UserPreferences
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.ColorPickerModalSheet
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.LocalLoveChatColors

private enum class ColorEditTarget(val label: String) {
    INCOMING_BUBBLE("Incoming Bubble Colour"),
    OUTGOING_BUBBLE("Outgoing Bubble Colour"),
    MESSAGE_TEXT("Message Text Colour"),
    CHAT_BACKGROUND("Chat Background Colour"),
    ACCENT("Accent Colour")
}

@Composable
fun ChatCustomizationScreen(
    conversationId: Long,
    conversationTitle: String?,
    existingCustomization: ChatCustomizationEntity?,
    globalPrefs: UserPreferences,
    onBack: () -> Unit,
    onSavePerChat: (ChatCustomizationEntity) -> Unit,
    onResetPerChat: () -> Unit,
    onSaveGlobal: (
        wallpaperPreset: ChatWallpaperPreset,
        customWallpaperUri: String?,
        incomingHex: Long?,
        outgoingHex: Long?,
        textHex: Long?,
        accentHex: Long?
    ) -> Unit,
    onResetGlobal: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalLoveChatColors.current
    val isPerChat = conversationId > 0L

    var selectedPreset by remember(existingCustomization, globalPrefs) {
        mutableStateOf(
            AppThemePreset.fromId(existingCustomization?.themePresetId ?: globalPrefs.themePreset.id)
        )
    }
    var selectedWallpaper by remember(existingCustomization, globalPrefs) {
        mutableStateOf(
            ChatWallpaperPreset.fromId(
                existingCustomization?.wallpaperId ?: globalPrefs.globalWallpaperPreset.id
            )
        )
    }
    var customWallpaperUri by remember(existingCustomization, globalPrefs) {
        mutableStateOf(existingCustomization?.customWallpaperUri ?: globalPrefs.globalCustomWallpaperUri)
    }
    var bgColor by remember(existingCustomization, globalPrefs) {
        mutableStateOf(existingCustomization?.chatBackgroundColorHex?.let { Color(it.toInt()) })
    }
    var incomingColor by remember(existingCustomization, globalPrefs) {
        mutableStateOf(
            existingCustomization?.incomingBubbleColorHex?.let { Color(it.toInt()) }
                ?: globalPrefs.globalIncomingBubbleHex?.let { Color(it.toInt()) }
                ?: selectedPreset.incomingBubbleColor
        )
    }
    var outgoingColor by remember(existingCustomization, globalPrefs) {
        mutableStateOf(
            existingCustomization?.outgoingBubbleColorHex?.let { Color(it.toInt()) }
                ?: globalPrefs.globalOutgoingBubbleHex?.let { Color(it.toInt()) }
                ?: selectedPreset.outgoingBubbleColor
        )
    }
    var textColor by remember(existingCustomization, globalPrefs) {
        mutableStateOf(
            existingCustomization?.messageTextColorHex?.let { Color(it.toInt()) }
                ?: globalPrefs.globalTextColorHex?.let { Color(it.toInt()) }
        )
    }
    var accentColor by remember(existingCustomization, globalPrefs) {
        mutableStateOf(
            existingCustomization?.accentColorHex?.let { Color(it.toInt()) }
                ?: Color(globalPrefs.customAccentColorHex.toInt())
        )
    }

    var activeColorTarget by remember { mutableStateOf<ColorEditTarget?>(null) }

    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            customWallpaperUri = uri.toString()
            selectedWallpaper = ChatWallpaperPreset.CUSTOM_IMAGE
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Surface(color = ext.headerBackground, shadowElevation = 6.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .height(60.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("customize_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chat Customization",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        if (isPerChat && !conversationTitle.isNullOrBlank()) {
                            Text(
                                text = "For $conversationTitle",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                    IconButton(onClick = {
                        if (isPerChat) onResetPerChat() else onResetGlobal()
                        selectedPreset = AppThemePreset.ROMANTIC_RED
                        selectedWallpaper = ChatWallpaperPreset.ROSE_GRADIENT
                        customWallpaperUri = null
                        bgColor = null
                        incomingColor = AppThemePreset.ROMANTIC_RED.incomingBubbleColor
                        outgoingColor = AppThemePreset.ROMANTIC_RED.outgoingBubbleColor
                        textColor = null
                        accentColor = AppThemePreset.ROMANTIC_RED.accentColor
                    }) {
                        Icon(Icons.Default.Restore, contentDescription = "Reset to default", tint = Color.White)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Live Preview Card
                Text(
                    text = "Live Preview",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(155.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, ext.dividerRose, RoundedCornerShape(20.dp))
                ) {
                    ChatWallpaperBackground(
                        preset = selectedWallpaper,
                        customWallpaperUri = customWallpaperUri,
                        customBackgroundColor = bgColor
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val inAuto = if (incomingColor.luminance() < 0.35f) Color.White else Color(0xFF231117)
                        val outAuto = if (outgoingColor.luminance() < 0.35f) Color.White else Color(0xFF231117)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = incomingColor,
                            shadowElevation = 2.dp
                        ) {
                            Text(
                                text = "Thinking of you today! ❤️",
                                color = textColor ?: inAuto,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = outgoingColor,
                            shadowElevation = 2.dp,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(
                                text = "Can't wait to see you tonight 💕",
                                color = textColor ?: outAuto,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Chat Theme Presets
                Text(
                    text = "Chat Theme",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(AppThemePreset.entries.filter { it != AppThemePreset.CUSTOM }) { preset ->
                        val isSelected = selectedPreset == preset
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(preset.primaryColor)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.5.dp,
                                        color = if (isSelected) accentColor else Color.White,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        selectedPreset = preset
                                        incomingColor = preset.incomingBubbleColor
                                        outgoingColor = preset.outgoingBubbleColor
                                        accentColor = preset.accentColor
                                        bgColor = preset.backgroundColor
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(preset.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Chat Wallpaper Gallery
                Text(
                    text = "Chat Wallpaper",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                val builtInWallpapers = listOf(
                    ChatWallpaperPreset.ROSE_GRADIENT,
                    ChatWallpaperPreset.BLUSH_PETALS,
                    ChatWallpaperPreset.CRIMSON_SILK,
                    ChatWallpaperPreset.SOFT_HEARTS,
                    ChatWallpaperPreset.BURGUNDY_NIGHT,
                    ChatWallpaperPreset.NONE
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(builtInWallpapers) { wp ->
                        val isSelected = selectedWallpaper == wp
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(width = 76.dp, height = 112.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) accentColor else ext.dividerRose,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        selectedWallpaper = wp
                                    }
                            ) {
                                ChatWallpaperBackground(
                                    preset = wp,
                                    customWallpaperUri = null,
                                    customBackgroundColor = bgColor
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(accentColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(wp.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    item {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(width = 76.dp, height = 112.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ext.softContainer)
                                    .border(
                                        width = if (selectedWallpaper == ChatWallpaperPreset.CUSTOM_IMAGE) 3.dp else 1.dp,
                                        color = if (selectedWallpaper == ChatWallpaperPreset.CUSTOM_IMAGE) accentColor else ext.dividerRose,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        wallpaperPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Choose photo wallpaper",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Gallery", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Message Bubbles & Colours
                Text(
                    text = "Message Bubbles & Colours",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ColorRowSelector("Incoming Bubble", incomingColor) {
                            activeColorTarget = ColorEditTarget.INCOMING_BUBBLE
                        }
                        ColorRowSelector("Outgoing Bubble", outgoingColor) {
                            activeColorTarget = ColorEditTarget.OUTGOING_BUBBLE
                        }
                        ColorRowSelector("Message Text", textColor ?: MaterialTheme.colorScheme.onSurface) {
                            activeColorTarget = ColorEditTarget.MESSAGE_TEXT
                        }
                        ColorRowSelector("Solid Background", bgColor ?: MaterialTheme.colorScheme.background) {
                            activeColorTarget = ColorEditTarget.CHAT_BACKGROUND
                        }
                        ColorRowSelector("Accent Colour", accentColor) {
                            activeColorTarget = ColorEditTarget.ACCENT
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isPerChat) onResetPerChat() else onResetGlobal()
                            onBack()
                        },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Text("Reset")
                    }
                    Button(
                        onClick = {
                            if (isPerChat) {
                                onSavePerChat(
                                    ChatCustomizationEntity(
                                        conversationId = conversationId,
                                        themePresetId = selectedPreset.id,
                                        wallpaperId = selectedWallpaper.id,
                                        customWallpaperUri = customWallpaperUri,
                                        chatBackgroundColorHex = bgColor?.toArgb()?.toLong(),
                                        incomingBubbleColorHex = incomingColor.toArgb().toLong(),
                                        outgoingBubbleColorHex = outgoingColor.toArgb().toLong(),
                                        messageTextColorHex = textColor?.toArgb()?.toLong(),
                                        accentColorHex = accentColor.toArgb().toLong()
                                    )
                                )
                            } else {
                                onSaveGlobal(
                                    selectedWallpaper,
                                    customWallpaperUri,
                                    incomingColor.toArgb().toLong(),
                                    outgoingColor.toArgb().toLong(),
                                    textColor?.toArgb()?.toLong(),
                                    accentColor.toArgb().toLong()
                                )
                            }
                            onBack()
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("apply_theme_button")
                    ) {
                        Text("Apply Theme")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    activeColorTarget?.let { target ->
        val startColor = when (target) {
            ColorEditTarget.INCOMING_BUBBLE -> incomingColor
            ColorEditTarget.OUTGOING_BUBBLE -> outgoingColor
            ColorEditTarget.MESSAGE_TEXT -> textColor ?: MaterialTheme.colorScheme.onSurface
            ColorEditTarget.CHAT_BACKGROUND -> bgColor ?: MaterialTheme.colorScheme.background
            ColorEditTarget.ACCENT -> accentColor
        }
        ColorPickerModalSheet(
            title = target.label,
            initialColor = startColor,
            onDismiss = { activeColorTarget = null },
            onApplyColor = { chosen ->
                when (target) {
                    ColorEditTarget.INCOMING_BUBBLE -> incomingColor = chosen
                    ColorEditTarget.OUTGOING_BUBBLE -> outgoingColor = chosen
                    ColorEditTarget.MESSAGE_TEXT -> textColor = chosen
                    ColorEditTarget.CHAT_BACKGROUND -> {
                        bgColor = chosen
                        selectedWallpaper = ChatWallpaperPreset.NONE
                    }
                    ColorEditTarget.ACCENT -> accentColor = chosen
                }
                activeColorTarget = null
            }
        )
    }
}

@Composable
private fun ColorRowSelector(
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        Box(
            modifier = Modifier
                .size(width = 72.dp, height = 32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(color)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
        )
    }
}
