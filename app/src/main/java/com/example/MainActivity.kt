package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.DataUiState
import com.example.data.GeminiChatService
import com.example.data.NexAiRepository
import com.example.data.configureAppCheck
import com.example.ui.NexAiViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.performSignOut
import com.example.ui.chat.ChatScreen
import com.example.ui.components.NexAiAvatar
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.history.HistoryScreen
import com.example.ui.support.SupportScreen
import com.example.ui.theme.NexAiTheme
import com.example.ui.theme.NexBackground
import com.example.ui.theme.NexCyan
import com.example.ui.theme.NexPrimary
import com.example.ui.theme.NexPrimaryContainer
import com.example.ui.theme.NexSurface
import com.example.ui.theme.NexTextMuted
import com.example.ui.theme.NexWhite
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class NexTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    CHAT("Chat", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_chat"),
    HISTORY("History", Icons.Rounded.History, Icons.Outlined.History, "nav_history"),
    SUPPORT("Support", Icons.Rounded.SupportAgent, Icons.Outlined.SupportAgent, "nav_support"),
    DASHBOARD("Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // MUST run before setContent, ViewModels, or any Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            NexAiTheme {
                NexAppRoot()
            }
        }
    }
}

@Composable
private fun NexAppRoot() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            NexMainApp(
                currentUserId = user.uid,
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email.orEmpty(),
            )
        }
    }
}

@Composable
private fun NexMainApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: NexAiViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NexAiViewModel(
                    repository = NexAiRepository(db),
                    geminiService = GeminiChatService(),
                    currentUserId = currentUserId,
                    currentUserDisplayName = userDisplayName,
                    currentUserEmail = userEmail,
                )
            }
        },
    )

    var selectedTab by rememberSaveable { mutableStateOf(NexTab.CHAT) }
    val snackbarHostState = remember { SnackbarHostState() }

    val businessProfileState by viewModel.businessProfile.collectAsStateWithLifecycle()
    val productsState by viewModel.products.collectAsStateWithLifecycle()
    val faqsState by viewModel.faqs.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversations.collectAsStateWithLifecycle()
    val ticketsState by viewModel.tickets.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val isSending by viewModel.isSending.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    if (selectedTab != NexTab.CHAT) {
        BackHandler { selectedTab = NexTab.CHAT }
    }

    val businessProfile = (businessProfileState as? DataUiState.Success)?.data
    val productCount = (productsState as? DataUiState.Success)?.data?.size ?: 0
    val faqCount = (faqsState as? DataUiState.Success)?.data?.size ?: 0

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(NexBackground),
    ) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            containerColor = NexBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = NexSurface,
                        tonalElevation = 0.dp,
                    ) {
                        NexTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NexCyan,
                                    selectedTextColor = NexWhite,
                                    indicatorColor = NexPrimaryContainer,
                                    unselectedIconColor = NexTextMuted,
                                    unselectedTextColor = NexTextMuted,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = NexSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets(0, 0, 0, 0)),
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        NexAiAvatar(size = 40.dp)
                        Spacer(modifier = Modifier.height(16.dp))
                        NexTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NexCyan,
                                    selectedTextColor = NexWhite,
                                    indicatorColor = NexPrimaryContainer,
                                    unselectedIconColor = NexTextMuted,
                                    unselectedTextColor = NexTextMuted,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxSize()
                            .background(Color(0xFF1D2F52))
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    Crossfade(targetState = selectedTab, label = "tab_crossfade") { tab ->
                        when (tab) {
                            NexTab.CHAT -> ChatScreen(
                                businessProfile = businessProfile,
                                productCount = productCount,
                                faqCount = faqCount,
                                messages = activeMessages,
                                selectedLanguage = selectedLanguage,
                                isSending = isSending,
                                streamingReply = streamingReply,
                                chatError = chatError,
                                onLanguageSelected = viewModel::setLanguage,
                                onSendMessage = { viewModel.sendMessage(it) },
                                onRetry = viewModel::retryLastMessage,
                                onNewChat = viewModel::startNewChat,
                                onHumanSupportClick = { selectedTab = NexTab.SUPPORT },
                                onMessageCopied = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Copied to clipboard")
                                    }
                                },
                            )
                            NexTab.HISTORY -> HistoryScreen(
                                conversationsState = conversationsState,
                                activeConversationId = activeConversationId,
                                onOpenConversation = { conv ->
                                    viewModel.openConversation(conv)
                                    selectedTab = NexTab.CHAT
                                },
                                onDeleteConversation = viewModel::deleteConversation,
                                onNewChatClick = {
                                    viewModel.startNewChat()
                                    selectedTab = NexTab.CHAT
                                },
                            )
                            NexTab.SUPPORT -> SupportScreen(
                                businessProfile = businessProfile,
                                ticketsState = ticketsState,
                                defaultCustomerName = userDisplayName,
                                defaultContact = userEmail,
                                defaultLanguage = selectedLanguage,
                                activeConversationId = activeConversationId,
                                onSubmitTicket = { subj, msg, name, contact, lang, convId, done ->
                                    viewModel.submitSupportTicket(subj, msg, name, contact, lang, convId, done)
                                },
                            )
                            NexTab.DASHBOARD -> DashboardScreen(
                                businessProfile = businessProfile,
                                userEmail = userEmail,
                                productsState = productsState,
                                faqsState = faqsState,
                                conversationsState = conversationsState,
                                ticketsState = ticketsState,
                                onSaveBusinessProfile = { name, tag, phone, email, lang, done ->
                                    viewModel.saveBusinessProfile(name, tag, phone, email, lang, done)
                                },
                                onSaveProduct = { id, name, price, currency, cat, desc, avail, done ->
                                    viewModel.saveProduct(id, name, price, currency, cat, desc, avail, done)
                                },
                                onDeleteProduct = viewModel::deleteProduct,
                                onSaveFaq = { id, q, a, lang, done ->
                                    viewModel.saveFaq(id, q, a, lang, done)
                                },
                                onDeleteFaq = viewModel::deleteFaq,
                                onUpdateTicketStatus = viewModel::updateTicketStatus,
                                onDeleteTicket = viewModel::deleteSupportTicket,
                                onSignOutClick = {
                                    performSignOut(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
