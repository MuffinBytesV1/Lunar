package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.MicNone
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Toll
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ExportSummary
import com.example.data.local.FeedbackEntity
import com.example.data.preferences.NexisUserSettings
import com.example.ui.theme.LocalNexisVisualExtras
import com.example.ui.theme.NexisBlack
import com.example.ui.theme.NexisCharcoal
import com.example.ui.theme.NexisError
import com.example.ui.theme.NexisOrange
import com.example.ui.theme.NexisOrangeBright
import com.example.ui.theme.NexisOrangeContainer
import com.example.ui.theme.NexisOrangeDeep
import com.example.ui.theme.NexisSerifFontFamily
import com.example.ui.theme.NexisSurfaceElevated
import com.example.ui.theme.NexisSurfaceHigh
import com.example.ui.theme.NexisTextMuted
import com.example.ui.theme.NexisTextPrimary
import com.example.ui.components.LunarSpaceBackdrop
import com.example.ui.theme.NexisTextSecondary
import com.example.ui.viewmodel.CloudAccountUiState
import com.example.ui.viewmodel.NexisStats

private data class FaqItem(val question: String, val answer: String)

private val HelpFaqs = listOf(
    FaqItem(
        "What is MAKI?",
        "MAKI is the AI assistant built into Lunar. It streams live responses, reads images you attach, and converses naturally in Voice Mode.",
    ),
    FaqItem(
        "Which model should I choose?",
        "MAKI V1 is Lunar's flagship intelligence for deep reasoning and peak power. Lunar Flash excels at creative synthesis, and Lunar Swift is built for instant replies.",
    ),
    FaqItem(
        "Are my chats private?",
        "Yes. Your conversation history, feedback notes, and profile settings are stored locally on your device. You can disable history saving or clear all chats anytime.",
    ),
    FaqItem(
        "How do I export my data?",
        "Tap Request My Data below to compile all conversations, usage statistics, and preferences into a clean JSON file you can share or copy.",
    ),
    FaqItem(
        "Does Lunar require a paid subscription?",
        "No. Lunar uses no paid subscriptions or third-party add-ons. Daily usage meters simply help you keep track of activity across models.",
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    settings: NexisUserSettings,
    stats: NexisStats,
    cloudAccountState: CloudAccountUiState = CloudAccountUiState.Success(null),
    signedInEmail: String? = null,
    googlePhotoUrl: String? = null,
    feedbackEntries: List<FeedbackEntity>,
    exportSummary: ExportSummary?,
    isExporting: Boolean,
    onUpdateProfile: (name: String, handle: String, email: String, bio: String) -> Unit,
    onSignOut: () -> Unit = {},
    onToggleSafeGuardrails: (Boolean) -> Unit,
    onToggleSaveHistory: (Boolean) -> Unit,
    onToggleVoicePrivacy: (Boolean) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onToggleHighContrast: (Boolean) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onSubmitFeedback: (category: String, message: String) -> Unit,
    onClearAllConversations: () -> Unit,
    onGenerateExport: () -> Unit,
    onClearExportPreview: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extras = LocalNexisVisualExtras.current

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var showAccessibilitySheet by remember { mutableStateOf(false) }
    var showHelpSheet by remember { mutableStateOf(false) }
    var showCreditsSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    val syncedAccount = (cloudAccountState as? CloudAccountUiState.Success)?.account
    val effectiveEmail = signedInEmail?.takeIf { it.isNotBlank() }
        ?: syncedAccount?.email?.takeIf { it.isNotBlank() }
        ?: settings.accountEmail
    val effectivePhoto = googlePhotoUrl ?: syncedAccount?.photoUrl

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NexisBlack),
    ) {
        LunarSpaceBackdrop(
            energy = 0.08f,
            scrimAlpha = 0.62f,
            showMeteors = true,
            modifier = Modifier.fillMaxSize(),
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .testTag("profile_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = NexisSerifFontFamily,
                    ),
                    color = NexisTextPrimary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            // Profile Header Card with generated editorial avatar & glowing orange ring
            item {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_profile_avatar)
                } else {
                    null
                }
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = NexisCharcoal,
                    border = BorderStroke(1.dp, NexisOrange.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(NexisOrangeBright, NexisOrangeDeep)
                                        )
                                    )
                                    .padding(2.dp),
                            ) {
                                AsyncImage(
                                    model = effectivePhoto ?: R.drawable.img_profile_avatar,
                                    contentDescription = "Profile avatar",
                                    placeholder = previewPainter,
                                    error = previewPainter,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = settings.displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = NexisTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = settings.accountHandle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NexisOrangeBright,
                                )
                                Text(
                                    text = effectiveEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexisTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { showEditProfileDialog = true },
                                modifier = Modifier.testTag("edit_profile_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit profile information",
                                    tint = NexisOrangeBright,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        if (settings.bio.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = settings.bio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = NexisTextSecondary,
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = NexisOrangeContainer,
                            border = BorderStroke(1.dp, NexisOrange.copy(alpha = 0.4f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = NexisOrangeBright,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "Lunar Member · Free Plan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NexisOrangeBright,
                                )
                            }
                        }
                    }
                }
            }

            // Statistics Card
            item {
                ProfileSectionCard(title = "Activity & Insights") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatTile(
                            label = "Chats",
                            value = stats.conversationCount.toString(),
                            icon = Icons.Filled.History,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = "Messages",
                            value = stats.userMessageCount.toString(),
                            icon = Icons.Filled.ChatBubbleOutline,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatTile(
                            label = "Voice",
                            value = settings.voiceSessionsCount.toString(),
                            icon = Icons.Filled.MicNone,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = "Usage",
                            value = "∞",
                            icon = Icons.Filled.Toll,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Safety & Privacy Card
            item {
                ProfileSectionCard(title = "Safety & Privacy") {
                    ProfileSwitchRow(
                        icon = Icons.Filled.Shield,
                        title = "Safe Content Guardrails",
                        subtitle = "Keep responses balanced and responsible",
                        checked = settings.safeContentGuardrails,
                        onCheckedChange = onToggleSafeGuardrails,
                        testTag = "toggle_safe_guardrails",
                    )
                    SectionHairline()
                    ProfileSwitchRow(
                        icon = Icons.Filled.History,
                        title = "Save Chat History",
                        subtitle = "Store conversations locally on this device",
                        checked = settings.saveChatHistory,
                        onCheckedChange = onToggleSaveHistory,
                        testTag = "toggle_save_history",
                    )
                    SectionHairline()
                    ProfileSwitchRow(
                        icon = Icons.Filled.PrivacyTip,
                        title = "Offline Voice Preference",
                        subtitle = "Prefer on-device speech recognition",
                        checked = settings.onDeviceVoicePrivacy,
                        onCheckedChange = onToggleVoicePrivacy,
                        testTag = "toggle_voice_privacy",
                    )
                    SectionHairline()
                    ProfileActionRow(
                        icon = Icons.Filled.DeleteOutline,
                        title = "Clear All Conversations",
                        subtitle = "${stats.conversationCount} saved threads",
                        tint = NexisError,
                        onClick = { showClearConfirm = true },
                        testTag = "profile_clear_history_row",
                    )
                }
            }

            // Support & Account Section (every requested item is live & interactive!)
            item {
                ProfileSectionCard(title = "Support & Account") {
                    ProfileActionRow(
                        icon = Icons.Filled.Feedback,
                        title = "Send Feedback",
                        subtitle = if (feedbackEntries.isEmpty()) "Share thoughts with Lunar"
                        else "${feedbackEntries.size} saved feedback note(s)",
                        onClick = { showFeedbackDialog = true },
                        testTag = "support_send_feedback",
                    )
                    SectionHairline()
                    ProfileActionRow(
                        icon = Icons.Filled.AccessibilityNew,
                        title = "Accessibility Options",
                        subtitle = "Text size, contrast & reduced motion",
                        onClick = { showAccessibilitySheet = true },
                        testTag = "support_accessibility",
                    )
                    SectionHairline()
                    ProfileActionRow(
                        icon = Icons.AutoMirrored.Filled.HelpOutline,
                        title = "Help Center",
                        subtitle = "Guides, FAQs & tips",
                        onClick = { showHelpSheet = true },
                        testTag = "support_help_center",
                    )
                    SectionHairline()
                    ProfileActionRow(
                        icon = Icons.Filled.Toll,
                        title = "Unlimited Access",
                        subtitle = "No app-side daily cap · ∞ turns",
                        onClick = { showCreditsSheet = true },
                        testTag = "support_my_credits",
                    )
                    SectionHairline()
                    ProfileActionRow(
                        icon = Icons.Filled.Download,
                        title = "Request My Data",
                        subtitle = "Export conversations & profile as JSON",
                        onClick = {
                            showExportSheet = true
                            onGenerateExport()
                        },
                        testTag = "support_request_data",
                    )
                }
            }

            // Google & Gmail Account Card
            item {
                val syncSubtitle = when (cloudAccountState) {
                    is CloudAccountUiState.Loading -> "Syncing Google profile..."
                    is CloudAccountUiState.Success -> "Synced with Google · ${effectiveEmail}"
                    is CloudAccountUiState.Error -> "Sync warning: ${cloudAccountState.message}"
                }
                ProfileSectionCard(title = "Google & Gmail Account") {
                    ProfileActionRow(
                        icon = if (cloudAccountState is CloudAccountUiState.Error) Icons.Filled.MarkEmailRead else Icons.Filled.CloudDone,
                        title = "Connected via Google",
                        subtitle = syncSubtitle,
                        onClick = { showEditProfileDialog = true },
                        testTag = "google_account_status_row",
                    )
                    SectionHairline()
                    ProfileActionRow(
                        icon = Icons.AutoMirrored.Filled.Logout,
                        title = "Sign Out",
                        subtitle = "Switch Google or Gmail account",
                        tint = NexisError,
                        onClick = { showSignOutConfirm = true },
                        testTag = "sign_out_button",
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }

    // 1. Edit Profile Dialog
    if (showEditProfileDialog) {
        EditProfileDialog(
            settings = settings,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, handle, email, bio ->
                onUpdateProfile(name, handle, email, bio)
                showEditProfileDialog = false
            },
        )
    }

    // 2. Send Feedback Dialog
    if (showFeedbackDialog) {
        FeedbackDialog(
            onDismiss = { showFeedbackDialog = false },
            onSubmit = { category, message ->
                onSubmitFeedback(category, message)
                showFeedbackDialog = false
            },
        )
    }

    // 3. Clear History Confirmation
    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = NexisCharcoal,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Clear all conversations?", color = NexisTextPrimary) },
            text = {
                Text(
                    "This permanently removes all ${stats.conversationCount} saved conversations from this device.",
                    color = NexisTextSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllConversations()
                        showClearConfirm = false
                    },
                ) { Text("Clear", color = NexisError) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = NexisTextSecondary)
                }
            },
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            containerColor = NexisCharcoal,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Sign out of Lunar?", color = NexisTextPrimary) },
            text = {
                Text(
                    "You'll return to the Google & Gmail sign-in screen so you can sign back in or switch accounts.",
                    color = NexisTextSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    modifier = Modifier.testTag("confirm_sign_out_button"),
                ) { Text("Sign Out", color = NexisError) }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) {
                    Text("Cancel", color = NexisTextSecondary)
                }
            },
        )
    }

    // 4. Accessibility Options Sheet
    if (showAccessibilitySheet) {
        ModalBottomSheet(
            onDismissRequest = { showAccessibilitySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = NexisCharcoal,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Accessibility Options",
                    style = MaterialTheme.typography.headlineSmall,
                    color = NexisTextPrimary,
                )
                Text(
                    text = "Typography Scale",
                    style = MaterialTheme.typography.labelLarge,
                    color = NexisOrangeBright,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("Standard" to 1.0f, "Large" to 1.12f, "X-Large" to 1.22f).forEach { (label, scale) ->
                        val selected = kotlin.math.abs(settings.fontScale - scale) < 0.03f
                        Surface(
                            onClick = { onSetFontScale(scale) },
                            shape = RoundedCornerShape(50),
                            color = if (selected) NexisOrangeContainer else NexisSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) NexisOrange else extras.borderColor),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) NexisOrangeBright else NexisTextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
                SectionHairline()
                ProfileSwitchRow(
                    icon = Icons.Filled.Shield,
                    title = "High-Contrast Borders",
                    subtitle = "Stronger warm outlines around cards",
                    checked = settings.highContrastBorders,
                    onCheckedChange = onToggleHighContrast,
                )
                ProfileSwitchRow(
                    icon = Icons.Filled.AutoAwesome,
                    title = "Reduced Motion",
                    subtitle = "Tone down orb and pulsing animations",
                    checked = settings.reducedMotion,
                    onCheckedChange = onToggleReducedMotion,
                )
            }
        }
    }

    // 5. Help Center Sheet
    if (showHelpSheet) {
        ModalBottomSheet(
            onDismissRequest = { showHelpSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = NexisCharcoal,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            var expandedIndex by remember { mutableIntStateOf(0) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Help Center",
                    style = MaterialTheme.typography.headlineSmall,
                    color = NexisTextPrimary,
                )
                HelpFaqs.forEachIndexed { idx, faq ->
                    val expanded = expandedIndex == idx
                    Surface(
                        onClick = { expandedIndex = if (expanded) -1 else idx },
                        shape = RoundedCornerShape(18.dp),
                        color = NexisSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (expanded) NexisOrange.copy(alpha = 0.5f) else extras.borderColor,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = faq.question,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NexisTextPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (expanded) "Collapse" else "Expand",
                                    tint = NexisOrangeBright,
                                )
                            }
                            AnimatedVisibility(visible = expanded) {
                                Text(
                                    text = faq.answer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexisTextSecondary,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 6. My Credits Sheet
    if (showCreditsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCreditsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = NexisCharcoal,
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
                    text = "Unlimited Access",
                    style = MaterialTheme.typography.headlineSmall,
                    color = NexisTextPrimary,
                )
                Text(
                    text = "Lunar imposes zero daily message caps inside the app. Standard backend API rate limits may still apply during heavy bursts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NexisTextSecondary,
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = NexisOrangeContainer,
                    border = BorderStroke(1.dp, NexisOrange.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "∞ Unlimited",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = NexisSerifFontFamily,
                            ),
                            color = NexisOrangeBright,
                        )
                        Text(
                            text = "${settings.creditsUsedToday} activity pts today",
                            style = MaterialTheme.typography.labelMedium,
                            color = NexisTextSecondary,
                        )
                    }
                }
                CreditBreakdownRow("MAKI V1", "${settings.flashLiteMessages} replies")
                CreditBreakdownRow("Lunar Flash", "${settings.flashMessages} replies")
                CreditBreakdownRow("Lunar Swift", "${settings.hydrogenMessages} replies")
            }
        }
    }

    // 7. Request My Data Export Sheet
    if (showExportSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showExportSheet = false
                onClearExportPreview()
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = NexisCharcoal,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Request My Data",
                    style = MaterialTheme.typography.headlineSmall,
                    color = NexisTextPrimary,
                )
                if (isExporting || exportSummary == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            color = NexisOrangeBright,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Preparing JSON export...", color = NexisTextSecondary)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = NexisSurfaceElevated,
                        border = BorderStroke(1.dp, extras.borderColor),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CreditBreakdownRow("Conversations", exportSummary.conversationCount.toString())
                            CreditBreakdownRow("Messages", exportSummary.messageCount.toString())
                            CreditBreakdownRow("Feedback notes", exportSummary.feedbackCount.toString())
                            CreditBreakdownRow("Payload size", "${exportSummary.sizeBytes} bytes")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Lunar Data Export", exportSummary.jsonPayload))
                                onNotify("JSON export copied to clipboard")
                            },
                            border = BorderStroke(1.dp, NexisOrange.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                tint = NexisOrangeBright,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy", color = NexisOrangeBright)
                        }
                        Button(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "Lunar Data Export")
                                    putExtra(Intent.EXTRA_TEXT, exportSummary.jsonPayload)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Export Lunar Data"))
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NexisOrange,
                                contentColor = NexisBlack,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share JSON", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val extras = LocalNexisVisualExtras.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = NexisOrangeBright.copy(alpha = 0.85f),
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = NexisCharcoal,
            border = BorderStroke(1.dp, extras.borderColor),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val extras = LocalNexisVisualExtras.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NexisSurfaceElevated,
        border = BorderStroke(1.dp, extras.borderColor),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NexisOrangeBright,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = NexisSerifFontFamily,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = NexisTextPrimary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = NexisTextMuted,
            )
        }
    }
}

@Composable
fun ProfileSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(NexisSurfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) NexisOrangeBright else NexisTextSecondary,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = NexisTextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = NexisTextMuted,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NexisBlack,
                checkedTrackColor = NexisOrange,
                uncheckedThumbColor = NexisTextSecondary,
                uncheckedTrackColor = NexisSurfaceHigh,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
fun ProfileActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color = NexisOrangeBright,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(NexisSurfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (tint == NexisError) NexisError else NexisTextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = NexisTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = NexisTextMuted,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
fun SectionHairline() {
    HorizontalDivider(
        color = NexisSurfaceHigh,
        thickness = 1.dp,
        modifier = Modifier.padding(vertical = 4.dp),
    )
}

@Composable
private fun CreditBreakdownRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = NexisTextSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = NexisTextPrimary,
        )
    }
}

@Composable
private fun EditProfileDialog(
    settings: NexisUserSettings,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit,
) {
    val extras = LocalNexisVisualExtras.current
    var name by remember { mutableStateOf(settings.displayName) }
    var handle by remember { mutableStateOf(settings.accountHandle) }
    var email by remember { mutableStateOf(settings.accountEmail) }
    var bio by remember { mutableStateOf(settings.bio) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NexisOrange,
        unfocusedBorderColor = extras.borderColor,
        cursorColor = NexisOrangeBright,
        focusedTextColor = NexisTextPrimary,
        unfocusedTextColor = NexisTextPrimary,
        focusedLabelColor = NexisOrangeBright,
        unfocusedLabelColor = NexisTextMuted,
        focusedContainerColor = NexisSurfaceElevated,
        unfocusedContainerColor = NexisSurfaceElevated,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NexisCharcoal,
        shape = RoundedCornerShape(26.dp),
        title = { Text("Edit Profile", style = MaterialTheme.typography.titleLarge, color = NexisTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it },
                    label = { Text("Handle") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Bio") },
                    maxLines = 2,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, handle, email, bio) }) {
                Text("Save", color = NexisOrangeBright)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NexisTextSecondary)
            }
        },
    )
}

@Composable
private fun FeedbackDialog(
    onDismiss: () -> Unit,
    onSubmit: (category: String, message: String) -> Unit,
) {
    val extras = LocalNexisVisualExtras.current
    val categories = listOf("Design", "Speed", "Voice", "Bug")
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NexisCharcoal,
        shape = RoundedCornerShape(26.dp),
        title = { Text("Send Feedback", style = MaterialTheme.typography.titleLarge, color = NexisTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        val active = cat == selectedCategory
                        Surface(
                            onClick = { selectedCategory = cat },
                            shape = RoundedCornerShape(50),
                            color = if (active) NexisOrangeContainer else NexisSurfaceElevated,
                            border = BorderStroke(1.dp, if (active) NexisOrange else extras.borderColor),
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) NexisOrangeBright else NexisTextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    placeholder = { Text("Tell us what you love or what we can improve...", color = NexisTextMuted) },
                    minLines = 3,
                    maxLines = 5,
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
                        .testTag("feedback_input_field"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSubmit(selectedCategory, message) },
                enabled = message.isNotBlank(),
            ) {
                Text(
                    "Send",
                    color = if (message.isNotBlank()) NexisOrangeBright else NexisTextMuted,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NexisTextSecondary)
            }
        },
    )
}
