package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.UserPreferences
import com.example.notifications.NotificationHelper
import com.example.sms.SimInfo
import com.example.ui.components.BottomNavTab
import com.example.ui.components.ColorPickerModalSheet
import com.example.ui.components.LoveChatBottomBar
import com.example.ui.components.formatBytes
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.DancingScriptFontFamily
import com.example.ui.theme.LocalLoveChatColors
import com.example.ui.viewmodel.StorageStats

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    isDefaultSmsApp: Boolean,
    activeSims: List<SimInfo>,
    storageStats: StorageStats,
    onRequestDefaultSms: () -> Unit,
    onSelectThemePreset: (AppThemePreset) -> Unit,
    onSetCustomThemeColors: (Long, Long) -> Unit,
    onOpenChatCustomization: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenSimSelection: () -> Unit,
    onSyncSystemSms: () -> Unit,
    onResetCustomization: () -> Unit,
    onOpenAbout: () -> Unit,
    onNewMessage: () -> Unit,
    onNavigateTab: (BottomNavTab) -> Unit
) {
    val ext = LocalLoveChatColors.current
    var showThemeDialog by remember { mutableStateOf(false) }
    var showCustomColorPicker by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showStorageDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val activeSimLabel = activeSims.firstOrNull { it.subscriptionId == prefs.defaultSubscriptionId }?.slotLabel
        ?: activeSims.firstOrNull()?.slotLabel
        ?: "System Default"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            LoveChatBottomBar(
                selectedTab = BottomNavTab.SETTINGS,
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
            Surface(color = ext.headerBackground, shadowElevation = 6.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .height(60.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Default SMS App Role Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDefaultSmsApp) ext.softContainer else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isDefaultSmsApp, onClick = onRequestDefaultSms)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDefaultSmsApp) Icons.Default.CheckCircle else Icons.Default.Sms,
                                contentDescription = null,
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isDefaultSmsApp) "LoveChat is Default SMS App" else "Set as Default SMS App",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isDefaultSmsApp) {
                                    "Receiving and managing cellular SMS & MMS natively"
                                } else {
                                    "Tap to set LoveChat as your primary SMS handler"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Grouped Settings Menu
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        SettingsMenuRow(
                            icon = Icons.Default.Style,
                            title = "Appearance & Theme",
                            subtitle = prefs.themePreset.label,
                            testTag = "settings_appearance",
                            onClick = { showThemeDialog = true }
                        )
                        HorizontalDivider(color = ext.dividerRose.copy(0.5f))
                        SettingsMenuRow(
                            icon = Icons.Default.Palette,
                            title = "Chat Customization",
                            subtitle = "Wallpapers, bubble colours & accents",
                            testTag = "settings_customization",
                            onClick = onOpenChatCustomization
                        )
                        HorizontalDivider(color = ext.dividerRose.copy(0.5f))
                        SettingsMenuRow(
                            icon = Icons.Default.Notifications,
                            title = "Notifications",
                            subtitle = if (prefs.notificationsEnabled) "Enabled" else "Muted",
                            testTag = "settings_notifications",
                            onClick = onOpenNotificationSettings
                        )
                        HorizontalDivider(color = ext.dividerRose.copy(0.5f))
                        SettingsMenuRow(
                            icon = Icons.Default.SimCard,
                            title = "Default SIM",
                            subtitle = activeSimLabel,
                            testTag = "settings_sim",
                            onClick = onOpenSimSelection
                        )
                        HorizontalDivider(color = ext.dividerRose.copy(0.5f))
                        SettingsMenuRow(
                            icon = Icons.Default.Lock,
                            title = "Privacy & Security",
                            subtitle = "100% offline local storage, no cloud sync",
                            onClick = { showPrivacyDialog = true }
                        )
                        HorizontalDivider(color = ext.dividerRose.copy(0.5f))
                        SettingsMenuRow(
                            icon = Icons.Default.Sync,
                            title = "Message Management",
                            subtitle = "Sync system SMS messages",
                            onClick = onSyncSystemSms
                        )
                        HorizontalDivider(color = ext.dividerRose.copy(0.5f))
                        SettingsMenuRow(
                            icon = Icons.Default.Storage,
                            title = "Storage & Data",
                            subtitle = "${storageStats.totalMessages} messages • ${formatBytes(storageStats.databaseBytes + storageStats.attachmentsBytes)}",
                            onClick = { showStorageDialog = true }
                        )
                        HorizontalDivider(color = ext.dividerRose.copy(0.5f))
                        SettingsMenuRow(
                            icon = Icons.Default.RestartAlt,
                            title = "Reset Customization",
                            subtitle = "Restore default romantic theme & bubbles",
                            onClick = { showResetDialog = true }
                        )
                        HorizontalDivider(color = ext.dividerRose.copy(0.5f))
                        SettingsMenuRow(
                            icon = Icons.Default.Info,
                            title = "About App",
                            subtitle = "LoveChat v1.0",
                            testTag = "settings_about",
                            onClick = onOpenAbout
                        )
                    }
                }

                // Romantic Footer Card matching mockup
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.softContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "LoveChat v1.0",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Made with ♥ for offline SMS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Select App Theme") },
            text = {
                Column {
                    AppThemePreset.entries.forEach { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (preset == AppThemePreset.CUSTOM) {
                                        showThemeDialog = false
                                        showCustomColorPicker = true
                                    } else {
                                        onSelectThemePreset(preset)
                                        showThemeDialog = false
                                    }
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = prefs.themePreset == preset,
                                onClick = {
                                    if (preset == AppThemePreset.CUSTOM) {
                                        showThemeDialog = false
                                        showCustomColorPicker = true
                                    } else {
                                        onSelectThemePreset(preset)
                                        showThemeDialog = false
                                    }
                                }
                            )
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(preset.primaryColor)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(preset.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text("Close") }
            }
        )
    }

    if (showCustomColorPicker) {
        ColorPickerModalSheet(
            title = "Custom Theme Primary Colour",
            initialColor = Color(prefs.customPrimaryColorHex.toInt()),
            onDismiss = { showCustomColorPicker = false },
            onApplyColor = { color ->
                val argb = color.toArgb().toLong()
                onSetCustomThemeColors(argb, argb)
                showCustomColorPicker = false
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & Security") },
            text = {
                Text(
                    "• All messages, contacts, quoted replies, reactions, and themes are stored strictly on your device in an offline Room database.\n\n" +
                        "• LoveChat never uploads SMS contents to external servers or requires an online account.\n\n" +
                        "• Permissions are requested only for cellular SMS/MMS, contact matching, and notifications."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Got It") }
            }
        )
    }

    if (showStorageDialog) {
        AlertDialog(
            onDismissRequest = { showStorageDialog = false },
            title = { Text("Storage & Data") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Total Stored Messages: ${storageStats.totalMessages}")
                    Text("Media Attachments: ${storageStats.mediaMessages}")
                    Text("Local Database Size: ${formatBytes(storageStats.databaseBytes)}")
                    Text("Saved Media Size: ${formatBytes(storageStats.attachmentsBytes)}")
                }
            },
            confirmButton = {
                TextButton(onClick = { showStorageDialog = false }) { Text("Close") }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Customizations?") },
            text = { Text("Restore the default Romantic Red theme, wallpapers, and all per-chat bubble customizations?") },
            confirmButton = {
                TextButton(onClick = {
                    onResetCustomization()
                    showResetDialog = false
                }) {
                    Text("Reset", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String = "",
    onClick: () -> Unit
) {
    val ext = LocalLoveChatColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(ext.softContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SimSelectionScreen(
    activeSims: List<SimInfo>,
    defaultSubId: Int,
    hasPhoneStatePermission: Boolean,
    onRequestPhonePermission: () -> Unit,
    onSelectDefaultSim: (Int) -> Unit,
    onBack: () -> Unit
) {
    val ext = LocalLoveChatColors.current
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
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        text = "SIM Card Selection",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!hasPhoneStatePermission) {
                    Card(shape = RoundedCornerShape(18.dp)) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text("Phone State Permission Needed", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Allow READ_PHONE_STATE to detect active SIM cards and support dual-SIM switching.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = onRequestPhonePermission) {
                                Text("Allow SIM Detection")
                            }
                        }
                    }
                } else if (activeSims.isEmpty()) {
                    Card(shape = RoundedCornerShape(18.dp)) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text("No Active SIM Card Detected", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Insert an active mobile SIM card to send cellular SMS & MMS. Devices with a single SIM automatically use that SIM.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Card(shape = RoundedCornerShape(18.dp)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectDefaultSim(-1) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = defaultSubId <= 0, onClick = { onSelectDefaultSim(-1) })
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("System Default SIM", fontWeight = FontWeight.SemiBold)
                                    Text("Use Android's default SMS SIM preference", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            activeSims.forEach { sim ->
                                HorizontalDivider(color = ext.dividerRose.copy(0.5f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectDefaultSim(sim.subscriptionId) }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = defaultSubId == sim.subscriptionId,
                                        onClick = { onSelectDefaultSim(sim.subscriptionId) }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(sim.fullLabel, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = sim.phoneNumber ?: "Slot ${sim.slotIndex + 1} • Subscription ${sim.subscriptionId}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationSettingsScreen(
    prefs: UserPreferences,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibrate: (Boolean) -> Unit,
    onTogglePreview: (Boolean) -> Unit,
    onToggleDeliveryReports: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalLoveChatColors.current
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
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        text = "Notification Settings",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        ToggleSettingRow(
                            title = "Incoming SMS Notifications",
                            subtitle = "Display alert banner when new SMS arrives",
                            checked = prefs.notificationsEnabled,
                            onCheckedChange = onToggleEnabled
                        )
                        HorizontalDivider(color = ext.dividerRose.copy(0.5f))
                        ToggleSettingRow(
                            title = "Notification Sound",
                            subtitle = "Play tone on incoming messages",
                            checked = prefs.notificationSoundEnabled,
                            onCheckedChange = onToggleSound
                        )
                        HorizontalDivider(color = ext.dividerRose.copy(0.5f))
                        ToggleSettingRow(
                            title = "Vibration",
                            subtitle = "Vibrate on message arrival",
                            checked = prefs.notificationVibrateEnabled,
                            onCheckedChange = onToggleVibrate
                        )
                        HorizontalDivider(color = ext.dividerRose.copy(0.5f))
                        ToggleSettingRow(
                            title = "Show Message Preview",
                            subtitle = "Display message text on lock screen & shade",
                            checked = prefs.notificationShowPreview,
                            onCheckedChange = onTogglePreview
                        )
                        HorizontalDivider(color = ext.dividerRose.copy(0.5f))
                        ToggleSettingRow(
                            title = "SMS Delivery Reports",
                            subtitle = "Request carrier delivery confirmation (double check)",
                            checked = prefs.deliveryReportsEnabled,
                            onCheckedChange = onToggleDeliveryReports
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(NotificationHelper.buildNotificationSettingsIntent(context))
                        }
                    },
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Open Android Channel Settings")
                }
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val ext = LocalLoveChatColors.current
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
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        text = "About LoveChat",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.lovechat_icon_fg),
                    contentDescription = "LoveChat logo",
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "LoveChat",
                    fontFamily = DancingScriptFontFamily,
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Version 1.0 • Offline Cellular SMS & MMS",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(20.dp))

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "How LoveChat Works",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• Cellular SMS/MMS: Uses your device SIM card via Android Telephony SmsManager and SubscriptionManager. No Wi-Fi, Internet, or cloud account required.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "• Local Rich Features: Quoted replies, emoji reactions, message deletion, and per-chat wallpapers/colors are stored locally in Room. Standard SMS protocols do not transmit quoted-reply links or reactions to external SMS apps.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "• Carrier Dependencies: Delivery reports (double checkmark) and MMS media attachments depend on your mobile carrier network and device APN configuration.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}
