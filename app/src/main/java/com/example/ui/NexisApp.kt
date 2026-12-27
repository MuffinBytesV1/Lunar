package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.cloud.UserAccountRepository
import com.example.data.cloud.authStateFlow
import com.example.data.cloud.signOutGoogle
import com.example.data.diagnostics.DevicePerformanceProfile
import com.example.data.diagnostics.LocalDevicePerformance
import com.example.data.diagnostics.PerformanceTier
import com.example.data.preferences.LunarVisualState
import com.example.ui.components.NexisBrandMark
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CodeStudioScreen
import com.example.ui.screens.LunarAuthScreen
import com.example.ui.screens.MoneyConverterScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VoiceScreen
import com.example.ui.theme.NexisBlack
import com.example.ui.theme.NexisCharcoal
import com.example.ui.theme.NexisError
import com.example.ui.theme.NexisObsidian
import com.example.ui.theme.NexisOrange
import com.example.ui.theme.NexisOrangeBright
import com.example.ui.theme.NexisOrangeContainer
import com.example.ui.theme.NexisTextMuted
import com.example.ui.theme.NexisTextPrimary
import com.example.ui.theme.NexisTextSecondary
import com.example.ui.theme.NexisTheme
import com.example.ui.viewmodel.NexisDestination
import com.example.ui.viewmodel.NexisViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavTabItem(
    val destination: NexisDestination,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
)

private val NavTabs = listOf(
    NavTabItem(NexisDestination.CHAT, Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat),
    NavTabItem(NexisDestination.VOICE, Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq),
    NavTabItem(NexisDestination.CODE, Icons.Filled.Code, Icons.Outlined.Code),
    NavTabItem(NexisDestination.CONVERT, Icons.Filled.CurrencyExchange, Icons.Outlined.CurrencyExchange),
    NavTabItem(NexisDestination.SETTINGS, Icons.Filled.Settings, Icons.Outlined.Settings),
)

@Composable
fun NexisApp(
    wakeEvent: Pair<Long, String?>? = null,
    onWakeEventConsumed: () -> Unit = {},
) {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        NexisTheme {
            LunarAuthScreen(
                onAuthSuccess = { /* AuthStateListener drives navigation */ },
            )
        }
    } else {
        key(user.uid) {
            val viewModel: NexisViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) as Application
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val firestore = FirebaseFirestore.getInstance(databaseId)
                        NexisViewModel(
                            application = app,
                            currentUserId = user.uid,
                            accountRepository = UserAccountRepository(firestore),
                        )
                    }
                },
            )
            AuthenticatedNexisApp(
                signedInEmail = user.email,
                googlePhotoUrl = user.photoUrl?.toString(),
                wakeEvent = wakeEvent,
                onWakeEventConsumed = onWakeEventConsumed,
                viewModel = viewModel,
            )
        }
    }
}

@Composable
private fun AuthenticatedNexisApp(
    signedInEmail: String?,
    googlePhotoUrl: String?,
    wakeEvent: Pair<Long, String?>? = null,
    onWakeEventConsumed: () -> Unit = {},
    viewModel: NexisViewModel,
) {
    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val composerText by viewModel.composerText.collectAsStateWithLifecycle()
    val attachedMedia by viewModel.attachedMedia.collectAsStateWithLifecycle()
    val voiceNoteRecording by viewModel.voiceNoteRecordingState.collectAsStateWithLifecycle()
    val codeOutput by viewModel.codeOutput.collectAsStateWithLifecycle()
    val isCodeRunning by viewModel.isCodeRunning.collectAsStateWithLifecycle()
    val codeError by viewModel.codeError.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val dictationActive by viewModel.dictationActive.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val screenShareState by viewModel.screenShareState.collectAsStateWithLifecycle()
    val wakeWordState by viewModel.wakeWordState.collectAsStateWithLifecycle()
    val healthReport by viewModel.healthReport.collectAsStateWithLifecycle()
    val isFlashlightOn by viewModel.isFlashlightOn.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val lastActionResult by viewModel.lastActionResult.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val cloudAccountState by viewModel.cloudAccountState.collectAsStateWithLifecycle()
    val feedbackEntries by viewModel.feedbackEntries.collectAsStateWithLifecycle()
    val exportSummary by viewModel.exportSummary.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    var isHalfWindow by remember { mutableStateOf(false) }
    var showDesktopExitDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(wakeEvent?.first) {
        if (wakeEvent != null) {
            viewModel.handleWakeLaunch(wakeEvent.second)
            onWakeEventConsumed()
        }
    }

    // Handle system Back on secondary tabs to return gracefully to Chat
    BackHandler(enabled = destination != NexisDestination.CHAT) {
        viewModel.navigateTo(NexisDestination.CHAT)
    }

    val effectivePerf = remember(settings.autoOptimizeLowEnd, viewModel.performanceProfile) {
        if (settings.autoOptimizeLowEnd) {
            viewModel.performanceProfile
        } else {
            DevicePerformanceProfile(
                tier = PerformanceTier.HIGH_END,
                deviceClass = viewModel.performanceProfile.deviceClass,
                totalRamMb = viewModel.performanceProfile.totalRamMb,
                cpuCores = viewModel.performanceProfile.cpuCores,
                isLowRamFlag = viewModel.performanceProfile.isLowRamFlag,
                flameLayerCount = 14,
                sparkCount = 12,
                ambientMoteCount = 12,
                surfaceDetailCount = 18,
            )
        }
    }

    val visualState = remember(
        settings.orbStyleId,
        settings.backdropThemeId,
        settings.vfxPresetId,
        settings.desktopWindowMode,
    ) {
        LunarVisualState(
            orbStyle = settings.orbStyle,
            backdropTheme = settings.backdropTheme,
            vfxPreset = settings.vfxPreset,
            desktopWindowMode = settings.desktopWindowMode,
        )
    }

    CompositionLocalProvider(LocalDevicePerformance provides effectivePerf) {
    NexisTheme(
        fontScale = settings.fontScale,
        highContrastBorders = settings.highContrastBorders,
        glowIntensity = settings.glowIntensity,
        reducedMotion = settings.reducedMotion,
        visualState = visualState,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isHalfWindow) Color(0xFF0A0D16) else NexisBlack),
            contentAlignment = Alignment.Center,
        ) {
            val showDesktopChrome = maxWidth >= 700.dp || settings.desktopWindowMode
            val useRail = maxWidth >= 840.dp || (settings.desktopWindowMode && maxWidth >= 560.dp)
            val windowWidthFraction by animateFloatAsState(
                targetValue = if (showDesktopChrome && isHalfWindow) 0.84f else 1f,
                animationSpec = tween(durationMillis = if (settings.reducedMotion) 0 else 220),
                label = "desktopWidth",
            )
            val windowHeightFraction by animateFloatAsState(
                targetValue = if (showDesktopChrome && isHalfWindow) 0.88f else 1f,
                animationSpec = tween(durationMillis = if (settings.reducedMotion) 0 else 220),
                label = "desktopHeight",
            )
            val windowCorner = if (showDesktopChrome && isHalfWindow) 18.dp else 0.dp
            val accentColor = settings.orbStyle.accentColor

            val windowModifier = if (showDesktopChrome && isHalfWindow) {
                Modifier
                    .fillMaxWidth(windowWidthFraction)
                    .fillMaxHeight(windowHeightFraction)
                    .shadow(24.dp, RoundedCornerShape(windowCorner))
                    .clip(RoundedCornerShape(windowCorner))
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(windowCorner))
                    .background(NexisBlack)
            } else {
                Modifier
                    .fillMaxSize()
                    .background(NexisBlack)
            }

            Column(modifier = windowModifier) {
                if (showDesktopChrome) {
                    DesktopWindowChromeBar(
                        isHalfWindow = isHalfWindow,
                        accentColor = accentColor,
                        deviceClassLabel = viewModel.performanceProfile.deviceClass.label,
                        onCloseClick = { showDesktopExitDialog = true },
                        onMinimizeClick = {
                            val moved = activity?.moveTaskToBack(true) ?: false
                            if (!moved) {
                                viewModel.notifyMessage("Minimize isn't supported in this preview window")
                            }
                        },
                        onToggleHalfWindow = {
                            isHalfWindow = !isHalfWindow
                            viewModel.notifyMessage(
                                if (isHalfWindow) "Window resized to compact split mode" else "Window expanded to full screen"
                            )
                        },
                        modifier = if (isHalfWindow) Modifier else Modifier.statusBarsPadding(),
                    )
                }

                Scaffold(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    containerColor = NexisBlack,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = 8.dp),
                        ) { data ->
                            Snackbar(
                                containerColor = NexisCharcoal,
                                contentColor = NexisTextPrimary,
                                actionColor = accentColor,
                                shape = RoundedCornerShape(16.dp),
                                snackbarData = data,
                            )
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(NexisObsidian),
                            ) {
                                HorizontalDivider(color = NexisCharcoal, thickness = 1.dp)
                                NavigationBar(
                                    containerColor = NexisObsidian,
                                    tonalElevation = 0.dp,
                                    windowInsets = if (isHalfWindow) WindowInsets(0, 0, 0, 0) else WindowInsets.navigationBars,
                                ) {
                                    NavTabs.forEach { tab ->
                                        val selected = tab.destination == destination
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.navigateTo(tab.destination) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                                    contentDescription = tab.destination.label,
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tab.destination.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = accentColor,
                                                selectedTextColor = accentColor,
                                                unselectedIconColor = NexisTextMuted,
                                                unselectedTextColor = NexisTextMuted,
                                                indicatorColor = accentColor.copy(alpha = 0.16f),
                                            ),
                                            modifier = Modifier.testTag("nav_${tab.destination.route}"),
                                        )
                                    }
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .then(if (showDesktopChrome) Modifier else Modifier.statusBarsPadding())
                            .imePadding(),
                    ) {
                        if (useRail) {
                            NavigationRail(
                            containerColor = NexisObsidian,
                            header = {
                                Box(modifier = Modifier.padding(vertical = 12.dp)) {
                                    NexisBrandMark(size = 30.dp)
                                }
                            },
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            NavTabs.forEach { tab ->
                                val selected = tab.destination == destination
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(tab.destination) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                            contentDescription = tab.destination.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.destination.label,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = NexisOrangeBright,
                                        selectedTextColor = NexisOrangeBright,
                                        unselectedIconColor = NexisTextMuted,
                                        unselectedTextColor = NexisTextMuted,
                                        indicatorColor = NexisOrangeContainer,
                                    ),
                                    modifier = Modifier.testTag("rail_${tab.destination.route}"),
                                )
                            }
                        }
                        VerticalDivider(color = NexisCharcoal, thickness = 1.dp)
                    }

                    Crossfade(
                        targetState = destination,
                        animationSpec = tween(durationMillis = if (settings.reducedMotion) 0 else 120),
                        label = "nexisDestination",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) { current ->
                        when (current) {
                            NexisDestination.CHAT -> ChatScreen(
                                settings = settings,
                                conversations = conversations,
                                activeConversationId = activeConversationId,
                                messages = messages,
                                composerText = composerText,
                                attachedMedia = attachedMedia,
                                voiceNoteRecording = voiceNoteRecording,
                                generationState = generationState,
                                dictationActive = dictationActive,
                                isFlashlightOn = isFlashlightOn,
                                installedApps = installedApps,
                                lastActionResult = lastActionResult,
                                onComposerTextChange = viewModel::updateComposerText,
                                onAttachMedia = viewModel::setAttachedMedia,
                                onStartVoiceNote = viewModel::startVoiceNoteRecording,
                                onStopVoiceNote = viewModel::stopAndAttachVoiceNote,
                                onCancelVoiceNote = viewModel::cancelVoiceNoteRecording,
                                onSendMessage = viewModel::sendChatMessage,
                                onStopGeneration = viewModel::cancelGeneration,
                                onRegenerateLast = viewModel::regenerateLastReply,
                                onToggleDictation = viewModel::toggleChatDictation,
                                onSpeakMessage = viewModel::speakMessage,
                                onSelectModel = viewModel::selectModel,
                                onExecuteCommand = { viewModel.executePhoneCommand(it, logInChat = true) },
                                onLaunchApp = viewModel::launchInstalledApp,
                                onDismissActionResult = viewModel::dismissLastActionResult,
                                onNewChat = viewModel::startNewChat,
                                onOpenConversation = viewModel::openConversation,
                                onDeleteConversation = viewModel::deleteConversation,
                                onOpenVoiceMode = { viewModel.navigateTo(NexisDestination.VOICE) },
                                onGenerateImage = viewModel::generateAiImage,
                                onSaveGeneratedImage = viewModel::saveGeneratedImageToGallery,
                                onEditGeneratedImage = viewModel::attachGeneratedImageForEditing,
                                onDismissError = viewModel::dismissError,
                                onNotify = viewModel::notifyMessage,
                            )

                            NexisDestination.VOICE -> VoiceScreen(
                                settings = settings,
                                voiceState = voiceState,
                                screenShareState = screenShareState,
                                wakeWordState = wakeWordState,
                                isFlashlightOn = isFlashlightOn,
                                installedApps = installedApps,
                                onToggleMic = viewModel::toggleVoiceListening,
                                onSubmitTextPrompt = viewModel::submitVoicePrompt,
                                onReplayLast = viewModel::replayLastVoiceResponse,
                                onStopAll = viewModel::stopSpeaking,
                                onToggleAutoSpeak = viewModel::setAutoSpeak,
                                onStartScreenShare = viewModel::startScreenShare,
                                onStopScreenShare = viewModel::stopScreenShare,
                                onStartWakeWord = viewModel::startWakeWord,
                                onStopWakeWord = viewModel::stopWakeWord,
                                onAnalyzeScreen = viewModel::analyzeCurrentScreen,
                                onExecuteCommand = { viewModel.executePhoneCommand(it, logInChat = true) },
                                onLaunchApp = viewModel::launchInstalledApp,
                                onOpenChat = { viewModel.navigateTo(NexisDestination.CHAT) },
                                onNotify = viewModel::notifyMessage,
                            )

                            NexisDestination.CODE -> CodeStudioScreen(
                                outputText = codeOutput,
                                isRunning = isCodeRunning,
                                errorText = codeError,
                                onRunCodePrompt = viewModel::runCodeStudio,
                                onStop = viewModel::stopCodeStudio,
                                onClearOutput = viewModel::clearCodeOutput,
                                onSendToChat = { snippet ->
                                    viewModel.askLunarFromTool("Help me expand or improve this code:\n\n$snippet")
                                },
                                onNotify = viewModel::notifyMessage,
                            )

                            NexisDestination.CONVERT -> MoneyConverterScreen(
                                onAskLunar = viewModel::askLunarFromTool,
                            )

                            NexisDestination.PROFILE -> ProfileScreen(
                                settings = settings,
                                stats = stats,
                                cloudAccountState = cloudAccountState,
                                signedInEmail = signedInEmail,
                                googlePhotoUrl = googlePhotoUrl,
                                feedbackEntries = feedbackEntries,
                                exportSummary = exportSummary,
                                isExporting = isExporting,
                                onUpdateProfile = viewModel::updateProfile,
                                onSignOut = {
                                    signOutGoogle(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onBeforeSignOut = { viewModel.prepareForSignOut() },
                                    )
                                },
                                onToggleSafeGuardrails = viewModel::setSafeGuardrails,
                                onToggleSaveHistory = viewModel::setSaveChatHistory,
                                onToggleVoicePrivacy = viewModel::setOnDeviceVoicePrivacy,
                                onSetFontScale = viewModel::setFontScale,
                                onToggleHighContrast = viewModel::setHighContrastBorders,
                                onToggleReducedMotion = viewModel::setReducedMotion,
                                onSubmitFeedback = viewModel::submitFeedback,
                                onClearAllConversations = viewModel::clearAllConversations,
                                onGenerateExport = viewModel::generateDataExport,
                                onClearExportPreview = viewModel::clearExportPreview,
                                onNotify = viewModel::notifyMessage,
                            )

                            NexisDestination.SETTINGS -> SettingsScreen(
                                settings = settings,
                                wakeWordState = wakeWordState,
                                performanceProfile = viewModel.performanceProfile,
                                healthReport = healthReport,
                                onSelectModel = viewModel::selectModel,
                                onSelectResponseStyle = viewModel::selectResponseStyle,
                                onToggleStreaming = viewModel::setStreamingEnabled,
                                onToggleAutoSpeak = viewModel::setAutoSpeak,
                                onSpeechRateChange = viewModel::setSpeechRate,
                                onSpeechPitchChange = viewModel::setSpeechPitch,
                                onToggleLiveTranscript = viewModel::setLiveVoiceTranscript,
                                onGlowIntensityChange = viewModel::setGlowIntensity,
                                onFontScaleChange = viewModel::setFontScale,
                                onToggleReducedMotion = viewModel::setReducedMotion,
                                onToggleAutoOptimize = viewModel::setAutoOptimizeLowEnd,
                                onToggleHighContrast = viewModel::setHighContrastBorders,
                                onSelectOrbStyle = viewModel::setOrbStyle,
                                onSelectBackdropTheme = viewModel::setBackdropTheme,
                                onSelectVfxPreset = viewModel::setVfxPreset,
                                onSelectVoiceProfile = viewModel::setVoiceProfile,
                                onPreviewVoiceProfile = viewModel::previewVoiceProfile,
                                onToggleDesktopWindowMode = viewModel::setDesktopWindowMode,
                                onStartWakeWord = viewModel::startWakeWord,
                                onStopWakeWord = viewModel::stopWakeWord,
                                onRunHealthCheck = viewModel::runHealthCheck,
                                onResetStuckServices = viewModel::resetStuckServices,
                                onClearHistory = viewModel::clearAllConversations,
                                onResetPreferences = viewModel::resetPreferences,
                                onOpenProfile = { viewModel.navigateTo(NexisDestination.PROFILE) },
                            )
                        }
                    }
                }
                }
            }

            if (showDesktopExitDialog) {
                AlertDialog(
                    onDismissRequest = { showDesktopExitDialog = false },
                    containerColor = NexisCharcoal,
                    shape = RoundedCornerShape(24.dp),
                    title = { Text("Close Lunar?", color = NexisTextPrimary) },
                    text = {
                        Text(
                            text = if (settings.desktopWindowMode) {
                                "You can exit Desktop Window Mode to return to mobile layout, or close the app."
                            } else {
                                "Do you want to close Lunar?"
                            },
                            color = NexisTextSecondary,
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showDesktopExitDialog = false
                                activity?.finish()
                            },
                            modifier = Modifier.testTag("desktop_confirm_exit_button"),
                        ) {
                            Text("Exit App", color = NexisError)
                        }
                    },
                    dismissButton = {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (settings.desktopWindowMode) {
                                TextButton(
                                    onClick = {
                                        showDesktopExitDialog = false
                                        isHalfWindow = false
                                        viewModel.setDesktopWindowMode(false)
                                    },
                                    modifier = Modifier.testTag("desktop_exit_mode_button"),
                                ) {
                                    Text("Mobile Mode", color = NexisOrangeBright)
                                }
                            }
                            TextButton(onClick = { showDesktopExitDialog = false }) {
                                Text("Cancel", color = NexisTextSecondary)
                            }
                        }
                    },
                )
            }
        }
    }
    }
}

@Composable
private fun DesktopWindowChromeBar(
    isHalfWindow: Boolean,
    accentColor: Color,
    deviceClassLabel: String,
    onCloseClick: () -> Unit,
    onMinimizeClick: () -> Unit,
    onToggleHalfWindow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF0D0E14)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Iconic Mac/Windows traffic-light controls: Red (Close), Dark Yellow (Minimize), Green (Half/Split Toggle)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                TrafficLightDot(
                    color = Color(0xFFFF5F57),
                    description = "Close Lunar window",
                    tag = "desktop_close_button",
                    onClick = onCloseClick,
                )
                TrafficLightDot(
                    color = Color(0xFFFEBC2E),
                    description = "Minimize Lunar window",
                    tag = "desktop_minimize_button",
                    onClick = onMinimizeClick,
                )
                TrafficLightDot(
                    color = Color(0xFF28C840),
                    description = if (isHalfWindow) "Maximize Lunar window" else "Half-window split mode",
                    tag = "desktop_half_toggle_button",
                    onClick = onToggleHalfWindow,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                NexisBrandMark(size = 18.dp)
                Text(
                    text = "Lunar · Desktop",
                    style = MaterialTheme.typography.labelLarge,
                    color = NexisTextPrimary,
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = accentColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
            ) {
                Text(
                    text = if (isHalfWindow) "Split" else deviceClassLabel.substringBefore(" /"),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        HorizontalDivider(color = NexisCharcoal, thickness = 1.dp)
    }
}

@Composable
private fun TrafficLightDot(
    color: Color,
    description: String,
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(36.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(tag),
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(color)
                .border(0.75.dp, Color.Black.copy(alpha = 0.32f), CircleShape),
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
