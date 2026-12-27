package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.StopScreenShare
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.actions.InstalledAppInfo
import com.example.data.actions.PhoneCommand
import com.example.data.preferences.NexisUserSettings
import com.example.data.screen.ScreenShareState
import com.example.data.voice.VoicePhase
import com.example.data.voice.VoiceUiState
import com.example.data.voice.WakeWordState
import com.example.ui.components.LunarFireBadge
import com.example.ui.components.LunarSpaceBackdrop
import com.example.ui.components.NexisOrb
import com.example.ui.components.PhoneActionsSheet
import com.example.ui.theme.LocalNexisVisualExtras
import com.example.ui.theme.NexisBlack
import com.example.ui.theme.NexisCharcoal
import com.example.ui.theme.NexisError
import com.example.ui.theme.NexisOrange
import com.example.ui.theme.NexisOrangeBright
import com.example.ui.theme.NexisOrangeContainer
import com.example.ui.theme.NexisOrangeCore
import com.example.ui.theme.NexisOrangeDeep
import com.example.ui.theme.NexisSerifFontFamily
import com.example.ui.theme.NexisSurfaceElevated
import com.example.ui.theme.NexisTextMuted
import com.example.ui.theme.NexisTextPrimary
import com.example.ui.theme.NexisTextSecondary

@Composable
fun VoiceScreen(
    settings: NexisUserSettings,
    voiceState: VoiceUiState,
    screenShareState: ScreenShareState,
    wakeWordState: WakeWordState,
    isFlashlightOn: Boolean,
    installedApps: List<InstalledAppInfo>,
    onToggleMic: () -> Unit,
    onSubmitTextPrompt: (String) -> Unit,
    onReplayLast: () -> Unit,
    onStopAll: () -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onStartScreenShare: (resultCode: Int, data: android.content.Intent) -> Unit,
    onStopScreenShare: () -> Unit,
    onStartWakeWord: () -> Unit,
    onStopWakeWord: () -> Unit,
    onAnalyzeScreen: () -> Unit,
    onExecuteCommand: (PhoneCommand) -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenChat: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extras = LocalNexisVisualExtras.current
    var showTypeDialog by remember { mutableStateOf(false) }
    var showActionsSheet by remember { mutableStateOf(false) }
    var typedVoicePrompt by remember { mutableStateOf("") }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onToggleMic()
        } else {
            onNotify("Microphone permission denied. You can also type a prompt or share your screen.")
        }
    }

    val wakePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val micOk = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (micOk) {
            onStartWakeWord()
        } else {
            onNotify("Microphone permission is needed to listen for \"Hey Lunar\".")
        }
    }

    fun toggleWakeWordWithPermissions() {
        if (wakeWordState.isActive) {
            onStopWakeWord()
            return
        }
        val needed = buildList {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                add(Manifest.permission.RECORD_AUDIO)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (needed.isEmpty()) onStartWakeWord()
        else wakePermissionLauncher.launch(needed.toTypedArray())
    }

    val screenCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            onStartScreenShare(result.resultCode, result.data!!)
        } else {
            onNotify("Screen sharing cancelled.")
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        if (manager != null) {
            screenCaptureLauncher.launch(manager.createScreenCaptureIntent())
        }
    }

    fun launchScreenShareFlow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
            if (manager != null) {
                screenCaptureLauncher.launch(manager.createScreenCaptureIntent())
            } else {
                onNotify("Screen sharing isn't supported on this device.")
            }
        }
    }

    val isListening = voiceState.phase == VoicePhase.LISTENING
    val isActive = voiceState.phase == VoicePhase.LISTENING ||
        voiceState.phase == VoicePhase.THINKING ||
        voiceState.phase == VoicePhase.SPEAKING

    val statusText = when {
        voiceState.phase == VoicePhase.LISTENING -> "LISTENING"
        voiceState.phase == VoicePhase.THINKING -> "THINKING"
        voiceState.phase == VoicePhase.SPEAKING -> "SPEAKING"
        voiceState.phase == VoicePhase.ERROR -> "ATTENTION"
        screenShareState.isSharing -> "SCREEN LIVE"
        else -> "READY"
    }

    val headlinePrompt = when {
        voiceState.phase == VoicePhase.LISTENING && voiceState.partialTranscript.isNotBlank() && settings.liveVoiceTranscript ->
            "\"${voiceState.partialTranscript}\""
        voiceState.phase == VoicePhase.LISTENING ->
            "Listening to you..."
        voiceState.phase == VoicePhase.THINKING ->
            if (screenShareState.isSharing) "Reading your screen..." else "Lunar is typing..."
        voiceState.phase == VoicePhase.SPEAKING && voiceState.spokenResponse.isNotBlank() && settings.liveVoiceTranscript ->
            voiceState.spokenResponse
        voiceState.phase == VoicePhase.ERROR ->
            voiceState.errorMessage ?: "Something went wrong. Tap the mic to retry."
        voiceState.spokenResponse.isNotBlank() ->
            voiceState.spokenResponse
        screenShareState.isSharing ->
            "I can see your screen. Ask me anything or tap Analyze."
        else ->
            "Hi, how can I assist you?"
    }

    val pulseTransition = rememberInfiniteTransition(label = "micPulse")
    val micRingScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "micRingScale",
    )

    val voiceGlowEnergy = when (voiceState.phase) {
        VoicePhase.LISTENING -> 0.85f
        VoicePhase.SPEAKING -> 0.90f
        VoicePhase.THINKING -> 0.72f
        VoicePhase.ERROR -> 0.15f
        VoicePhase.IDLE -> if (screenShareState.isSharing) 0.45f else 0.12f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NexisBlack),
    ) {
        // Photorealistic Andromeda Galaxy + planets + live meteor shower behind Voice Mode
        LunarSpaceBackdrop(
            energy = voiceGlowEnergy,
            scrimAlpha = 0.24f,
            showMeteors = true,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top voice header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Lunar Voice",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = NexisSerifFontFamily,
                        ),
                        color = NexisTextPrimary,
                    )
                    Text(
                        text = settings.selectedModel.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = NexisOrangeBright.copy(alpha = 0.9f),
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showActionsSheet = true },
                        modifier = Modifier.testTag("voice_phone_actions_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = "Phone controls",
                            tint = NexisOrangeBright,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    IconButton(
                        onClick = { showTypeDialog = true },
                        modifier = Modifier.testTag("voice_type_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Keyboard,
                            contentDescription = "Type a voice prompt",
                            tint = NexisTextSecondary,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    IconButton(
                        onClick = { onToggleAutoSpeak(!settings.autoSpeakVoiceReplies) },
                        modifier = Modifier.testTag("voice_autospeak_toggle"),
                    ) {
                        Icon(
                            imageVector = if (settings.autoSpeakVoiceReplies) {
                                Icons.Outlined.VolumeUp
                            } else {
                                Icons.Outlined.VolumeOff
                            },
                            contentDescription = if (settings.autoSpeakVoiceReplies) {
                                "Mute auto-speak"
                            } else {
                                "Enable auto-speak"
                            },
                            tint = if (settings.autoSpeakVoiceReplies) NexisOrangeBright else NexisTextMuted,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }

            // Status pill badge + quick Hey Lunar hands-free toggle
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when {
                        voiceState.phase == VoicePhase.ERROR -> Color(0xFF38160D)
                        screenShareState.isSharing -> NexisOrangeContainer
                        else -> NexisOrangeContainer.copy(alpha = 0.85f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (voiceState.phase == VoicePhase.ERROR) NexisError.copy(alpha = 0.6f)
                        else NexisOrangeBright.copy(alpha = 0.55f),
                    ),
                    modifier = Modifier.testTag("voice_phase_badge"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (screenShareState.isSharing) {
                            Icon(
                                imageVector = Icons.Filled.ScreenShare,
                                contentDescription = null,
                                tint = NexisOrangeCore,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.5.sp,
                            ),
                            color = if (voiceState.phase == VoicePhase.ERROR) NexisError else NexisOrangeCore,
                        )
                    }
                }

                Surface(
                    onClick = { toggleWakeWordWithPermissions() },
                    shape = RoundedCornerShape(50),
                    color = if (wakeWordState.isActive) NexisOrangeContainer else NexisCharcoal,
                    border = BorderStroke(
                        1.dp,
                        if (wakeWordState.isActive) NexisOrangeBright else extras.borderColor,
                    ),
                    modifier = Modifier.testTag("voice_wake_word_pill"),
                ) {
                    Text(
                        text = if (wakeWordState.isActive) "Hey Lunar: ON" else "Hey Lunar",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (wakeWordState.isActive) NexisOrangeCore else NexisTextSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            // Live Screen Share Preview Strip when sharing
            AnimatedVisibility(visible = screenShareState.isSharing) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = NexisCharcoal,
                    border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("screen_share_preview_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val frame = screenShareState.latestFrame
                        if (frame != null) {
                            Image(
                                bitmap = frame.asImageBitmap(),
                                contentDescription = "Live shared screen preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(62.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(62.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NexisSurfaceElevated),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ScreenShare,
                                    contentDescription = null,
                                    tint = NexisOrangeBright,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Screen Sharing Active",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = NexisTextPrimary,
                            )
                            Text(
                                text = "Speak or tap Analyze to ask about your screen.",
                                style = MaterialTheme.typography.labelSmall,
                                color = NexisTextSecondary,
                                maxLines = 2,
                            )
                        }
                        Surface(
                            onClick = onAnalyzeScreen,
                            shape = RoundedCornerShape(50),
                            color = NexisOrangeContainer,
                            border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.55f)),
                            modifier = Modifier.testTag("analyze_screen_button"),
                        ) {
                            Text(
                                text = "Analyze",
                                style = MaterialTheme.typography.labelMedium,
                                color = NexisOrangeCore,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            // Centerpiece Blazing Orange Star with reactive 🔥 badge beside it
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.05f),
                contentAlignment = Alignment.Center,
            ) {
                val orbSize = minOf(maxWidth - 44.dp, maxHeight, 290.dp).coerceAtLeast(165.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    NexisOrb(
                        phase = voiceState.phase,
                        amplitude = voiceState.amplitude,
                        energy = voiceGlowEnergy,
                        modifier = Modifier
                            .size(orbSize)
                            .testTag("voice_orb"),
                    )
                    LunarFireBadge(
                        energy = voiceGlowEnergy.coerceAtLeast(voiceState.amplitude),
                        sizeDp = 44.dp,
                        fontSizeSp = 28f,
                    )
                }
            }

            // Live serif prompt / response area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.6f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top,
            ) {
                Text(
                    text = headlinePrompt,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = NexisSerifFontFamily,
                        lineHeight = 29.sp,
                    ),
                    color = if (voiceState.phase == VoicePhase.ERROR) NexisError else NexisTextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .testTag("voice_transcript_text"),
                )

                AnimatedVisibility(
                    visible = voiceState.phase == VoicePhase.LISTENING,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(150)),
                ) {
                    val accent = extras.visualState.orbStyle.accentColor
                    Row(
                        modifier = Modifier.padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val weights = listOf(0.45f, 0.78f, 1.0f, 0.78f, 0.45f)
                        weights.forEachIndexed { idx, w ->
                            val barH = (8f + (voiceState.amplitude.coerceIn(0.08f, 1f) * 26f * w) + (if (idx % 2 == 0) 2f else 0f)).dp
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(barH)
                                    .clip(RoundedCornerShape(50))
                                    .background(accent),
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = voiceState.lastUserPrompt.isNotBlank() &&
                        voiceState.phase != VoicePhase.LISTENING,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(150)),
                ) {
                    Text(
                        text = "You: \"${voiceState.lastUserPrompt}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = NexisTextMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            // Bottom Voice Controls: Share Screen · Replay/Stop · Hero Mic · Chat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                // Share Screen Toggle Button
                Surface(
                    onClick = {
                        if (screenShareState.isSharing) onStopScreenShare()
                        else launchScreenShareFlow()
                    },
                    shape = CircleShape,
                    color = if (screenShareState.isSharing) NexisOrangeContainer else NexisCharcoal,
                    border = BorderStroke(
                        1.dp,
                        if (screenShareState.isSharing) NexisOrangeBright else extras.borderColor,
                    ),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("voice_screen_share_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (screenShareState.isSharing) {
                                Icons.Filled.StopScreenShare
                            } else {
                                Icons.Filled.ScreenShare
                            },
                            contentDescription = if (screenShareState.isSharing) {
                                "Stop sharing screen"
                            } else {
                                "Share screen with Lunar"
                            },
                            tint = if (screenShareState.isSharing) NexisOrangeCore else NexisTextPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                // Hero glowing circular microphone button
                Box(contentAlignment = Alignment.Center) {
                    if (isListening && !extras.reducedMotion) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .scale(micRingScale)
                                .clip(CircleShape)
                                .background(NexisOrange.copy(alpha = 0.25f))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clip(CircleShape)
                            .background(
                                brush = Brush.linearGradient(
                                    colors = if (isActive) {
                                        listOf(NexisOrangeDeep, NexisOrangeBright)
                                    } else {
                                        listOf(NexisOrangeCore, NexisOrangeBright, NexisOrange)
                                    }
                                )
                            )
                            .clickable {
                                if (isActive) {
                                    onToggleMic()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        onToggleMic()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }
                            .testTag("voice_mic_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isActive) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = when (voiceState.phase) {
                                VoicePhase.LISTENING -> "Stop listening"
                                VoicePhase.SPEAKING -> "Stop speaking"
                                VoicePhase.THINKING -> "Cancel request"
                                else -> "Tap to speak to MAKI"
                            },
                            tint = NexisBlack,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }

                // Replay / Stop secondary button
                Surface(
                    onClick = { if (isActive) onStopAll() else onReplayLast() },
                    enabled = isActive || voiceState.spokenResponse.isNotBlank(),
                    shape = CircleShape,
                    color = NexisCharcoal,
                    border = BorderStroke(1.dp, extras.borderColor),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("voice_replay_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isActive) Icons.Filled.Stop else Icons.Outlined.Replay,
                            contentDescription = if (isActive) "Stop voice session" else "Replay last reply",
                            tint = if (isActive || voiceState.spokenResponse.isNotBlank()) {
                                NexisTextPrimary
                            } else {
                                NexisTextMuted.copy(alpha = 0.4f)
                            },
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                // Open full conversation in Chat tab
                Surface(
                    onClick = onOpenChat,
                    shape = CircleShape,
                    color = NexisCharcoal,
                    border = BorderStroke(1.dp, extras.borderColor),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("voice_open_chat_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = "Open full conversation in Chat",
                            tint = NexisOrangeBright,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }
        }
    }

    if (showActionsSheet) {
        PhoneActionsSheet(
            isFlashlightOn = isFlashlightOn,
            installedApps = installedApps,
            onExecuteCommand = onExecuteCommand,
            onLaunchApp = onLaunchApp,
            onDismiss = { showActionsSheet = false },
        )
    }

    if (showTypeDialog) {
        AlertDialog(
            onDismissRequest = { showTypeDialog = false },
            containerColor = NexisCharcoal,
            titleContentColor = NexisTextPrimary,
            textContentColor = NexisTextSecondary,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = if (screenShareState.isSharing) "Ask About Your Screen" else "Ask MAKI or Run Command",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                OutlinedTextField(
                    value = typedVoicePrompt,
                    onValueChange = { typedVoicePrompt = it },
                    placeholder = {
                        Text(
                            if (screenShareState.isSharing) "e.g., What's on my screen?"
                            else "e.g., turn on flashlight, open YouTube...",
                            color = NexisTextMuted,
                        )
                    },
                    singleLine = false,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NexisOrange,
                        unfocusedBorderColor = extras.borderColor,
                        cursorColor = NexisOrangeBright,
                        focusedTextColor = NexisTextPrimary,
                        unfocusedTextColor = NexisTextPrimary,
                        focusedContainerColor = NexisSurfaceElevated,
                        unfocusedContainerColor = NexisSurfaceElevated,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_typed_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (typedVoicePrompt.isNotBlank()) {
                            onSubmitTextPrompt(typedVoicePrompt.trim())
                            typedVoicePrompt = ""
                            showTypeDialog = false
                        }
                    },
                ) {
                    Text("Run", color = NexisOrangeBright)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTypeDialog = false }) {
                    Text("Cancel", color = NexisTextSecondary)
                }
            },
        )
    }
}
