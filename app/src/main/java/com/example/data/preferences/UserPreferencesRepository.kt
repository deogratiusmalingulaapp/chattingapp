package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.ChatWallpaperPreset
import com.example.ui.theme.AppThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "lovechat_prefs")

data class UserPreferences(
    val themePreset: AppThemePreset = AppThemePreset.ROMANTIC_RED,
    val customPrimaryColorHex: Long = 0xFF9B0A2B,
    val customAccentColorHex: Long = 0xFFE91E63,
    val globalWallpaperPreset: ChatWallpaperPreset = ChatWallpaperPreset.ROSE_GRADIENT,
    val globalCustomWallpaperUri: String? = null,
    val globalIncomingBubbleHex: Long? = null,
    val globalOutgoingBubbleHex: Long? = null,
    val globalTextColorHex: Long? = null,
    val defaultSubscriptionId: Int = -1,
    val notificationsEnabled: Boolean = true,
    val notificationSoundEnabled: Boolean = true,
    val notificationVibrateEnabled: Boolean = true,
    val notificationShowPreview: Boolean = true,
    val deliveryReportsEnabled: Boolean = true,
    val autoSyncSystemSms: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val CUSTOM_PRIMARY = longPreferencesKey("custom_primary_hex")
        val CUSTOM_ACCENT = longPreferencesKey("custom_accent_hex")
        val GLOBAL_WALLPAPER = stringPreferencesKey("global_wallpaper")
        val GLOBAL_WALLPAPER_URI = stringPreferencesKey("global_wallpaper_uri")
        val GLOBAL_INCOMING_BUBBLE = longPreferencesKey("global_incoming_bubble")
        val GLOBAL_OUTGOING_BUBBLE = longPreferencesKey("global_outgoing_bubble")
        val GLOBAL_TEXT_COLOR = longPreferencesKey("global_text_color")
        val DEFAULT_SUB_ID = intPreferencesKey("default_sub_id")
        val NOTIF_ENABLED = booleanPreferencesKey("notif_enabled")
        val NOTIF_SOUND = booleanPreferencesKey("notif_sound")
        val NOTIF_VIBRATE = booleanPreferencesKey("notif_vibrate")
        val NOTIF_PREVIEW = booleanPreferencesKey("notif_preview")
        val DELIVERY_REPORTS = booleanPreferencesKey("delivery_reports")
        val AUTO_SYNC_SMS = booleanPreferencesKey("auto_sync_sms")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themePreset = AppThemePreset.fromId(prefs[Keys.THEME_PRESET]),
            customPrimaryColorHex = prefs[Keys.CUSTOM_PRIMARY] ?: 0xFF9B0A2B,
            customAccentColorHex = prefs[Keys.CUSTOM_ACCENT] ?: 0xFFE91E63,
            globalWallpaperPreset = ChatWallpaperPreset.fromId(prefs[Keys.GLOBAL_WALLPAPER]),
            globalCustomWallpaperUri = prefs[Keys.GLOBAL_WALLPAPER_URI],
            globalIncomingBubbleHex = prefs[Keys.GLOBAL_INCOMING_BUBBLE],
            globalOutgoingBubbleHex = prefs[Keys.GLOBAL_OUTGOING_BUBBLE],
            globalTextColorHex = prefs[Keys.GLOBAL_TEXT_COLOR],
            defaultSubscriptionId = prefs[Keys.DEFAULT_SUB_ID] ?: -1,
            notificationsEnabled = prefs[Keys.NOTIF_ENABLED] ?: true,
            notificationSoundEnabled = prefs[Keys.NOTIF_SOUND] ?: true,
            notificationVibrateEnabled = prefs[Keys.NOTIF_VIBRATE] ?: true,
            notificationShowPreview = prefs[Keys.NOTIF_PREVIEW] ?: true,
            deliveryReportsEnabled = prefs[Keys.DELIVERY_REPORTS] ?: true,
            autoSyncSystemSms = prefs[Keys.AUTO_SYNC_SMS] ?: true
        )
    }

    suspend fun setThemePreset(preset: AppThemePreset) {
        context.dataStore.edit { it[Keys.THEME_PRESET] = preset.id }
    }

    suspend fun setCustomThemeColors(primaryHex: Long, accentHex: Long) {
        context.dataStore.edit {
            it[Keys.THEME_PRESET] = AppThemePreset.CUSTOM.id
            it[Keys.CUSTOM_PRIMARY] = primaryHex
            it[Keys.CUSTOM_ACCENT] = accentHex
        }
    }

    suspend fun setGlobalChatLook(
        wallpaperPreset: ChatWallpaperPreset,
        customWallpaperUri: String?,
        incomingBubbleHex: Long?,
        outgoingBubbleHex: Long?,
        textColorHex: Long?,
        accentColorHex: Long?
    ) {
        context.dataStore.edit {
            it[Keys.GLOBAL_WALLPAPER] = wallpaperPreset.id
            if (customWallpaperUri != null) {
                it[Keys.GLOBAL_WALLPAPER_URI] = customWallpaperUri
            } else {
                it.remove(Keys.GLOBAL_WALLPAPER_URI)
            }
            if (incomingBubbleHex != null) it[Keys.GLOBAL_INCOMING_BUBBLE] = incomingBubbleHex
            else it.remove(Keys.GLOBAL_INCOMING_BUBBLE)
            if (outgoingBubbleHex != null) it[Keys.GLOBAL_OUTGOING_BUBBLE] = outgoingBubbleHex
            else it.remove(Keys.GLOBAL_OUTGOING_BUBBLE)
            if (textColorHex != null) it[Keys.GLOBAL_TEXT_COLOR] = textColorHex
            else it.remove(Keys.GLOBAL_TEXT_COLOR)
            if (accentColorHex != null) it[Keys.CUSTOM_ACCENT] = accentColorHex
        }
    }

    suspend fun setDefaultSubscriptionId(subId: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_SUB_ID] = subId }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_ENABLED] = enabled }
    }

    suspend fun setNotificationSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_SOUND] = enabled }
    }

    suspend fun setNotificationVibrateEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_VIBRATE] = enabled }
    }

    suspend fun setNotificationShowPreview(show: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_PREVIEW] = show }
    }

    suspend fun setDeliveryReportsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DELIVERY_REPORTS] = enabled }
    }

    suspend fun resetAllAppearance() {
        context.dataStore.edit {
            it[Keys.THEME_PRESET] = AppThemePreset.ROMANTIC_RED.id
            it[Keys.CUSTOM_PRIMARY] = 0xFF9B0A2B
            it[Keys.CUSTOM_ACCENT] = 0xFFE91E63
            it[Keys.GLOBAL_WALLPAPER] = ChatWallpaperPreset.ROSE_GRADIENT.id
            it.remove(Keys.GLOBAL_WALLPAPER_URI)
            it.remove(Keys.GLOBAL_INCOMING_BUBBLE)
            it.remove(Keys.GLOBAL_OUTGOING_BUBBLE)
            it.remove(Keys.GLOBAL_TEXT_COLOR)
        }
    }
}
