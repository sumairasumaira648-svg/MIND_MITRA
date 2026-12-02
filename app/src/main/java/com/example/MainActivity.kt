package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.UserEntity
import com.example.data.model.SupportedLanguage
import com.example.di.MindMitraContainer
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BreathingScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.MoodTrackerScreen
import com.example.ui.screens.PlayZoneScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.VoiceCallScreen
import com.example.ui.theme.MindMitraTheme
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.WellnessViewModel

private object MindMitraRoutes {
    const val DASHBOARD = "dashboard"
    const val CHAT = "chat"
    const val MOOD = "mood"
    const val JOURNAL = "journal"
    const val PROFILE = "profile"
    const val BREATHING = "breathing"
    const val VOICE_CALL = "voice_call"
    const val PLAY_ZONE = "play_zone"
}

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topLevelDestinations = listOf(
    NavDestination(MindMitraRoutes.DASHBOARD, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination(MindMitraRoutes.CHAT, "Chat", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    NavDestination(MindMitraRoutes.MOOD, "Mood", Icons.Rounded.Mood, Icons.Outlined.Mood),
    NavDestination(MindMitraRoutes.JOURNAL, "Journal", Icons.Rounded.AutoStories, Icons.Outlined.AutoStories),
    NavDestination(MindMitraRoutes.PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.PersonOutline)
)

class MainActivity : ComponentActivity() {
    private val container by lazy { MindMitraContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.Factory(container.authRepository)
            )
            val isInitialized by authViewModel.isInitialized.collectAsStateWithLifecycle()
            val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()
            val darkMode by authViewModel.darkMode.collectAsStateWithLifecycle()
            val authStatus by authViewModel.status.collectAsStateWithLifecycle()
            val codePreview by authViewModel.verificationCodePreview.collectAsStateWithLifecycle()
            val welcomeToast by authViewModel.welcomeToast.collectAsStateWithLifecycle()

            MindMitraTheme(darkTheme = darkMode) {
                when {
                    !isInitialized -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    currentUser == null -> {
                        AuthScreen(
                            status = authStatus,
                            verificationCodePreview = codePreview,
                            onLogin = authViewModel::login,
                            onSignUp = authViewModel::signUp,
                            onRequestPasswordReset = authViewModel::requestPasswordReset,
                            onResetPassword = authViewModel::resetPassword,
                            onClearStatus = authViewModel::clearStatus
                        )
                    }
                    else -> {
                        val user = currentUser!!
                        key(user.id) {
                            MindMitraAuthenticatedShell(
                                user = user,
                                container = container,
                                authViewModel = authViewModel,
                                darkMode = darkMode,
                                welcomeToast = welcomeToast
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            container.voiceCallManager.release()
        }
    }
}

@Composable
private fun MindMitraAuthenticatedShell(
    user: UserEntity,
    container: MindMitraContainer,
    authViewModel: AuthViewModel,
    darkMode: Boolean,
    welcomeToast: String?
) {
    val wellnessViewModel: WellnessViewModel = viewModel(
        key = "wellness_${user.id}",
        factory = WellnessViewModel.Factory(
            userId = user.id,
            repository = container.wellnessRepository,
            voiceCallManager = container.voiceCallManager
        )
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MindMitraRoutes.DASHBOARD

    val snackbarHostState = remember { SnackbarHostState() }
    val uiMessage by wellnessViewModel.uiMessage.collectAsStateWithLifecycle()
    val authStatus by authViewModel.status.collectAsStateWithLifecycle()
    val codePreview by authViewModel.verificationCodePreview.collectAsStateWithLifecycle()

    LaunchedEffect(welcomeToast) {
        if (!welcomeToast.isNullOrBlank()) {
            snackbarHostState.showSnackbar(welcomeToast)
            authViewModel.consumeWelcomeToast()
        }
    }

    LaunchedEffect(uiMessage) {
        if (!uiMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(uiMessage!!)
            wellnessViewModel.consumeUiMessage()
        }
    }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val sessions by wellnessViewModel.chatSessions.collectAsStateWithLifecycle()
    val activeSessionId by wellnessViewModel.activeSessionId.collectAsStateWithLifecycle()
    val messages by wellnessViewModel.activeMessages.collectAsStateWithLifecycle()
    val isSending by wellnessViewModel.isSendingMessage.collectAsStateWithLifecycle()
    val chatLangOverride by wellnessViewModel.selectedChatLanguage.collectAsStateWithLifecycle()
    val aiMemories by wellnessViewModel.aiMemories.collectAsStateWithLifecycle()
    val moodEntries by wellnessViewModel.moodEntries.collectAsStateWithLifecycle()
    val todayMood by wellnessViewModel.todayMood.collectAsStateWithLifecycle()
    val moodInsights by wellnessViewModel.moodInsights.collectAsStateWithLifecycle()
    val journalEntries by wellnessViewModel.journalEntries.collectAsStateWithLifecycle()
    val isSummarizing by wellnessViewModel.isSummarizingJournal.collectAsStateWithLifecycle()
    val completedChallengesToday by wellnessViewModel.completedChallengesToday.collectAsStateWithLifecycle()
    val allCompletedChallenges by wellnessViewModel.allCompletedChallenges.collectAsStateWithLifecycle()
    val gameStats by wellnessViewModel.gameStats.collectAsStateWithLifecycle()

    val voiceHistory by wellnessViewModel.voiceTranscriptHistory.collectAsStateWithLifecycle()
    val isMicMuted by wellnessViewModel.isVoiceMicMuted.collectAsStateWithLifecycle()
    val isSpeakerMuted by wellnessViewModel.isVoiceSpeakerMuted.collectAsStateWithLifecycle()
    val voiceLastEmotion by wellnessViewModel.voiceLastEmotion.collectAsStateWithLifecycle()
    val voiceCrisisTriggered by wellnessViewModel.voiceCrisisTriggered.collectAsStateWithLifecycle()

    val effectiveLanguage = chatLangOverride ?: SupportedLanguage.fromCode(user.preferredLanguage)
    val isSecondaryFullScreen = currentRoute in setOf(
        MindMitraRoutes.BREATHING,
        MindMitraRoutes.VOICE_CALL,
        MindMitraRoutes.PLAY_ZONE
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp
        val showBottomNav = !useNavRail && !isSecondaryFullScreen

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showBottomNav) {
                    NavigationBar(
                        modifier = Modifier.navigationBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail && !isSecondaryFullScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = MindMitraRoutes.DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(MindMitraRoutes.DASHBOARD) {
                        DashboardScreen(
                            user = user,
                            todayMood = todayMood,
                            moodEntries = moodEntries,
                            moodInsights = moodInsights,
                            recentSessions = sessions,
                            journalEntries = journalEntries,
                            completedChallengesToday = completedChallengesToday,
                            allCompletedChallengesCount = allCompletedChallenges.size,
                            gameStats = gameStats,
                            suggestions = wellnessViewModel.dailySuggestionsFor(todayMood),
                            onQuickLogMood = { mood -> wellnessViewModel.logMood(mood, "") },
                            onToggleChallenge = wellnessViewModel::toggleDailyChallenge,
                            onOpenChat = { sessionId ->
                                if (sessionId != null) wellnessViewModel.selectSession(sessionId)
                                else wellnessViewModel.startNewSession()
                                navigateTab(MindMitraRoutes.CHAT)
                            },
                            onOpenVoiceCall = { navController.navigate(MindMitraRoutes.VOICE_CALL) },
                            onOpenPlayZone = { navController.navigate(MindMitraRoutes.PLAY_ZONE) },
                            onOpenMoodTracker = { navigateTab(MindMitraRoutes.MOOD) },
                            onOpenJournal = { navigateTab(MindMitraRoutes.JOURNAL) },
                            onOpenBreathing = { navController.navigate(MindMitraRoutes.BREATHING) },
                            onOpenProfile = { navigateTab(MindMitraRoutes.PROFILE) }
                        )
                    }

                    composable(MindMitraRoutes.CHAT) {
                        ChatScreen(
                            user = user,
                            sessions = sessions,
                            activeSessionId = activeSessionId,
                            messages = messages,
                            isSending = isSending,
                            isPlaceholderMode = wellnessViewModel.isAiPlaceholderMode,
                            placeholderNotice = wellnessViewModel.aiPlaceholderNotice,
                            activeLanguage = effectiveLanguage,
                            onSelectLanguage = { lang ->
                                wellnessViewModel.setChatLanguageOverride(lang)
                                authViewModel.updatePreferredLanguage(user.id, lang)
                            },
                            onUpdateAvatar = { cfg -> authViewModel.updateAvatarConfig(user.id, cfg) },
                            onOpenVoiceCall = { navController.navigate(MindMitraRoutes.VOICE_CALL) },
                            onSelectSession = wellnessViewModel::selectSession,
                            onNewSession = { wellnessViewModel.startNewSession() },
                            onDeleteSession = wellnessViewModel::deleteSession,
                            onSendMessage = wellnessViewModel::sendMessage,
                            onReactToMessage = wellnessViewModel::reactToMessage,
                            onCorrectEmotion = wellnessViewModel::correctMessageEmotion
                        )
                    }

                    composable(MindMitraRoutes.MOOD) {
                        MoodTrackerScreen(
                            moodEntries = moodEntries,
                            insights = moodInsights,
                            onLogMood = wellnessViewModel::logMood,
                            onDeleteMood = wellnessViewModel::deleteMood,
                            onExploreInChat = { prompt ->
                                wellnessViewModel.startNewSession(prompt)
                                navigateTab(MindMitraRoutes.CHAT)
                            },
                            onOpenJournal = { navigateTab(MindMitraRoutes.JOURNAL) }
                        )
                    }

                    composable(MindMitraRoutes.JOURNAL) {
                        JournalScreen(
                            entries = journalEntries,
                            preferredLanguage = effectiveLanguage,
                            isSummarizing = isSummarizing,
                            isPlaceholderMode = wellnessViewModel.isAiPlaceholderMode,
                            placeholderNotice = wellnessViewModel.aiPlaceholderNotice,
                            onSaveEntry = wellnessViewModel::saveJournalEntry,
                            onDeleteEntry = wellnessViewModel::deleteJournalEntry,
                            onSummarizeEntry = wellnessViewModel::summarizeJournalEntry
                        )
                    }

                    composable(MindMitraRoutes.BREATHING) {
                        BreathingScreen(
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(MindMitraRoutes.VOICE_CALL) {
                        VoiceCallScreen(
                            user = user,
                            voiceCallManager = wellnessViewModel.voiceCallManager,
                            activeLanguage = effectiveLanguage,
                            transcriptHistory = voiceHistory,
                            isMicMuted = isMicMuted,
                            isSpeakerMuted = isSpeakerMuted,
                            isProcessing = isSending,
                            lastEmotion = voiceLastEmotion,
                            crisisTriggered = voiceCrisisTriggered,
                            isPlaceholderMode = wellnessViewModel.isAiPlaceholderMode,
                            placeholderNotice = wellnessViewModel.aiPlaceholderNotice,
                            onSelectLanguage = { lang ->
                                wellnessViewModel.setChatLanguageOverride(lang)
                                authViewModel.updatePreferredLanguage(user.id, lang)
                            },
                            onUpdateAvatar = { cfg -> authViewModel.updateAvatarConfig(user.id, cfg) },
                            onToggleMicMute = wellnessViewModel::toggleVoiceMicMute,
                            onToggleSpeakerMute = wellnessViewModel::toggleVoiceSpeakerMute,
                            onStartListening = wellnessViewModel::startVoiceListening,
                            onSendVoiceTextFallback = wellnessViewModel::submitVoiceTurn,
                            onEndCall = {
                                wellnessViewModel.endVoiceCall()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(MindMitraRoutes.PLAY_ZONE) {
                        PlayZoneScreen(
                            gameStats = gameStats,
                            onRecordWin = wellnessViewModel::recordPlayZoneWin,
                            onWaterGarden = wellnessViewModel::waterMoodGarden,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(MindMitraRoutes.PROFILE) {
                        ProfileScreen(
                            user = user,
                            status = authStatus,
                            darkMode = darkMode,
                            verificationCodePreview = codePreview,
                            aiMemories = aiMemories,
                            onUpdateProfile = { name, bio, consent ->
                                authViewModel.updateProfile(user.id, name, bio, consent)
                            },
                            onUpdateLanguage = { lang ->
                                wellnessViewModel.setChatLanguageOverride(lang)
                                authViewModel.updatePreferredLanguage(user.id, lang)
                            },
                            onUpdateAvatar = { cfg -> authViewModel.updateAvatarConfig(user.id, cfg) },
                            onVerifyEmail = { code -> authViewModel.verifyEmail(user.id, code) },
                            onResendCode = { authViewModel.resendVerificationCode(user.id) },
                            onDeleteMemory = wellnessViewModel::deleteAiMemory,
                            onClearMemory = { wellnessViewModel.clearAllMemories() },
                            onToggleDarkMode = authViewModel::setDarkMode,
                            onLogout = authViewModel::logout,
                            onDeleteAccount = { authViewModel.deleteAccount(user.id) }
                        )
                    }
                }
            }
        }
    }
}
