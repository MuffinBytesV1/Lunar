package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.actions.InstalledAppInfo
import com.example.data.actions.PhoneActionResult
import com.example.data.actions.PhoneCommand
import com.example.data.ai.ImageAspectOption
import com.example.data.ai.ImageQualityOption
import com.example.data.ai.NexisModel
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.LunarOrbStyle
import com.example.data.preferences.NexisUserSettings
import com.example.data.voice.VoiceNotePlayer
import com.example.data.voice.VoiceNoteRecordingState
import com.example.data.voice.VoicePhase
import com.example.ui.viewmodel.ChatAttachment
import com.example.ui.components.IcyComposerOverlay
import com.example.ui.components.LunarFireBadge
import com.example.ui.components.LunarSpaceBackdrop
import com.example.ui.components.NexisBrandMark
import com.example.ui.components.NexisFormattedMessage
import com.example.ui.components.NexisOrb
import com.example.ui.components.NexisTypingDots
import com.example.ui.components.PhoneActionsSheet
import kotlinx.coroutines.delay
import com.example.ui.theme.LocalNexisVisualExtras
import com.example.ui.theme.NexisBlack
import com.example.ui.theme.NexisCharcoal
import com.example.ui.theme.NexisError
import com.example.ui.theme.NexisErrorContainer
import com.example.ui.theme.NexisOrange
import com.example.ui.theme.NexisOrangeBright
import com.example.ui.theme.NexisOrangeContainer
import com.example.ui.theme.NexisOrangeCore
import com.example.ui.theme.NexisOrangeDeep
import com.example.ui.theme.NexisSerifFontFamily
import com.example.ui.theme.NexisSurfaceElevated
import com.example.ui.theme.NexisSurfaceHigh
import com.example.ui.theme.NexisTextMuted
import com.example.ui.theme.NexisTextPrimary
import com.example.ui.theme.NexisTextSecondary
import com.example.ui.theme.NexisUserBubble
import com.example.ui.viewmodel.GenerationUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StarterPrompt(
    val label: String,
    val prompt: String,
    val icon: ImageVector,
)

private val StarterPrompts = listOf(
    StarterPrompt(
        label = "Create realistic photo",
        prompt = "Generate an extremely realistic photo of a golden hour mountain lake reflecting snow-capped peaks.",
        icon = Icons.Filled.AutoAwesome,
    ),
    StarterPrompt(
        label = "Spark an idea",
        prompt = "Give me three bold, minimalist concepts for a personal productivity ritual.",
        icon = Icons.Outlined.Lightbulb,
    ),
    StarterPrompt(
        label = "Draft & refine",
        prompt = "Help me write a concise, memorable introduction for a design portfolio.",
        icon = Icons.Outlined.EditNote,
    ),
    StarterPrompt(
        label = "Write clean code",
        prompt = "Show a clean Kotlin coroutine pattern for retrying a flaky network request with backoff.",
        icon = Icons.Outlined.Code,
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    settings: NexisUserSettings,
    conversations: List<ConversationEntity>,
    activeConversationId: Long?,
    messages: List<MessageEntity>,
    composerText: String,
    attachedMedia: ChatAttachment?,
    voiceNoteRecording: VoiceNoteRecordingState,
    generationState: GenerationUiState,
    dictationActive: Boolean,
    isFlashlightOn: Boolean,
    installedApps: List<InstalledAppInfo>,
    lastActionResult: PhoneActionResult?,
    onComposerTextChange: (String) -> Unit,
    onAttachMedia: (ChatAttachment?) -> Unit,
    onStartVoiceNote: () -> Unit,
    onStopVoiceNote: () -> Unit,
    onCancelVoiceNote: () -> Unit,
    onSendMessage: (String?) -> Unit,
    onStopGeneration: () -> Unit,
    onRegenerateLast: () -> Unit,
    onToggleDictation: () -> Unit,
    onSpeakMessage: (String) -> Unit,
    onSelectModel: (NexisModel) -> Unit,
    onExecuteCommand: (PhoneCommand) -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onDismissActionResult: () -> Unit,
    onNewChat: () -> Unit,
    onOpenConversation: (Long) -> Unit,
    onDeleteConversation: (Long) -> Unit,
    onOpenVoiceMode: () -> Unit,
    onGenerateImage: (prompt: String, sourceImageUri: String?, aspect: ImageAspectOption, quality: ImageQualityOption, photorealBoost: Boolean) -> Unit,
    onSaveGeneratedImage: (String) -> Unit,
    onEditGeneratedImage: (String) -> Unit,
    onDismissError: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extras = LocalNexisVisualExtras.current
    val listState = rememberLazyListState()

    var showModelSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showActionsSheet by remember { mutableStateOf(false) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showImageStudioSheet by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            onAttachMedia(ChatAttachment(uri = uri.toString(), type = "image", mimeType = mime, label = "Image attached"))
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "video/mp4"
            onAttachMedia(ChatAttachment(uri = uri.toString(), type = "video", mimeType = mime, label = "Video attached"))
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "audio/mpeg"
            onAttachMedia(ChatAttachment(uri = uri.toString(), type = "audio", mimeType = mime, label = "Audio attached"))
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onToggleDictation()
        } else {
            onNotify("Microphone permission is needed for voice dictation.")
        }
    }

    val voiceNotePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onStartVoiceNote()
        } else {
            onNotify("Microphone permission is needed to record a voice note.")
        }
    }

    val isGenerating = generationState is GenerationUiState.Thinking ||
        generationState is GenerationUiState.GeneratingImage ||
        generationState is GenerationUiState.Streaming

    // Reactive keystroke ignition pulse: lights up the star, backdrop & composer every time you type!
    val keystrokePulse = remember { Animatable(0f) }
    LaunchedEffect(composerText) {
        if (composerText.isNotEmpty()) {
            keystrokePulse.snapTo(1f)
            keystrokePulse.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 620),
            )
        }
    }
    val baseEnergy = when {
        isGenerating -> 0.85f
        dictationActive -> 0.90f
        composerText.isNotEmpty() -> 0.56f
        else -> 0f
    }
    val smoothBaseEnergy by animateFloatAsState(
        targetValue = baseEnergy,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 200f),
        label = "chatBaseEnergy",
    )
    val aiGlowEnergy = (smoothBaseEnergy + keystrokePulse.value * 0.44f).coerceIn(0f, 1f)

    // Instant zero-lag scroll on every new message or streaming update
    val streamLen = (generationState as? GenerationUiState.Streaming)?.text?.length ?: 0
    LaunchedEffect(messages.size, generationState is GenerationUiState.Thinking, generationState is GenerationUiState.GeneratingImage) {
        val totalItems = messages.size + (if (isGenerating || generationState is GenerationUiState.Error) 1 else 0)
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }
    LaunchedEffect(streamLen / 24, streamLen > 0) {
        if (streamLen > 0) {
            val lastIdx = messages.size
            if (lastIdx >= 0) {
                listState.scrollToItem(index = lastIdx, scrollOffset = 100_000)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NexisBlack),
    ) {
        // Photorealistic Andromeda Galaxy + ringed gas giant + planets + cascading shooting stars
        LunarSpaceBackdrop(
            energy = aiGlowEnergy,
            scrimAlpha = 0.36f,
            showMeteors = true,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
        ) {
            // Hybrid ChatGPT centered model pill top bar
            ChatTopBar(
                selectedModel = settings.selectedModel,
                glowEnergy = aiGlowEnergy,
                onOpenHistory = { showHistorySheet = true },
                onOpenModelSelector = { showModelSheet = true },
                onOpenActions = { showActionsSheet = true },
                onNewChat = onNewChat,
                conversationCount = conversations.size,
            )

            // Quick confirmation chip when Nexis runs a device command
            AnimatedVisibility(visible = lastActionResult != null) {
                lastActionResult?.let { action ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (action.success) NexisOrangeContainer else NexisErrorContainer,
                        border = BorderStroke(
                            1.dp,
                            if (action.success) NexisOrangeBright.copy(alpha = 0.55f) else NexisError.copy(alpha = 0.55f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = if (action.success) NexisOrangeCore else NexisError,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = action.actionTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NexisTextPrimary,
                                )
                                Text(
                                    text = action.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NexisTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = onDismissActionResult) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss action status",
                                    tint = NexisTextSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Main conversation canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (messages.isEmpty() && !isGenerating && generationState !is GenerationUiState.Error) {
                    ChatEmptyHero(
                        displayName = settings.displayName,
                        glowEnergy = aiGlowEnergy,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("chat_message_list"),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        items(messages, key = { it.id }) { message ->
                            val isLastModel = message.role == "model" && message == messages.lastOrNull()
                            if (message.role == "user") {
                                UserMessageBubble(message = message)
                            } else {
                                // Claude-style borderless editorial AI response on open warm canvas
                                AssistantEditorialMessage(
                                    message = message,
                                    canRegenerate = isLastModel && !isGenerating,
                                    onCopy = {
                                        copyToClipboard(context, message.content)
                                        onNotify("Copied to clipboard")
                                    },
                                    onSpeak = { onSpeakMessage(message.content) },
                                    onRegenerate = onRegenerateLast,
                                    onSaveImage = onSaveGeneratedImage,
                                    onEditImage = onEditGeneratedImage,
                                )
                            }
                        }

                        if (generationState is GenerationUiState.Thinking) {
                            item(key = "maki_thinking") {
                                ThinkingIndicatorRow(modelLabel = settings.selectedModel.shortName)
                            }
                        } else if (generationState is GenerationUiState.GeneratingImage) {
                            item(key = "lunar_image_generating") {
                                ImageGeneratingPlaceholderCard(prompt = generationState.prompt)
                            }
                        } else if (generationState is GenerationUiState.Streaming) {
                            item(key = "maki_streaming") {
                                StreamingEditorialMessage(
                                    text = generationState.text,
                                    modelLabel = generationState.modelLabel,
                                )
                            }
                        }

                        if (generationState is GenerationUiState.Error) {
                            item(key = "maki_error") {
                                ErrorMessageBanner(
                                    message = generationState.message,
                                    onRetry = onRegenerateLast,
                                    onDismiss = onDismissError,
                                )
                            }
                        }
                    }
                }
            }

            // ChatGPT-style horizontal prompt chips right above composer when chat is empty
            AnimatedVisibility(visible = messages.isEmpty() && !isGenerating) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StarterPrompts.forEach { starter ->
                        Surface(
                            onClick = { onSendMessage(starter.prompt) },
                            shape = RoundedCornerShape(50),
                            color = NexisCharcoal.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, extras.borderColor),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("starter_${starter.label.lowercase().replace(' ', '_')}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = starter.icon,
                                    contentDescription = null,
                                    tint = NexisOrangeBright,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = starter.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NexisTextPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Snappy floating ChatGPT/Claude bottom composer that lights up as you text
            ChatInputArea(
                composerText = composerText,
                attachedMedia = attachedMedia,
                voiceNoteRecording = voiceNoteRecording,
                isGenerating = isGenerating,
                dictationActive = dictationActive,
                glowEnergy = aiGlowEnergy,
                onComposerTextChange = onComposerTextChange,
                onOpenAttachSheet = { showAttachSheet = true },
                onRemoveMedia = { onAttachMedia(null) },
                onStopVoiceNote = onStopVoiceNote,
                onCancelVoiceNote = onCancelVoiceNote,
                onMicClick = {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        onToggleDictation()
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onVoiceModeClick = onOpenVoiceMode,
                onSendClick = { onSendMessage(null) },
                onStopClick = onStopGeneration,
            )
        }
    }

    // Photo / Video / Voice Recording attachment sheet
    if (showAttachSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAttachSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = NexisCharcoal,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Send to Lunar",
                    style = MaterialTheme.typography.headlineSmall,
                    color = NexisTextPrimary,
                )
                Text(
                    text = "Lunar can inspect photos, watch & listen to videos, hear voice notes or audio clips, and pull live info & pictures from the web (media under 18 MB).",
                    style = MaterialTheme.typography.bodySmall,
                    color = NexisTextSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AttachOptionTile(
                        icon = Icons.Filled.Image,
                        label = "Photo",
                        onClick = {
                            showAttachSheet = false
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("attach_option_photo"),
                    )
                    AttachOptionTile(
                        icon = Icons.Filled.Videocam,
                        label = "Video",
                        onClick = {
                            showAttachSheet = false
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("attach_option_video"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AttachOptionTile(
                        icon = Icons.Filled.Mic,
                        label = "Voice Note",
                        onClick = {
                            showAttachSheet = false
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartVoiceNote()
                            else voiceNotePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        modifier = Modifier.weight(1f).testTag("attach_option_voice_note"),
                    )
                    AttachOptionTile(
                        icon = Icons.Filled.GraphicEq,
                        label = "Audio Clip",
                        onClick = {
                            showAttachSheet = false
                            audioPickerLauncher.launch("audio/*")
                        },
                        modifier = Modifier.weight(1f).testTag("attach_option_audio_file"),
                    )
                }
                Surface(
                    onClick = {
                        showAttachSheet = false
                        showImageStudioSheet = true
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = NexisOrangeContainer,
                    border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("attach_option_ai_image_studio"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(NexisOrangeBright.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Create realistic AI image",
                                tint = NexisOrangeBright,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Create Realistic AI Image",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = NexisTextPrimary,
                            )
                            Text(
                                text = if (attachedMedia?.type == "image") {
                                    "Transform or edit your attached photo with Nano Banana"
                                } else {
                                    "Generate photorealistic scenes in 1:1, 16:9, or 9:16"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = NexisTextSecondary,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showImageStudioSheet) {
        AiImageStudioSheet(
            initialPrompt = composerText,
            hasAttachedPhoto = attachedMedia?.type == "image",
            onDismiss = { showImageStudioSheet = false },
            onGenerate = { prompt, aspect, quality, photoreal ->
                val photoUri = if (attachedMedia?.type == "image") attachedMedia.uri else null
                onComposerTextChange("")
                if (photoUri != null) onAttachMedia(null)
                showImageStudioSheet = false
                onGenerateImage(prompt, photoUri, aspect, quality, photoreal)
            },
        )
    }

    // Model selector sheet
    if (showModelSheet) {
        ModalBottomSheet(
            onDismissRequest = { showModelSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = NexisCharcoal,
            contentColor = NexisTextPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Choose Lunar Model",
                    style = MaterialTheme.typography.headlineSmall,
                    color = NexisTextPrimary,
                )
                Text(
                    text = "All 3 models are tuned for extreme hyper-speed streaming with instant failover.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NexisTextSecondary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                NexisModel.entries.forEach { model ->
                    val isSelected = model == settings.selectedModel
                    Surface(
                        onClick = {
                            onSelectModel(model)
                            showModelSheet = false
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) NexisOrangeContainer else NexisSurfaceElevated,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) NexisOrangeBright else extras.borderColor,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("model_option_${model.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) NexisOrange.copy(alpha = 0.25f)
                                        else NexisSurfaceHigh
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isSelected) NexisOrangeCore else NexisTextSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = model.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NexisTextPrimary,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isSelected) NexisOrangeBright.copy(alpha = 0.20f) else NexisSurfaceHigh,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) NexisOrangeBright.copy(alpha = 0.65f) else extras.borderColor,
                                        ),
                                    ) {
                                        Text(
                                            text = model.speedTier,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = if (isSelected) NexisOrangeBright else NexisTextSecondary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = model.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexisTextSecondary,
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Selected model",
                                    tint = NexisOrangeBright,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Conversation history sheet
    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = NexisCharcoal,
            contentColor = NexisTextPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Conversations",
                        style = MaterialTheme.typography.headlineSmall,
                        color = NexisTextPrimary,
                    )
                    Surface(
                        onClick = {
                            onNewChat()
                            showHistorySheet = false
                        },
                        shape = RoundedCornerShape(50),
                        color = NexisOrangeContainer,
                        border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("history_new_chat_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = NexisOrangeCore,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "New Chat",
                                style = MaterialTheme.typography.labelLarge,
                                color = NexisOrangeCore,
                            )
                        }
                    }
                }

                if (conversations.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = NexisTextMuted,
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = "No saved conversations yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = NexisTextSecondary,
                        )
                        Text(
                            text = "Start chatting with Lunar and your threads will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexisTextMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(conversations, key = { it.id }) { convo ->
                            val isActive = convo.id == activeConversationId
                            Surface(
                                onClick = {
                                    onOpenConversation(convo.id)
                                    showHistorySheet = false
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = if (isActive) NexisOrangeContainer else NexisSurfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) NexisOrangeBright.copy(alpha = 0.65f) else extras.borderColor,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = convo.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NexisTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = formatTimestamp(convo.updatedAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NexisTextMuted,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteConversation(convo.id) },
                                        modifier = Modifier.testTag("delete_conversation_${convo.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete conversation",
                                            tint = NexisTextMuted,
                                            modifier = Modifier.size(20.dp),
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
    // Phone Controls & App Launcher Sheet
    if (showActionsSheet) {
        PhoneActionsSheet(
            isFlashlightOn = isFlashlightOn,
            installedApps = installedApps,
            onExecuteCommand = { onExecuteCommand(it) },
            onLaunchApp = onLaunchApp,
            onDismiss = { showActionsSheet = false },
        )
    }
}

@Composable
private fun ChatTopBar(
    selectedModel: NexisModel,
    glowEnergy: Float,
    onOpenHistory: () -> Unit,
    onOpenModelSelector: () -> Unit,
    onOpenActions: () -> Unit,
    onNewChat: () -> Unit,
    conversationCount: Int,
) {
    val extras = LocalNexisVisualExtras.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onOpenHistory,
            modifier = Modifier.testTag("chat_history_button"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Menu,
                contentDescription = if (conversationCount > 0) "Open $conversationCount saved chats" else "Open conversations",
                tint = NexisTextPrimary,
                modifier = Modifier.size(23.dp),
            )
        }

        // Centered ChatGPT-inspired model pill featuring Lunar's reactive glowing orange star mark
        Surface(
            onClick = onOpenModelSelector,
            shape = RoundedCornerShape(50),
            color = NexisCharcoal.copy(alpha = 0.88f + glowEnergy * 0.08f),
            border = BorderStroke(
                width = (1f + glowEnergy * 0.4f).dp,
                color = if (glowEnergy > 0.08f) {
                    NexisOrangeBright.copy(alpha = (0.35f + glowEnergy * 0.55f).coerceIn(0f, 0.92f))
                } else {
                    extras.borderColor
                },
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .drawBehind {
                    if (glowEnergy > 0.05f) {
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    NexisOrangeBright.copy(alpha = glowEnergy * 0.28f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.width * 0.65f,
                            ),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        )
                    }
                }
                .testTag("model_selector_chip"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                NexisBrandMark(size = 18.dp, glowEnergy = glowEnergy)
                LunarFireBadge(energy = glowEnergy, sizeDp = 18.dp, fontSizeSp = 12f)
                Text(
                    text = "Lunar",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = NexisSerifFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = NexisTextPrimary,
                )
                Text(
                    text = selectedModel.shortName,
                    style = MaterialTheme.typography.labelMedium,
                    color = NexisOrangeBright,
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Select AI model",
                    tint = NexisTextSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenActions,
                modifier = Modifier.testTag("chat_phone_actions_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = "Open phone controls",
                    tint = NexisOrangeBright,
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(
                onClick = onNewChat,
                modifier = Modifier.testTag("new_chat_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = "Start new conversation",
                    tint = NexisTextPrimary,
                    modifier = Modifier.size(23.dp),
                )
            }
        }
    }
}

@Composable
private fun ChatEmptyHero(
    displayName: String,
    glowEnergy: Float,
    modifier: Modifier = Modifier,
) {
    val greeting = remember(displayName) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val firstName = displayName.substringBefore(' ').ifBlank { "" }
        val timeGreeting = when (hour) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
        if (firstName.isNotBlank() && firstName != "Lunar" && firstName != "Nexis") "$timeGreeting, $firstName" else timeGreeting
    }

    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Blazing Orange Star with reactive 🔥 fire badge right beside it
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            NexisOrb(
                phase = if (glowEnergy > 0.35f) VoicePhase.LISTENING else VoicePhase.IDLE,
                amplitude = glowEnergy * 0.55f,
                energy = glowEnergy,
                modifier = Modifier.size(182.dp),
            )
            LunarFireBadge(
                energy = glowEnergy,
                sizeDp = 42.dp,
                fontSizeSp = 28f,
                modifier = Modifier
                    .padding(start = 2.dp)
                    .testTag("hero_fire_badge"),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = greeting,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontFamily = NexisSerifFontFamily,
                fontWeight = FontWeight.Medium,
            ),
            color = NexisTextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "What can I help you with right now?",
            style = MaterialTheme.typography.bodyLarge,
            color = NexisTextSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun UserMessageBubble(message: MessageEntity) {
    val context = LocalContext.current
    val playingUri by VoiceNotePlayer.playingUri.collectAsStateWithLifecycle()
    val effectiveType = message.attachmentType ?: if (!message.imageUri.isNullOrBlank()) "image" else null

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = NexisUserBubble,
            border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.25f)),
            modifier = Modifier.widthIn(max = 310.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!message.imageUri.isNullOrBlank()) {
                    when (effectiveType) {
                        "video" -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = NexisBlack.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(NexisOrangeContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Videocam,
                                            contentDescription = "Attached video",
                                            tint = NexisOrangeCore,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Column {
                                        Text("Video sent", style = MaterialTheme.typography.labelLarge, color = NexisTextPrimary)
                                        Text("Analyzed by Lunar", style = MaterialTheme.typography.labelSmall, color = NexisTextMuted)
                                    }
                                }
                            }
                        }
                        "audio" -> {
                            val isPlaying = playingUri == message.imageUri
                            Surface(
                                onClick = { VoiceNotePlayer.toggle(context, message.imageUri) },
                                shape = RoundedCornerShape(14.dp),
                                color = NexisBlack.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(NexisOrangeBright),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                                            tint = NexisBlack,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isPlaying) "Playing voice note..." else "Voice recording",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = NexisTextPrimary,
                                        )
                                        Text(
                                            text = "Tap to ${if (isPlaying) "pause" else "play"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NexisTextMuted,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.GraphicEq,
                                        contentDescription = null,
                                        tint = NexisOrangeCore,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        else -> {
                            AsyncImage(
                                model = message.imageUri,
                                contentDescription = "Attached image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                            )
                        }
                    }
                }
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = NexisTextPrimary,
                )
            }
        }
    }
}

@Composable
private fun AttachOptionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = NexisSurfaceElevated,
        border = BorderStroke(1.dp, NexisOrange.copy(alpha = 0.30f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(NexisOrangeContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = label, tint = NexisOrangeCore, modifier = Modifier.size(22.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = NexisTextPrimary,
            )
        }
    }
}

/** Claude-meets-ChatGPT borderless editorial assistant reply floating on the open warm canvas. */
@Composable
private fun AssistantEditorialMessage(
    message: MessageEntity,
    canRegenerate: Boolean,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onRegenerate: () -> Unit,
    onSaveImage: (String) -> Unit,
    onEditImage: (String) -> Unit,
) {
    var showFullScreenImage by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NexisBrandMark(size = 20.dp)
            Text(
                text = "Lunar",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp,
                ),
                color = NexisTextPrimary,
            )
            if (message.modelLabel.isNotBlank()) {
                Text(
                    text = "· ${message.modelLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NexisTextMuted,
                )
            }
        }

        if (message.attachmentType == "generated_image" && !message.imageUri.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NexisSurfaceElevated,
                border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showFullScreenImage = true }
                    .testTag("generated_ai_image_card"),
            ) {
                Column {
                    AsyncImage(
                        model = message.imageUri,
                        contentDescription = message.content,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .background(NexisBlack),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Tap to expand",
                            style = MaterialTheme.typography.labelSmall,
                            color = NexisTextMuted,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { onEditImage(message.imageUri) }) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit this image",
                                    tint = NexisOrangeBright,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit", color = NexisOrangeBright)
                            }
                            TextButton(onClick = { onSaveImage(message.imageUri) }) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = "Save to Photos",
                                    tint = NexisOrangeCore,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save", color = NexisOrangeCore)
                            }
                        }
                    }
                }
            }

            if (showFullScreenImage) {
                Dialog(
                    onDismissRequest = { showFullScreenImage = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(NexisBlack.copy(alpha = 0.96f))
                            .padding(16.dp),
                    ) {
                        AsyncImage(
                            model = message.imageUri,
                            contentDescription = message.content,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .align(Alignment.Center),
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = NexisCharcoal.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 18.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onSaveImage(message.imageUri) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Download,
                                        contentDescription = "Save to Photos",
                                        tint = NexisOrangeBright,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                IconButton(onClick = { showFullScreenImage = false }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Close preview",
                                        tint = NexisTextPrimary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        NexisFormattedMessage(
            text = message.content,
            textColor = NexisTextPrimary,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = "Copy response",
                    tint = NexisTextMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = onSpeak) {
                Icon(
                    imageVector = Icons.Outlined.VolumeUp,
                    contentDescription = "Read response aloud",
                    tint = NexisTextMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (canRegenerate) {
                IconButton(onClick = onRegenerate) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Regenerate response",
                        tint = NexisOrangeBright,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = formatTimeOnly(message.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = NexisTextMuted.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun ThinkingIndicatorRow(modelLabel: String) {
    val extras = LocalNexisVisualExtras.current
    val reduced = extras.reducedMotion
    val accent = extras.visualState.orbStyle.accentColor
    val shimmerAnim = rememberInfiniteTransition(label = "lunarTypingShimmer")
    val sweep by if (reduced) {
        animateFloatAsState(targetValue = 0.5f, label = "staticSweep")
    } else {
        shimmerAnim.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 480, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "typingSweep",
        )
    }
    val wave by if (reduced) {
        animateFloatAsState(targetValue = 0.4f, label = "staticWave")
    } else {
        shimmerAnim.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 640, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "typingWave",
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("typing_indicator"),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Spinning frosted crystal core + orbital ring flanking Lunar's brand mark
            Box(
                modifier = Modifier.size(30.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * 0.46f
                    val rot = wave * (2.0 * PI).toFloat()
                    // Outer glowing halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(accent.copy(alpha = 0.45f), Color.Transparent),
                            center = c,
                            radius = r * 1.15f,
                        ),
                        radius = r * 1.15f,
                        center = c,
                    )
                    // Counter-rotating dashed orbital ring
                    drawArc(
                        color = Color.White.copy(alpha = 0.72f),
                        startAngle = -wave * 360f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(c.x - r, c.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = accent.copy(alpha = 0.85f),
                        startAngle = -wave * 360f + 180f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(c.x - r, c.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
                    )
                    // Rotating 6-point crystal star burst
                    val spokeR = r * 0.62f
                    for (i in 0 until 6) {
                        val a = rot + i * (PI / 3.0).toFloat()
                        drawLine(
                            color = if (i % 2 == 0) Color.White else accent,
                            start = c,
                            end = Offset(c.x + cos(a) * spokeR, c.y + sin(a) * spokeR),
                            strokeWidth = 1.1.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
                NexisBrandMark(size = 14.dp, glowEnergy = 0.92f)
            }

            // Animated 5-bar wave equalizer tinted with the active celestial theme
            Canvas(
                modifier = Modifier
                    .width(26.dp)
                    .height(16.dp),
            ) {
                val barCount = 5
                val gap = size.width / barCount
                val tau = (2.0 * PI).toFloat()
                for (i in 0 until barCount) {
                    val phase = wave * tau * 2f - i * 0.85f
                    val amp = 0.28f + 0.72f * ((sin(phase) + 1f) / 2f)
                    val barH = size.height * amp
                    val bx = gap * i + gap / 2f
                    val col = if (i % 2 == 0) accent else Color(0xFFE0F7FA)
                    drawLine(
                        color = col.copy(alpha = 0.72f + amp * 0.28f),
                        start = Offset(bx, (size.height - barH) / 2f),
                        end = Offset(bx, (size.height + barH) / 2f),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Prismatic shimmering italic serif typing label
            Text(
                text = "Lunar is typing...",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = NexisSerifFontFamily,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Medium,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            NexisTextSecondary,
                            Color.White,
                            accent,
                            Color(0xFFCCEFFF),
                            NexisTextSecondary,
                        ),
                        start = Offset(sweep * 380f - 140f, 0f),
                        end = Offset(sweep * 380f + 140f, 0f),
                    ),
                ),
            )

            // Compact frosted live model pill
            Surface(
                shape = RoundedCornerShape(50),
                color = NexisSurfaceElevated.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
            ) {
                Text(
                    text = "$modelLabel · Hyper",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }

        // Dual-rail racing particle energy beam with blazing white comet head & micro-sparkles
        Canvas(
            modifier = Modifier
                .widthIn(max = 260.dp)
                .fillMaxWidth(0.76f)
                .height(10.dp),
        ) {
            val cy = size.height / 2f
            val w = size.width
            // Faint base frosted track rail
            drawLine(
                color = Color.White.copy(alpha = 0.12f),
                start = Offset(0f, cy),
                end = Offset(w, cy),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            // Secondary subtle bottom shimmer rail
            val revX = w * (1f - sweep)
            drawLine(
                brush = Brush.linearGradient(
                    listOf(Color.Transparent, accent.copy(alpha = 0.45f), Color.Transparent),
                    start = Offset(revX - 50.dp.toPx(), cy + 3.dp.toPx()),
                    end = Offset(revX + 50.dp.toPx(), cy + 3.dp.toPx()),
                ),
                start = Offset((revX - 50.dp.toPx()).coerceAtLeast(0f), cy + 3.dp.toPx()),
                end = Offset((revX + 50.dp.toPx()).coerceAtMost(w), cy + 3.dp.toPx()),
                strokeWidth = 1.1.dp.toPx(),
                cap = StrokeCap.Round,
            )
            // Primary racing comet streak
            val headX = w * sweep
            val tailX = (headX - 88.dp.toPx()).coerceAtLeast(0f)
            drawLine(
                brush = Brush.linearGradient(
                    listOf(Color.Transparent, accent.copy(alpha = 0.85f), Color.White),
                    start = Offset(tailX, cy),
                    end = Offset(headX, cy),
                ),
                start = Offset(tailX, cy),
                end = Offset(headX, cy),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round,
            )
            // Blazing comet head glow
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White, accent.copy(alpha = 0.72f), Color.Transparent),
                    center = Offset(headX, cy),
                    radius = 7.dp.toPx(),
                ),
                radius = 7.dp.toPx(),
                center = Offset(headX, cy),
            )
            // Micro-sparkles trailing behind comet head
            for (s in 1..4) {
                val sx = (headX - s * 14.dp.toPx()).coerceAtLeast(0f)
                if (sx > 0f) {
                    val sy = cy + sin(wave * 12f + s * 2.1f) * 3.5.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = (0.85f - s * 0.18f).coerceAtLeast(0.1f)),
                        radius = (1.6f - s * 0.25f).dp.toPx(),
                        center = Offset(sx, sy),
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamingEditorialMessage(
    text: String,
    modelLabel: String,
) {
    val extras = LocalNexisVisualExtras.current
    val accent = extras.visualState.orbStyle.accentColor
    val anim = rememberInfiniteTransition(label = "streamCursor")
    val cursorAlpha by anim.animateFloat(
        initialValue = 1f,
        targetValue = 0.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(120),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "cursorAlpha",
    )
    val beamSlide by anim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(340, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "beamSlide",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val barX = -10.dp.toPx()
                val topY = 4.dp.toPx()
                val barH = (size.height - 8.dp.toPx()).coerceAtLeast(18f)
                // Glowing layered left edge rail
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.85f * (0.65f + cursorAlpha * 0.35f)),
                            accent.copy(alpha = 0.45f),
                            Color.Transparent,
                        )
                    ),
                    topLeft = Offset(barX, topY),
                    size = Size(2.8.dp.toPx(), barH),
                    cornerRadius = CornerRadius(4f, 4f),
                )
                // Sliding blazing white comet-head energy pulse racing down the streaming beam!
                val pulseY = topY + barH * beamSlide
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White, accent.copy(alpha = 0.80f), Color.Transparent),
                        center = Offset(barX + 1.4.dp.toPx(), pulseY),
                        radius = 7.dp.toPx(),
                    ),
                    radius = 7.dp.toPx(),
                    center = Offset(barX + 1.4.dp.toPx(), pulseY),
                )
            }
            .testTag("streaming_message_bubble"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NexisBrandMark(size = 20.dp, glowEnergy = 0.78f + cursorAlpha * 0.22f)
            Text(
                text = "Lunar",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = NexisTextPrimary,
            )
            Text(
                text = "· $modelLabel",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
            )
            Spacer(modifier = Modifier.width(2.dp))
            // Glowing crystal caret pulsing beside header
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .alpha(cursorAlpha)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color.White, accent.copy(alpha = 0.7f), Color.Transparent),
                                center = center,
                                radius = size.minDimension * 0.9f,
                            ),
                            radius = size.minDimension * 0.9f,
                            center = center,
                        )
                    }
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
        NexisFormattedMessage(text = text, textColor = NexisTextPrimary)
    }
}

@Composable
private fun ErrorMessageBanner(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NexisErrorContainer,
        border = BorderStroke(1.dp, NexisError.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_error_banner"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = NexisTextPrimary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onRetry) {
                    Text("Retry", color = NexisOrangeBright)
                }
                TextButton(onClick = onDismiss) {
                    Text("Dismiss", color = NexisTextSecondary)
                }
            }
        }
    }
}

@Composable
private fun ChatInputArea(
    composerText: String,
    attachedMedia: ChatAttachment?,
    voiceNoteRecording: VoiceNoteRecordingState,
    isGenerating: Boolean,
    dictationActive: Boolean,
    glowEnergy: Float,
    onComposerTextChange: (String) -> Unit,
    onOpenAttachSheet: () -> Unit,
    onRemoveMedia: () -> Unit,
    onStopVoiceNote: () -> Unit,
    onCancelVoiceNote: () -> Unit,
    onMicClick: () -> Unit,
    onVoiceModeClick: () -> Unit,
    onSendClick: () -> Unit,
    onStopClick: () -> Unit,
) {
    val extras = LocalNexisVisualExtras.current
    val accentColor = extras.visualState.orbStyle.accentColor
    val isChristmasTheme = extras.visualState.orbStyle == LunarOrbStyle.CHRISTMAS_MOON ||
        extras.visualState.vfxPreset == com.example.data.preferences.LunarVfxPreset.SNOWFLAKES ||
        extras.visualState.backdropTheme == com.example.data.preferences.LunarBackdropTheme.CHRISTMAS_GALAXIES
    val canSend = composerText.isNotBlank() || attachedMedia != null
    val borderSweepAnim = rememberInfiniteTransition(label = "composerSweep")
    val borderPhase by borderSweepAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "borderPhase",
    )

    // --- Interactive Christmas Ice Timer ---
    // Freezes after 4 seconds idle; ice shards drop 3 seconds after freezing; slowly dissolves when tapped!
    var isComposerFocused by remember { mutableStateOf(false) }
    var interactionNonce by remember { mutableStateOf(0) }
    var isIceFrozen by remember { mutableStateOf(false) }
    var iceShardsActive by remember { mutableStateOf(false) }

    LaunchedEffect(isChristmasTheme, isComposerFocused, composerText, interactionNonce) {
        if (!isChristmasTheme || composerText.isNotEmpty()) {
            isIceFrozen = false
            iceShardsActive = false
            return@LaunchedEffect
        }
        // Reset frozen state right away when tapped or actively typing
        if (isComposerFocused && interactionNonce > 0) {
            isIceFrozen = false
            iceShardsActive = false
        }
        delay(4_000L)
        isIceFrozen = true
        delay(3_000L)
        iceShardsActive = true
    }

    val iceProgress by animateFloatAsState(
        targetValue = if (isIceFrozen && isChristmasTheme) 1f else 0f,
        animationSpec = tween(durationMillis = if (isIceFrozen) 1100 else 1450),
        label = "composerIceProgress",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = if (isChristmasTheme) 18.dp else 10.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimatedVisibility(visible = voiceNoteRecording.isRecording) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF2B120C),
                border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.72f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF4D4F))
                    )
                    val mins = voiceNoteRecording.elapsedSeconds / 60
                    val secs = voiceNoteRecording.elapsedSeconds % 60
                    Text(
                        text = "Recording ${mins}:${secs.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.labelLarge,
                        color = NexisTextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onCancelVoiceNote) {
                        Text("Cancel", color = NexisTextMuted)
                    }
                    Surface(
                        onClick = onStopVoiceNote,
                        shape = RoundedCornerShape(50),
                        color = NexisOrangeBright,
                    ) {
                        Text(
                            text = "Attach",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = NexisBlack,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = dictationActive && !voiceNoteRecording.isRecording) {
            Surface(
                shape = RoundedCornerShape(50),
                color = NexisOrangeContainer,
                border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    NexisTypingDots(dotSize = 4.dp)
                    Text(
                        text = "Listening...",
                        style = MaterialTheme.typography.labelSmall,
                        color = NexisOrangeCore,
                    )
                }
            }
        }

        AnimatedVisibility(visible = attachedMedia != null) {
            if (attachedMedia != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NexisSurfaceElevated,
                    border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when (attachedMedia.type) {
                            "video" -> Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NexisOrangeContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Videocam, contentDescription = "Video", tint = NexisOrangeCore, modifier = Modifier.size(22.dp))
                            }
                            "audio" -> Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NexisOrangeContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.GraphicEq, contentDescription = "Voice note", tint = NexisOrangeCore, modifier = Modifier.size(22.dp))
                            }
                            else -> AsyncImage(
                                model = attachedMedia.uri,
                                contentDescription = "Selected attachment",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                        }
                        Text(
                            text = attachedMedia.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = NexisTextPrimary,
                        )
                        IconButton(onClick = onRemoveMedia) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove attachment",
                                tint = NexisTextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Reactive floating pill composer wrapped in non-blocking Christmas ice overlay (with pixel skaters & fork diggers!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.pressed }) {
                                if (isIceFrozen || iceShardsActive) {
                                    isIceFrozen = false
                                    iceShardsActive = false
                                }
                                interactionNonce++
                            }
                        }
                    }
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        if (glowEnergy > 0.04f) {
                            val haloAlpha = (glowEnergy * 0.36f).coerceIn(0f, 0.45f)
                            drawRoundRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = haloAlpha),
                                        accentColor.copy(alpha = haloAlpha * 0.42f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width * (0.25f + borderPhase * 0.5f), size.height / 2f),
                                    radius = size.width * 0.72f,
                                ),
                                topLeft = Offset(-12.dp.toPx(), -10.dp.toPx()),
                                size = Size(size.width + 24.dp.toPx(), size.height + 20.dp.toPx()),
                                cornerRadius = CornerRadius(40.dp.toPx(), 40.dp.toPx()),
                            )
                        }
                    }
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        if (glowEnergy > 0.25f) NexisSurfaceElevated.copy(alpha = 0.96f) else NexisSurfaceElevated
                    )
                    .border(
                        width = (1f + glowEnergy * 0.85f).dp,
                        brush = if (glowEnergy > 0.06f || dictationActive || canSend) {
                            Brush.linearGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = (0.50f + glowEnergy * 0.45f).coerceIn(0f, 1f)),
                                    Color.White.copy(alpha = (0.60f + glowEnergy * 0.35f).coerceIn(0f, 1f)),
                                    accentColor.copy(alpha = (0.55f + glowEnergy * 0.45f).coerceIn(0f, 1f)),
                                    accentColor.copy(alpha = 0.72f),
                                ),
                                start = Offset(borderPhase * 700f - 220f, 0f),
                                end = Offset(borderPhase * 700f + 260f, 120f),
                            )
                        } else {
                            SolidColor(extras.borderColor)
                        },
                        shape = RoundedCornerShape(30.dp),
                    )
                    .padding(start = 4.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                IconButton(
                    onClick = onOpenAttachSheet,
                    modifier = Modifier.testTag("attach_image_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Attach photo, video, or voice note",
                        tint = NexisTextSecondary,
                        modifier = Modifier.size(23.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 12.dp, horizontal = 2.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (composerText.isEmpty()) {
                        Text(
                            text = if (isChristmasTheme) "Ask Lunar anything... ❄️" else "Ask Lunar anything...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = NexisTextMuted,
                        )
                    }
                    BasicTextField(
                        value = composerText,
                        onValueChange = {
                            if (isIceFrozen || iceShardsActive) {
                                isIceFrozen = false
                                iceShardsActive = false
                            }
                            interactionNonce++
                            onComposerTextChange(it)
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = NexisTextPrimary),
                        cursorBrush = SolidColor(accentColor),
                        maxLines = 5,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send,
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = { if (canSend && !isGenerating) onSendClick() }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                isComposerFocused = focusState.isFocused
                                if (focusState.isFocused) {
                                    isIceFrozen = false
                                    iceShardsActive = false
                                    interactionNonce++
                                }
                            }
                            .testTag("chat_input_field"),
                    )
                }

                IconButton(
                    onClick = onMicClick,
                    modifier = Modifier.testTag("chat_mic_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = if (dictationActive) "Stop dictation" else "Voice dictation",
                        tint = if (dictationActive) accentColor else NexisTextSecondary,
                        modifier = Modifier.size(21.dp),
                    )
                }

                // Smart right button: Stop (when streaming) -> Send Arrow (when typing) -> Voice Orb button (when empty!)
                Box(
                    modifier = Modifier
                        .padding(bottom = 2.dp)
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .drawBehind {
                            if (canSend || isGenerating || glowEnergy > 0.2f) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            accentColor.copy(alpha = (0.48f + glowEnergy * 0.35f).coerceIn(0f, 0.80f)),
                                            accentColor.copy(alpha = (0.24f + glowEnergy * 0.25f).coerceIn(0f, 0.50f)),
                                            Color.Transparent,
                                        ),
                                        center = center,
                                        radius = size.minDimension * 0.92f,
                                    ),
                                    radius = size.minDimension * 0.92f,
                                    center = center,
                                )
                            }
                        }
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.92f), accentColor))
                        )
                        .clickable {
                            when {
                                isGenerating -> onStopClick()
                                canSend -> onSendClick()
                                else -> onVoiceModeClick()
                            }
                        }
                        .testTag(
                            when {
                                isGenerating -> "stop_generation_button"
                                canSend -> "send_message_button"
                                else -> "chat_voice_shortcut"
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when {
                            isGenerating -> Icons.Filled.Stop
                            canSend -> Icons.Filled.ArrowUpward
                            else -> Icons.Filled.GraphicEq
                        },
                        contentDescription = when {
                            isGenerating -> "Stop generating"
                            canSend -> "Send message"
                            else -> "Open Voice Assistant"
                        },
                        tint = NexisBlack,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            if (isChristmasTheme) {
                IcyComposerOverlay(
                    iceProgress = iceProgress,
                    shardsActive = iceShardsActive,
                    reducedMotion = extras.reducedMotion,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
    }
}

@Composable
private fun ImageGeneratingPlaceholderCard(prompt: String) {
    val anim = rememberInfiniteTransition(label = "imageGenShimmer")
    val shimmer by anim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerOffset",
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NexisSurfaceElevated,
        border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("image_generating_placeholder"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                NexisBlack,
                                NexisCharcoal,
                                NexisOrangeContainer.copy(alpha = 0.65f),
                                NexisCharcoal,
                                NexisBlack,
                            ),
                            start = Offset(shimmer * 900f - 450f, 0f),
                            end = Offset(shimmer * 900f + 120f, 420f),
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 24.dp),
                ) {
                    CircularProgressIndicator(
                        color = NexisOrangeBright,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(36.dp),
                    )
                    Text(
                        text = "Rendering photorealistic image...",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = NexisTextPrimary,
                    )
                    Text(
                        text = "May take 15–45 seconds for studio detail",
                        style = MaterialTheme.typography.labelSmall,
                        color = NexisTextSecondary,
                    )
                }
            }
            Text(
                text = prompt,
                style = MaterialTheme.typography.bodySmall,
                color = NexisTextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiImageStudioSheet(
    initialPrompt: String,
    hasAttachedPhoto: Boolean,
    onDismiss: () -> Unit,
    onGenerate: (
        prompt: String,
        aspect: ImageAspectOption,
        quality: ImageQualityOption,
        photorealBoost: Boolean,
    ) -> Unit,
) {
    var prompt by remember { mutableStateOf(initialPrompt) }
    var aspect by remember { mutableStateOf(ImageAspectOption.SQUARE) }
    var quality by remember { mutableStateOf(ImageQualityOption.NANO_BANANA) }
    var photorealBoost by remember { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = NexisCharcoal,
        contentColor = NexisTextPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (hasAttachedPhoto) "Edit Photo with Lunar" else "Lunar AI Image Studio",
                style = MaterialTheme.typography.headlineSmall,
                color = NexisTextPrimary,
            )
            Text(
                text = if (hasAttachedPhoto) {
                    "Describe how Lunar should transform your attached photo."
                } else {
                    "Describe any scene—Lunar generates ultra-realistic photos using Nano Banana."
                },
                style = MaterialTheme.typography.bodySmall,
                color = NexisTextSecondary,
            )
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = {
                    Text(
                        if (hasAttachedPhoto) "e.g. Turn lighting into golden sunset on a beach"
                        else "e.g. A misty pine forest at sunrise, dew on moss, crisp lens detail"
                    )
                },
                minLines = 2,
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NexisOrangeBright,
                    unfocusedBorderColor = NexisSurfaceHigh,
                    focusedTextColor = NexisTextPrimary,
                    unfocusedTextColor = NexisTextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_image_prompt_input"),
            )

            Text(
                text = "Aspect Ratio",
                style = MaterialTheme.typography.labelLarge,
                color = NexisTextSecondary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ImageAspectOption.entries.forEach { opt ->
                    val selected = aspect == opt
                    Surface(
                        onClick = { aspect = opt },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) NexisOrangeContainer else NexisSurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) NexisOrangeBright else NexisSurfaceHigh),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = opt.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) NexisOrangeBright else NexisTextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        )
                    }
                }
            }

            Text(
                text = "Model Quality",
                style = MaterialTheme.typography.labelLarge,
                color = NexisTextSecondary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ImageQualityOption.entries.forEach { opt ->
                    val selected = quality == opt
                    Surface(
                        onClick = { quality = opt },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) NexisOrangeContainer else NexisSurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) NexisOrangeBright else NexisSurfaceHigh),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = opt.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) NexisOrangeBright else NexisTextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                        )
                    }
                }
            }

            if (!hasAttachedPhoto) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ultra-Realistic Photo Boost",
                            style = MaterialTheme.typography.labelLarge,
                            color = NexisTextPrimary,
                        )
                        Text(
                            text = "Adds natural lighting and crisp camera realism",
                            style = MaterialTheme.typography.labelSmall,
                            color = NexisTextMuted,
                        )
                    }
                    Switch(
                        checked = photorealBoost,
                        onCheckedChange = { photorealBoost = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NexisBlack,
                            checkedTrackColor = NexisOrangeBright,
                        ),
                    )
                }
            }

            Button(
                onClick = { onGenerate(prompt, aspect, quality, photorealBoost) },
                enabled = prompt.isNotBlank() || hasAttachedPhoto,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NexisOrangeBright,
                    contentColor = NexisBlack,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_image_generate_submit"),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasAttachedPhoto) "Apply AI Edit" else "Generate Realistic Image",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Lunar reply", text))
}

private fun formatTimeOnly(timestamp: Long): String =
    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))

private fun formatTimestamp(timestamp: Long): String =
    SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(Date(timestamp))
