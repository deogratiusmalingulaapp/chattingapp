package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.AppContainer
import com.example.LoveChatApplication
import com.example.contacts.DeviceContact
import com.example.data.local.ChatWallpaperPreset
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageSearchResult
import com.example.data.preferences.UserPreferences
import com.example.sms.DefaultSmsHelper
import com.example.sms.SimInfo
import com.example.ui.theme.AppThemePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class StorageStats(
    val totalMessages: Int = 0,
    val mediaMessages: Int = 0,
    val databaseBytes: Long = 0L,
    val attachmentsBytes: Long = 0L
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    application: Application,
    val container: AppContainer
) : AndroidViewModel(application) {

    private val appContext: Context get() = getApplication()
    private val repo = container.messagingRepository
    private val prefsRepo = container.preferencesRepository

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserPreferences()
    )

    val inboxConversations: StateFlow<List<ConversationEntity>> = repo.inboxConversations.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val pinnedConversations: StateFlow<List<ConversationEntity>> = repo.pinnedConversations.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val archivedConversations: StateFlow<List<ConversationEntity>> = repo.archivedConversations.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val totalMessageCount: StateFlow<Int> = repo.totalMessageCount.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0
    )

    val mediaMessageCount: StateFlow<Int> = repo.mediaMessageCount.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0
    )

    private val _isDefaultSmsApp = MutableStateFlow(DefaultSmsHelper.isDefaultSmsApp(appContext))
    val isDefaultSmsApp: StateFlow<Boolean> = _isDefaultSmsApp.asStateFlow()

    private val _hasContactsPermission = MutableStateFlow(container.contactsRepository.hasContactsPermission())
    val hasContactsPermission: StateFlow<Boolean> = _hasContactsPermission.asStateFlow()

    private val _hasSmsPermission = MutableStateFlow(
        DefaultSmsHelper.hasSendSmsPermission(appContext) && DefaultSmsHelper.hasReadSmsPermission(appContext)
    )
    val hasSmsPermission: StateFlow<Boolean> = _hasSmsPermission.asStateFlow()

    private val _hasPhoneStatePermission = MutableStateFlow(DefaultSmsHelper.hasPhoneStatePermission(appContext))
    val hasPhoneStatePermission: StateFlow<Boolean> = _hasPhoneStatePermission.asStateFlow()

    private val _activeSims = MutableStateFlow<List<SimInfo>>(emptyList())
    val activeSims: StateFlow<List<SimInfo>> = _activeSims.asStateFlow()

    private val _contacts = MutableStateFlow<List<DeviceContact>>(emptyList())
    val contacts: StateFlow<List<DeviceContact>> = _contacts.asStateFlow()

    private val _isSyncingSms = MutableStateFlow(false)
    val isSyncingSms: StateFlow<Boolean> = _isSyncingSms.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchedConversations: StateFlow<List<ConversationEntity>> = _searchQuery
        .flatMapLatest { q ->
            if (q.isBlank()) flowOf(emptyList()) else repo.searchConversations(q.trim())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchedMessages: StateFlow<List<MessageSearchResult>> = _searchQuery
        .flatMapLatest { q ->
            if (q.isBlank()) flowOf(emptyList()) else repo.searchMessages(q.trim())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _bannerDismissed = MutableStateFlow(false)
    val bannerDismissed: StateFlow<Boolean> = _bannerDismissed.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    init {
        refreshPlatformState()
    }

    fun refreshPlatformState() {
        _isDefaultSmsApp.value = DefaultSmsHelper.isDefaultSmsApp(appContext)
        _hasContactsPermission.value = container.contactsRepository.hasContactsPermission()
        _hasSmsPermission.value =
            DefaultSmsHelper.hasSendSmsPermission(appContext) && DefaultSmsHelper.hasReadSmsPermission(appContext)
        _hasPhoneStatePermission.value = DefaultSmsHelper.hasPhoneStatePermission(appContext)
        _activeSims.value = container.simManager.getActiveSims()

        if (_hasContactsPermission.value) {
            loadContacts()
        }
        if (DefaultSmsHelper.hasReadSmsPermission(appContext)) {
            syncSystemSms()
        }
        refreshStorageStats()
    }

    fun loadContacts() {
        viewModelScope.launch {
            _contacts.value = container.contactsRepository.loadContacts()
        }
    }

    fun syncSystemSms() {
        if (_isSyncingSms.value) return
        viewModelScope.launch {
            _isSyncingSms.value = true
            runCatching {
                container.systemSmsSyncManager.syncFromSystemSmsProvider()
            }.onSuccess { count ->
                if (count > 0) {
                    _uiMessage.value = "Synced $count SMS message${if (count == 1) "" else "s"}"
                }
            }
            _isSyncingSms.value = false
            refreshStorageStats()
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch(Dispatchers.IO) {
            val dbFile = appContext.getDatabasePath("lovechat_sms.db")
            val dbBytes = if (dbFile.exists()) dbFile.length() else 0L
            val attachDir = File(appContext.filesDir, "attachments")
            val attachBytes = attachDir.listFiles()?.sumOf { it.length() } ?: 0L
            _storageStats.value = StorageStats(
                totalMessages = totalMessageCount.value,
                mediaMessages = mediaMessageCount.value,
                databaseBytes = dbBytes,
                attachmentsBytes = attachBytes
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun dismissDefaultSmsBanner() {
        _bannerDismissed.value = true
    }

    fun clearUiMessage() {
        _uiMessage.value = null
    }

    fun showUiMessage(msg: String) {
        _uiMessage.value = msg
    }

    fun startOrOpenConversation(
        rawAddress: String,
        contactName: String? = null,
        contactPhotoUri: String? = null,
        onReady: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val trimmed = rawAddress.trim()
            if (trimmed.isEmpty()) return@launch
            val (lookedName, lookedPhoto) = if (contactName == null) {
                container.contactsRepository.lookupContactByNumber(trimmed)
            } else {
                contactName to contactPhotoUri
            }
            val conv = repo.getOrCreateConversation(
                rawAddress = trimmed,
                contactName = lookedName,
                contactPhotoUri = lookedPhoto
            )
            onReady(conv.id)
        }
    }

    fun togglePin(conversationId: Long) {
        viewModelScope.launch {
            val ok = repo.togglePin(conversationId)
            if (!ok) {
                _uiMessage.value = "You can pin up to 10 conversations."
            }
        }
    }

    fun setArchived(conversationId: Long, archived: Boolean) {
        viewModelScope.launch {
            repo.setArchived(conversationId, archived)
            _uiMessage.value = if (archived) "Conversation archived" else "Conversation unarchived"
        }
    }

    fun deleteConversation(conversationId: Long) {
        viewModelScope.launch {
            val conv = repo.getConversationById(conversationId)
            repo.deleteConversation(conversationId)
            container.systemSmsSyncManager.deleteSystemThread(conv?.systemThreadId)
            _uiMessage.value = "Conversation deleted locally"
            refreshStorageStats()
        }
    }

    fun setThemePreset(preset: AppThemePreset) {
        viewModelScope.launch { prefsRepo.setThemePreset(preset) }
    }

    fun setCustomThemeColors(primaryHex: Long, accentHex: Long) {
        viewModelScope.launch { prefsRepo.setCustomThemeColors(primaryHex, accentHex) }
    }

    fun saveGlobalChatCustomization(
        wallpaperPreset: ChatWallpaperPreset,
        customWallpaperUri: String?,
        incomingBubbleHex: Long?,
        outgoingBubbleHex: Long?,
        textColorHex: Long?,
        accentColorHex: Long?
    ) {
        viewModelScope.launch {
            prefsRepo.setGlobalChatLook(
                wallpaperPreset = wallpaperPreset,
                customWallpaperUri = customWallpaperUri,
                incomingBubbleHex = incomingBubbleHex,
                outgoingBubbleHex = outgoingBubbleHex,
                textColorHex = textColorHex,
                accentColorHex = accentColorHex
            )
            _uiMessage.value = "Global chat theme updated"
        }
    }

    fun setDefaultSubscriptionId(subId: Int) {
        viewModelScope.launch { prefsRepo.setDefaultSubscriptionId(subId) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setNotificationsEnabled(enabled) }
    }

    fun setNotificationSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setNotificationSoundEnabled(enabled) }
    }

    fun setNotificationVibrateEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setNotificationVibrateEnabled(enabled) }
    }

    fun setNotificationShowPreview(show: Boolean) {
        viewModelScope.launch { prefsRepo.setNotificationShowPreview(show) }
    }

    fun setDeliveryReportsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDeliveryReportsEnabled(enabled) }
    }

    fun resetAllCustomizations() {
        viewModelScope.launch {
            prefsRepo.resetAllAppearance()
            repo.resetAllCustomizations()
            _uiMessage.value = "All theme & chat customizations reset"
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as LoveChatApplication
                MainViewModel(app, app.container)
            }
        }
    }
}
