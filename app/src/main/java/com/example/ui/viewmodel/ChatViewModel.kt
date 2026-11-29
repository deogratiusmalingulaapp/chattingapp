package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.AppContainer
import com.example.LoveChatApplication
import com.example.data.local.ChatCustomizationEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.MessageWithReactions
import com.example.data.preferences.UserPreferences
import com.example.notifications.NotificationHelper
import com.example.sms.SimInfo
import com.example.sms.SmsSegmentInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(
    application: Application,
    val container: AppContainer,
    val conversationId: Long
) : AndroidViewModel(application) {

    private val repo = container.messagingRepository

    val conversation: StateFlow<ConversationEntity?> = repo.observeConversation(conversationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val messages: StateFlow<List<MessageWithReactions>> = repo.observeMessages(conversationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customization: StateFlow<ChatCustomizationEntity?> = repo.observeCustomization(conversationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val mediaMessages: StateFlow<List<MessageEntity>> = repo.observeMediaMessages(conversationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<UserPreferences> = container.preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    private val _activeSims = MutableStateFlow<List<SimInfo>>(container.simManager.getActiveSims())
    val activeSims: StateFlow<List<SimInfo>> = _activeSims.asStateFlow()

    private val _replyingTo = MutableStateFlow<MessageEntity?>(null)
    val replyingTo: StateFlow<MessageEntity?> = _replyingTo.asStateFlow()

    private val _selectedMessageIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedMessageIds: StateFlow<Set<Long>> = _selectedMessageIds.asStateFlow()

    private val _inChatSearchActive = MutableStateFlow(false)
    val inChatSearchActive: StateFlow<Boolean> = _inChatSearchActive.asStateFlow()

    private val _inChatSearchQuery = MutableStateFlow("")
    val inChatSearchQuery: StateFlow<String> = _inChatSearchQuery.asStateFlow()

    private val _highlightedMessageId = MutableStateFlow<Long?>(null)
    val highlightedMessageId: StateFlow<Long?> = _highlightedMessageId.asStateFlow()

    private val _selectedSubscriptionId = MutableStateFlow<Int?>(null)
    val selectedSubscriptionId: StateFlow<Int?> = _selectedSubscriptionId.asStateFlow()

    private val _uiFeedback = MutableStateFlow<String?>(null)
    val uiFeedback: StateFlow<String?> = _uiFeedback.asStateFlow()

    init {
        markAsRead()
        refreshSimsAndContact()
    }

    fun refreshSimsAndContact() {
        _activeSims.value = container.simManager.getActiveSims()
        viewModelScope.launch {
            val conv = repo.getConversationById(conversationId) ?: return@launch
            if (conv.preferredSubscriptionId != null) {
                _selectedSubscriptionId.value = conv.preferredSubscriptionId
            } else {
                val prefSub = container.preferencesRepository.preferencesFlow.first().defaultSubscriptionId
                if (prefSub > 0) _selectedSubscriptionId.value = prefSub
            }
            val (name, photo) = container.contactsRepository.lookupContactByNumber(conv.displayAddress)
            if (name != null || photo != null) {
                repo.refreshConversationContactInfo(conversationId, name ?: conv.contactName, photo ?: conv.contactPhotoUri)
            }
        }
    }

    fun markAsRead() {
        viewModelScope.launch {
            repo.markConversationRead(conversationId)
            val conv = repo.getConversationById(conversationId)
            container.systemSmsSyncManager.markSystemThreadRead(conv?.systemThreadId)
            NotificationHelper.cancelConversationNotification(getApplication(), conversationId)
        }
    }

    fun calculateSegments(text: String): SmsSegmentInfo =
        container.smsSenderService.calculateSegments(text)

    fun sendTextMessage(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val conv = repo.getConversationById(conversationId) ?: return@launch
            val prefs = container.preferencesRepository.preferencesFlow.first()
            val subId = _selectedSubscriptionId.value
                ?: conv.preferredSubscriptionId
                ?: prefs.defaultSubscriptionId.takeIf { it > 0 }
                ?: _activeSims.value.firstOrNull()?.subscriptionId

            val reply = _replyingTo.value
            val replySender = if (reply != null) {
                if (reply.isIncoming) (conv.contactName ?: conv.displayAddress) else "You"
            } else null

            _replyingTo.value = null
            container.smsSenderService.sendSms(
                conversationId = conversationId,
                recipientAddress = conv.displayAddress,
                body = clean,
                subscriptionId = subId,
                requestDeliveryReport = prefs.deliveryReportsEnabled,
                quotedMessageId = reply?.id,
                quotedSenderName = replySender,
                quotedBodySnippet = reply?.body?.take(120)
            )
        }
    }

    fun sendMediaMessage(text: String, attachmentUri: Uri, mimeType: String?) {
        viewModelScope.launch {
            val conv = repo.getConversationById(conversationId) ?: return@launch
            val prefs = container.preferencesRepository.preferencesFlow.first()
            val subId = _selectedSubscriptionId.value
                ?: conv.preferredSubscriptionId
                ?: prefs.defaultSubscriptionId.takeIf { it > 0 }
                ?: _activeSims.value.firstOrNull()?.subscriptionId

            val reply = _replyingTo.value
            val replySender = if (reply != null) {
                if (reply.isIncoming) (conv.contactName ?: conv.displayAddress) else "You"
            } else null

            _replyingTo.value = null
            container.smsSenderService.sendMms(
                conversationId = conversationId,
                recipientAddress = conv.displayAddress,
                body = text.trim(),
                attachmentUri = attachmentUri,
                attachmentMimeType = mimeType,
                subscriptionId = subId,
                quotedMessageId = reply?.id,
                quotedSenderName = replySender,
                quotedBodySnippet = reply?.body?.take(120)
            )
        }
    }

    fun retryMessage(messageId: Long) {
        viewModelScope.launch {
            val prefs = container.preferencesRepository.preferencesFlow.first()
            container.smsSenderService.retryMessage(messageId, prefs.deliveryReportsEnabled)
        }
    }

    fun setSelectedSim(subId: Int?) {
        _selectedSubscriptionId.value = subId
        viewModelScope.launch {
            repo.setPreferredSim(conversationId, subId)
        }
    }

    fun startReply(message: MessageEntity) {
        _replyingTo.value = message
        _selectedMessageIds.value = emptySet()
    }

    fun cancelReply() {
        _replyingTo.value = null
    }

    fun toggleReaction(messageId: Long, emoji: String) {
        viewModelScope.launch {
            repo.toggleReaction(messageId, emoji)
        }
    }

    fun toggleSelection(messageId: Long) {
        val current = _selectedMessageIds.value.toMutableSet()
        if (!current.add(messageId)) current.remove(messageId)
        _selectedMessageIds.value = current
    }

    fun selectAllMessages() {
        _selectedMessageIds.value = messages.value.map { it.message.id }.toSet()
    }

    fun clearSelection() {
        _selectedMessageIds.value = emptySet()
    }

    fun deleteSelectedMessages() {
        val ids = _selectedMessageIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repo.deleteMessages(conversationId, ids)
            _selectedMessageIds.value = emptySet()
            _uiFeedback.value = "Deleted ${ids.size} message${if (ids.size == 1) "" else "s"} from device"
        }
    }

    fun toggleInChatSearch() {
        val next = !_inChatSearchActive.value
        _inChatSearchActive.value = next
        if (!next) _inChatSearchQuery.value = ""
    }

    fun updateInChatSearchQuery(q: String) {
        _inChatSearchQuery.value = q
    }

    fun highlightMessage(messageId: Long?) {
        _highlightedMessageId.value = messageId
    }

    fun saveDraft(text: String) {
        viewModelScope.launch {
            repo.updateDraft(conversationId, text)
        }
    }

    fun togglePin() {
        viewModelScope.launch {
            val ok = repo.togglePin(conversationId)
            if (!ok) _uiFeedback.value = "Maximum of 10 pinned chats reached"
        }
    }

    fun setArchived(archived: Boolean) {
        viewModelScope.launch {
            repo.setArchived(conversationId, archived)
        }
    }

    fun saveCustomization(customization: ChatCustomizationEntity) {
        viewModelScope.launch {
            repo.saveCustomization(customization)
            _uiFeedback.value = "Chat theme saved"
        }
    }

    fun resetCustomization() {
        viewModelScope.launch {
            repo.resetConversationCustomization(conversationId)
            _uiFeedback.value = "Chat reset to default theme"
        }
    }

    fun clearFeedback() {
        _uiFeedback.value = null
    }

    companion object {
        fun factory(conversationId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as LoveChatApplication
                ChatViewModel(app, app.container, conversationId)
            }
        }
    }
}
