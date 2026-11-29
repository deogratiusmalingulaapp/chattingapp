package com.example

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.notifications.NotificationHelper
import com.example.sms.DefaultSmsHelper
import com.example.ui.components.BottomNavTab
import com.example.ui.navigation.AboutRoute
import com.example.ui.navigation.ArchivedRoute
import com.example.ui.navigation.ChatCustomizationRoute
import com.example.ui.navigation.ChatRoute
import com.example.ui.navigation.ContactDetailsRoute
import com.example.ui.navigation.ContactsRoute
import com.example.ui.navigation.InboxRoute
import com.example.ui.navigation.NewMessageRoute
import com.example.ui.navigation.NotificationSettingsRoute
import com.example.ui.navigation.PinnedRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.SimSelectionRoute
import com.example.ui.navigation.SplashRoute
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.ArchivedConversationsScreen
import com.example.ui.screens.ChatCustomizationScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ContactDetailsScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.NewMessageScreen
import com.example.ui.screens.NotificationSettingsScreen
import com.example.ui.screens.PinnedConversationsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SimSelectionScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.LoveChatTheme
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope

sealed interface DeepLinkTarget {
    data class OpenConversation(val conversationId: Long) : DeepLinkTarget
    data class ComposeSms(val address: String?, val body: String?) : DeepLinkTarget
}

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels { MainViewModel.Factory }
    private val pendingDeepLink = MutableStateFlow<DeepLinkTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseIntent(intent)

        setContent {
            val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
            LoveChatTheme(
                themePreset = prefs.themePreset,
                customPrimaryColor = Color(prefs.customPrimaryColorHex.toInt()),
                customAccentColor = Color(prefs.customAccentColorHex.toInt())
            ) {
                LoveChatNavGraph(
                    mainViewModel = mainViewModel,
                    pendingDeepLinkFlow = pendingDeepLink,
                    onConsumeDeepLink = { pendingDeepLink.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        mainViewModel.refreshPlatformState()
    }

    private fun parseIntent(intent: Intent?) {
        if (intent == null) return
        val convId = intent.getLongExtra(NotificationHelper.EXTRA_CONVERSATION_ID, -1L)
        if (convId > 0L) {
            pendingDeepLink.value = DeepLinkTarget.OpenConversation(convId)
            return
        }
        val action = intent.action
        if (action == Intent.ACTION_SENDTO || action == Intent.ACTION_SEND || action == Intent.ACTION_VIEW) {
            val uri = intent.data
            val address = uri?.schemeSpecificPart?.substringBefore("?")?.trim()
            val body = intent.getStringExtra("sms_body") ?: intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!address.isNullOrBlank() || !body.isNullOrBlank()) {
                pendingDeepLink.value = DeepLinkTarget.ComposeSms(address, body)
            }
        }
    }
}

@Composable
private fun LoveChatNavGraph(
    mainViewModel: MainViewModel,
    pendingDeepLinkFlow: MutableStateFlow<DeepLinkTarget?>,
    onConsumeDeepLink: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()

    val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
    val inboxConversations by mainViewModel.inboxConversations.collectAsStateWithLifecycle()
    val pinnedConversations by mainViewModel.pinnedConversations.collectAsStateWithLifecycle()
    val archivedConversations by mainViewModel.archivedConversations.collectAsStateWithLifecycle()
    val isDefaultSmsApp by mainViewModel.isDefaultSmsApp.collectAsStateWithLifecycle()
    val hasSmsPermission by mainViewModel.hasSmsPermission.collectAsStateWithLifecycle()
    val hasContactsPermission by mainViewModel.hasContactsPermission.collectAsStateWithLifecycle()
    val hasPhoneStatePermission by mainViewModel.hasPhoneStatePermission.collectAsStateWithLifecycle()
    val activeSims by mainViewModel.activeSims.collectAsStateWithLifecycle()
    val contacts by mainViewModel.contacts.collectAsStateWithLifecycle()
    val isSyncing by mainViewModel.isSyncingSms.collectAsStateWithLifecycle()
    val searchQuery by mainViewModel.searchQuery.collectAsStateWithLifecycle()
    val searchedConversations by mainViewModel.searchedConversations.collectAsStateWithLifecycle()
    val searchedMessages by mainViewModel.searchedMessages.collectAsStateWithLifecycle()
    val storageStats by mainViewModel.storageStats.collectAsStateWithLifecycle()
    val bannerDismissed by mainViewModel.bannerDismissed.collectAsStateWithLifecycle()
    val uiMessage by mainViewModel.uiMessage.collectAsStateWithLifecycle()
    val deepLink by pendingDeepLinkFlow.collectAsStateWithLifecycle()

    LaunchedEffect(uiMessage) {
        uiMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            mainViewModel.clearUiMessage()
        }
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        mainViewModel.refreshPlatformState()
    }

    val singleContactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        mainViewModel.refreshPlatformState()
    }

    val singlePhoneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        mainViewModel.refreshPlatformState()
    }

    val defaultSmsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        mainViewModel.refreshPlatformState()
        // After default SMS role check, request core runtime permissions if still missing
        if (!DefaultSmsHelper.hasSendSmsPermission(context) ||
            !DefaultSmsHelper.hasReadSmsPermission(context)
        ) {
            permissionsLauncher.launch(DefaultSmsHelper.requiredCorePermissions())
        }
    }

    fun requestDefaultSmsRole() {
        runCatching {
            defaultSmsLauncher.launch(DefaultSmsHelper.buildRequestDefaultSmsIntent(context))
        }.onFailure {
            Toast.makeText(context, "Unable to open Default SMS selector", Toast.LENGTH_SHORT).show()
        }
    }

    fun navigateBottomTab(tab: BottomNavTab) {
        val targetRoute: Any = when (tab) {
            BottomNavTab.CHATS -> InboxRoute
            BottomNavTab.CONTACTS -> ContactsRoute
            BottomNavTab.SEARCH -> SearchRoute
            BottomNavTab.SETTINGS -> SettingsRoute
        }
        navController.navigate(targetRoute) {
            popUpTo(InboxRoute) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(deepLink) {
        val target = deepLink ?: return@LaunchedEffect
        when (target) {
            is DeepLinkTarget.OpenConversation -> {
                navController.navigate(ChatRoute(conversationId = target.conversationId)) {
                    launchSingleTop = true
                }
            }
            is DeepLinkTarget.ComposeSms -> {
                if (!target.address.isNullOrBlank() && target.body.isNullOrBlank()) {
                    mainViewModel.startOrOpenConversation(target.address) { convId ->
                        navController.navigate(ChatRoute(conversationId = convId))
                    }
                } else {
                    navController.navigate(
                        NewMessageRoute(
                            initialAddress = target.address,
                            forwardText = target.body
                        )
                    )
                }
            }
        }
        onConsumeDeepLink()
    }

    NavHost(
        navController = navController,
        startDestination = SplashRoute,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() }
    ) {
        composable<SplashRoute> {
            SplashScreen(
                onFinished = {
                    navController.navigate(InboxRoute) {
                        popUpTo(SplashRoute) { inclusive = true }
                    }
                }
            )
        }

        composable<InboxRoute> {
            InboxScreen(
                inboxConversations = inboxConversations,
                pinnedConversations = pinnedConversations,
                archivedConversations = archivedConversations,
                isDefaultSmsApp = isDefaultSmsApp,
                hasSmsPermission = hasSmsPermission,
                bannerDismissed = bannerDismissed,
                isSyncing = isSyncing,
                onRequestDefaultSms = ::requestDefaultSmsRole,
                onRequestPermissions = {
                    permissionsLauncher.launch(DefaultSmsHelper.requiredCorePermissions())
                },
                onDismissBanner = mainViewModel::dismissDefaultSmsBanner,
                onSyncSms = mainViewModel::syncSystemSms,
                onOpenConversation = { convId ->
                    navController.navigate(ChatRoute(conversationId = convId))
                },
                onNewMessage = {
                    navController.navigate(NewMessageRoute())
                },
                onNavigateTab = ::navigateBottomTab,
                onOpenPinnedScreen = { navController.navigate(PinnedRoute) },
                onOpenArchivedScreen = { navController.navigate(ArchivedRoute) },
                onOpenCustomizeGlobal = { navController.navigate(ChatCustomizationRoute(conversationId = -1L)) },
                onOpenCustomizeChat = { convId ->
                    navController.navigate(ChatCustomizationRoute(conversationId = convId))
                },
                onTogglePin = mainViewModel::togglePin,
                onSetArchived = mainViewModel::setArchived,
                onDeleteConversation = mainViewModel::deleteConversation
            )
        }

        composable<ChatRoute> { entry ->
            val route = entry.toRoute<ChatRoute>()
            val chatViewModel: ChatViewModel = viewModel(
                key = "chat_${route.conversationId}",
                factory = ChatViewModel.factory(route.conversationId)
            )
            ChatScreen(
                viewModel = chatViewModel,
                scrollToMessageId = route.scrollToMessageId,
                onBack = { navController.popBackStack() },
                onOpenContactDetails = { convId ->
                    navController.navigate(ContactDetailsRoute(conversationId = convId))
                },
                onOpenCustomizeChat = { convId ->
                    navController.navigate(ChatCustomizationRoute(conversationId = convId))
                },
                onForwardText = { text ->
                    navController.navigate(NewMessageRoute(forwardText = text))
                },
                onDeleteConversation = {
                    mainViewModel.deleteConversation(route.conversationId)
                    navController.popBackStack()
                }
            )
        }

        composable<NewMessageRoute> { entry ->
            val route = entry.toRoute<NewMessageRoute>()
            NewMessageScreen(
                contacts = contacts,
                activeSims = activeSims,
                defaultSimId = prefs.defaultSubscriptionId,
                initialAddress = route.initialAddress,
                forwardText = route.forwardText,
                onBack = { navController.popBackStack() },
                onOpenChat = { address, name, photoUri, initialBody, simId ->
                    mainViewModel.startOrOpenConversation(address, name, photoUri) { convId ->
                        if (!initialBody.isNullOrBlank()) {
                            (context.applicationContext as LoveChatApplication).let { app ->
                                app.container.let { container ->
                                    (context as? ComponentActivity)?.lifecycleScope?.launch {
                                        if (simId != null) {
                                            container.messagingRepository.setPreferredSim(convId, simId)
                                        }
                                        container.smsSenderService.sendSms(
                                            conversationId = convId,
                                            recipientAddress = address,
                                            body = initialBody,
                                            subscriptionId = simId,
                                            requestDeliveryReport = prefs.deliveryReportsEnabled
                                        )
                                    }
                                }
                            }
                        } else if (simId != null) {
                            (context.applicationContext as LoveChatApplication).let { app ->
                                (context as? ComponentActivity)?.lifecycleScope?.launch {
                                    app.container.messagingRepository.setPreferredSim(convId, simId)
                                }
                            }
                        }
                        navController.navigate(ChatRoute(conversationId = convId)) {
                            popUpTo<NewMessageRoute> { inclusive = true }
                        }
                    }
                }
            )
        }

        composable<ContactsRoute> {
            ContactsScreen(
                contacts = contacts,
                hasContactsPermission = hasContactsPermission,
                onRequestContactsPermission = {
                    singleContactsLauncher.launch(Manifest.permission.READ_CONTACTS)
                },
                onSelectContact = { contact ->
                    mainViewModel.startOrOpenConversation(
                        rawAddress = contact.phoneNumber,
                        contactName = contact.name,
                        contactPhotoUri = contact.photoUri
                    ) { convId ->
                        navController.navigate(ChatRoute(conversationId = convId))
                    }
                },
                onNewMessage = { navController.navigate(NewMessageRoute()) },
                onNavigateTab = ::navigateBottomTab
            )
        }

        composable<ContactDetailsRoute> { entry ->
            val route = entry.toRoute<ContactDetailsRoute>()
            val chatViewModel: ChatViewModel = viewModel(
                key = "details_${route.conversationId}",
                factory = ChatViewModel.factory(route.conversationId)
            )
            val conv by chatViewModel.conversation.collectAsStateWithLifecycle()
            val media by chatViewModel.mediaMessages.collectAsStateWithLifecycle()

            ContactDetailsScreen(
                conversation = conv,
                mediaMessages = media,
                activeSims = activeSims,
                onBack = { navController.popBackStack() },
                onCustomizeChat = {
                    navController.navigate(ChatCustomizationRoute(conversationId = route.conversationId))
                },
                onSelectPreferredSim = { subId -> chatViewModel.setSelectedSim(subId) },
                onTogglePin = { chatViewModel.togglePin() },
                onToggleArchive = {
                    val current = conv?.isArchived ?: false
                    chatViewModel.setArchived(!current)
                },
                onDeleteConversation = {
                    mainViewModel.deleteConversation(route.conversationId)
                    navController.popBackStack(InboxRoute, inclusive = false)
                }
            )
        }

        composable<SearchRoute> {
            SearchScreen(
                query = searchQuery,
                onQueryChange = mainViewModel::updateSearchQuery,
                matchedMessages = searchedMessages,
                matchedConversations = searchedConversations,
                contacts = contacts,
                onOpenMessageResult = { convId, msgId ->
                    navController.navigate(ChatRoute(conversationId = convId, scrollToMessageId = msgId))
                },
                onOpenConversation = { convId ->
                    navController.navigate(ChatRoute(conversationId = convId))
                },
                onOpenContact = { contact ->
                    mainViewModel.startOrOpenConversation(
                        rawAddress = contact.phoneNumber,
                        contactName = contact.name,
                        contactPhotoUri = contact.photoUri
                    ) { convId ->
                        navController.navigate(ChatRoute(conversationId = convId))
                    }
                },
                onNewMessage = { navController.navigate(NewMessageRoute()) },
                onNavigateTab = ::navigateBottomTab
            )
        }

        composable<PinnedRoute> {
            PinnedConversationsScreen(
                pinnedConversations = pinnedConversations,
                onBack = { navController.popBackStack() },
                onOpenConversation = { convId ->
                    navController.navigate(ChatRoute(conversationId = convId))
                },
                onTogglePin = mainViewModel::togglePin
            )
        }

        composable<ArchivedRoute> {
            ArchivedConversationsScreen(
                archivedConversations = archivedConversations,
                onBack = { navController.popBackStack() },
                onOpenConversation = { convId ->
                    navController.navigate(ChatRoute(conversationId = convId))
                },
                onUnarchive = { convId -> mainViewModel.setArchived(convId, false) },
                onDelete = mainViewModel::deleteConversation
            )
        }

        composable<ChatCustomizationRoute> { entry ->
            val route = entry.toRoute<ChatCustomizationRoute>()
            if (route.conversationId > 0L) {
                val chatViewModel: ChatViewModel = viewModel(
                    key = "custom_${route.conversationId}",
                    factory = ChatViewModel.factory(route.conversationId)
                )
                val conv by chatViewModel.conversation.collectAsStateWithLifecycle()
                val custom by chatViewModel.customization.collectAsStateWithLifecycle()
                ChatCustomizationScreen(
                    conversationId = route.conversationId,
                    conversationTitle = conv?.contactName ?: conv?.displayAddress,
                    existingCustomization = custom,
                    globalPrefs = prefs,
                    onBack = { navController.popBackStack() },
                    onSavePerChat = chatViewModel::saveCustomization,
                    onResetPerChat = chatViewModel::resetCustomization,
                    onSaveGlobal = { _, _, _, _, _, _ -> },
                    onResetGlobal = {}
                )
            } else {
                ChatCustomizationScreen(
                    conversationId = -1L,
                    conversationTitle = null,
                    existingCustomization = null,
                    globalPrefs = prefs,
                    onBack = { navController.popBackStack() },
                    onSavePerChat = {},
                    onResetPerChat = {},
                    onSaveGlobal = mainViewModel::saveGlobalChatCustomization,
                    onResetGlobal = mainViewModel::resetAllCustomizations
                )
            }
        }

        composable<SimSelectionRoute> {
            SimSelectionScreen(
                activeSims = activeSims,
                defaultSubId = prefs.defaultSubscriptionId,
                hasPhoneStatePermission = hasPhoneStatePermission,
                onRequestPhonePermission = {
                    singlePhoneLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                },
                onSelectDefaultSim = mainViewModel::setDefaultSubscriptionId,
                onBack = { navController.popBackStack() }
            )
        }

        composable<NotificationSettingsRoute> {
            NotificationSettingsScreen(
                prefs = prefs,
                onToggleEnabled = mainViewModel::setNotificationsEnabled,
                onToggleSound = mainViewModel::setNotificationSoundEnabled,
                onToggleVibrate = mainViewModel::setNotificationVibrateEnabled,
                onTogglePreview = mainViewModel::setNotificationShowPreview,
                onToggleDeliveryReports = mainViewModel::setDeliveryReportsEnabled,
                onBack = { navController.popBackStack() }
            )
        }

        composable<SettingsRoute> {
            SettingsScreen(
                prefs = prefs,
                isDefaultSmsApp = isDefaultSmsApp,
                activeSims = activeSims,
                storageStats = storageStats,
                onRequestDefaultSms = ::requestDefaultSmsRole,
                onSelectThemePreset = mainViewModel::setThemePreset,
                onSetCustomThemeColors = mainViewModel::setCustomThemeColors,
                onOpenChatCustomization = {
                    navController.navigate(ChatCustomizationRoute(conversationId = -1L))
                },
                onOpenNotificationSettings = {
                    navController.navigate(NotificationSettingsRoute)
                },
                onOpenSimSelection = {
                    navController.navigate(SimSelectionRoute)
                },
                onSyncSystemSms = mainViewModel::syncSystemSms,
                onResetCustomization = mainViewModel::resetAllCustomizations,
                onOpenAbout = { navController.navigate(AboutRoute) },
                onNewMessage = { navController.navigate(NewMessageRoute()) },
                onNavigateTab = ::navigateBottomTab
            )
        }

        composable<AboutRoute> {
            AboutScreen(onBack = { navController.popBackStack() })
        }
    }
}
