package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stream
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.TextFields
import androidx.core.content.ContextCompat
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ai.NexisModel
import com.example.data.ai.ResponseStyle
import com.example.data.diagnostics.DevicePerformanceProfile
import com.example.data.diagnostics.HealthCheckReport
import com.example.data.preferences.LunarBackdropTheme
import com.example.data.preferences.LunarOrbStyle
import com.example.data.preferences.LunarVfxPreset
import com.example.data.preferences.LunarVoiceProfile
import com.example.data.preferences.NexisUserSettings
import com.example.data.voice.VoicePhase
import com.example.data.voice.WakeWordState
import com.example.ui.components.LunarSpaceBackdrop
import com.example.ui.components.NexisOrb
import com.example.ui.theme.LocalNexisVisualExtras
import com.example.ui.theme.NexisBlack
import com.example.ui.theme.NexisCharcoal
import com.example.ui.theme.NexisError
import com.example.ui.theme.NexisOrange
import com.example.ui.theme.NexisOrangeBright
import com.example.ui.theme.NexisOrangeContainer
import com.example.ui.theme.NexisSerifFontFamily
import com.example.ui.theme.NexisSuccess
import com.example.ui.theme.NexisSurfaceElevated
import com.example.ui.theme.NexisSurfaceHigh
import com.example.ui.theme.NexisTextMuted
import com.example.ui.theme.NexisTextPrimary
import com.example.ui.theme.NexisTextSecondary
import kotlin.math.abs

@Composable
fun SettingsScreen(
    settings: NexisUserSettings,
    wakeWordState: WakeWordState,
    performanceProfile: DevicePerformanceProfile,
    healthReport: HealthCheckReport,
    onSelectModel: (NexisModel) -> Unit,
    onSelectResponseStyle: (ResponseStyle) -> Unit,
    onToggleStreaming: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit,
    onToggleLiveTranscript: (Boolean) -> Unit,
    onGlowIntensityChange: (Float) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onToggleAutoOptimize: (Boolean) -> Unit,
    onToggleHighContrast: (Boolean) -> Unit,
    onSelectOrbStyle: (LunarOrbStyle) -> Unit,
    onSelectBackdropTheme: (LunarBackdropTheme) -> Unit,
    onSelectVfxPreset: (LunarVfxPreset) -> Unit,
    onSelectVoiceProfile: (LunarVoiceProfile) -> Unit,
    onPreviewVoiceProfile: (LunarVoiceProfile) -> Unit,
    onToggleDesktopWindowMode: (Boolean) -> Unit,
    onStartWakeWord: () -> Unit,
    onStopWakeWord: () -> Unit,
    onRunHealthCheck: () -> Unit,
    onResetStuckServices: () -> Unit,
    onClearHistory: () -> Unit,
    onResetPreferences: () -> Unit,
    onOpenProfile: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extras = LocalNexisVisualExtras.current
    var showResetConfirm by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val wakePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val micGranted = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (micGranted) onStartWakeWord()
    }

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
                .testTag("settings_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = NexisSerifFontFamily,
                    ),
                    color = NexisTextPrimary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            item {
                ProfileSectionCard(title = "Account & Access") {
                    ProfileActionRow(
                        icon = Icons.Filled.AutoAwesome,
                        title = settings.displayName,
                        subtitle = "${settings.accountHandle} · ∞ Unlimited Access",
                        onClick = onOpenProfile,
                        testTag = "settings_open_profile_row",
                    )
                }
            }

            // Visual Studio: Planet / Star, Background & VFX customization
            item {
                ProfileSectionCard(title = "Visual Studio · Planets & Sky") {
                    // Live mini preview stage
                    var previewBlackHole by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(
                                width = 1.dp,
                                color = settings.orbStyle.accentColor.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(22.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        LunarSpaceBackdrop(
                            energy = 0.14f,
                            scrimAlpha = 0.12f,
                            showMeteors = true,
                            forceBlackHole = previewBlackHole,
                            modifier = Modifier.fillMaxSize(),
                        )
                        NexisOrb(
                            phase = VoicePhase.IDLE,
                            overrideStyle = settings.orbStyle,
                            modifier = Modifier
                                .padding(bottom = 18.dp)
                                .size(112.dp),
                        )
                        if (settings.backdropTheme == LunarBackdropTheme.CHRISTMAS_GALAXIES) {
                            Surface(
                                onClick = { previewBlackHole = !previewBlackHole },
                                shape = RoundedCornerShape(50),
                                color = if (previewBlackHole) Color(0xCCFFB74D) else Color.Black.copy(alpha = 0.56f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .testTag("settings_preview_blackhole_toggle"),
                            ) {
                                Text(
                                    text = if (previewBlackHole) "Galaxies View" else "Preview Black Hole",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (previewBlackHole) Color.Black else NexisTextPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.56f),
                            border = BorderStroke(1.dp, settings.orbStyle.accentColor.copy(alpha = 0.40f)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp),
                        ) {
                            Text(
                                text = "${settings.orbStyle.emoji} ${settings.orbStyle.label}  ·  ${settings.backdropTheme.label}  ·  ${settings.vfxPreset.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NexisTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Centerpiece Star or Planet",
                        style = MaterialTheme.typography.titleMedium,
                        color = NexisTextPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(LunarOrbStyle.entries, key = { it.id }) { style ->
                            val selected = style == settings.orbStyle
                            Surface(
                                onClick = { onSelectOrbStyle(style) },
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) style.accentColor.copy(alpha = 0.18f) else NexisSurfaceElevated,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) style.accentColor else extras.borderColor,
                                ),
                                modifier = Modifier.testTag("settings_orb_${style.id}"),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Text(text = style.emoji, style = MaterialTheme.typography.titleLarge)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) style.accentColor else NexisTextPrimary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Sky & Background",
                        style = MaterialTheme.typography.titleMedium,
                        color = NexisTextPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(LunarBackdropTheme.entries, key = { it.id }) { theme ->
                            val selected = theme == settings.backdropTheme
                            Surface(
                                onClick = { onSelectBackdropTheme(theme) },
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) NexisOrangeContainer else NexisSurfaceElevated,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) NexisOrange else extras.borderColor,
                                ),
                                modifier = Modifier.testTag("settings_backdrop_${theme.id}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(theme.previewTop, theme.previewBottom),
                                                ),
                                            )
                                            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                                    )
                                    Text(
                                        text = "${theme.emoji} ${theme.label}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) NexisOrangeBright else NexisTextSecondary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Live VFX Effect",
                        style = MaterialTheme.typography.titleMedium,
                        color = NexisTextPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(LunarVfxPreset.entries, key = { it.id }) { preset ->
                            SelectablePill(
                                label = "${preset.emoji} ${preset.label}",
                                selected = preset == settings.vfxPreset,
                                onClick = { onSelectVfxPreset(preset) },
                                modifier = Modifier.testTag("settings_vfx_${preset.id}"),
                            )
                        }
                    }
                }
            }

            // AI Engine Preferences
            item {
                ProfileSectionCard(title = "AI & Model") {
                    Text(
                        text = "Active Model",
                        style = MaterialTheme.typography.titleMedium,
                        color = NexisTextPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NexisModel.entries.forEach { model ->
                            val selected = model == settings.selectedModel
                            SelectablePill(
                                label = model.shortName,
                                selected = selected,
                                onClick = { onSelectModel(model) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_model_${model.name.lowercase()}"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Lunar Response Style",
                        style = MaterialTheme.typography.titleMedium,
                        color = NexisTextPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ResponseStyle.entries.chunked(2).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                row.forEach { style ->
                                    SelectablePill(
                                        label = style.label,
                                        selected = style == settings.responseStyle,
                                        onClick = { onSelectResponseStyle(style) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = settings.responseStyle.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = NexisTextMuted,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                    )

                    SectionHairline()
                    ProfileSwitchRow(
                        icon = Icons.Filled.Stream,
                        title = "Streaming Text",
                        subtitle = "Reveal Lunar's response word by word",
                        checked = settings.streamingEnabled,
                        onCheckedChange = onToggleStreaming,
                        testTag = "settings_streaming_toggle",
                    )
                }
            }

            // Voice & Audio Preferences
            item {
                ProfileSectionCard(title = "Voice Assistant") {
                    ProfileSwitchRow(
                        icon = Icons.Filled.Mic,
                        title = "\"Hey Lunar\" Hands-Free",
                        subtitle = if (wakeWordState.isActive) {
                            "Active · ${wakeWordState.statusText}"
                        } else {
                            "Requests mic permission. Runs with a notification while screen is on (Android blocks powered-off wake listening)."
                        },
                        checked = wakeWordState.isActive,
                        onCheckedChange = { enabled ->
                            if (enabled) {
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
                                else wakePermLauncher.launch(needed.toTypedArray())
                            } else {
                                onStopWakeWord()
                            }
                        },
                        testTag = "settings_wake_word_toggle",
                    )
                    SectionHairline()
                    ProfileSwitchRow(
                        icon = Icons.Filled.RecordVoiceOver,
                        title = "Auto-Speak Replies",
                        subtitle = "Read Lunar's answers aloud with natural warm TTS",
                        checked = settings.autoSpeakVoiceReplies,
                        onCheckedChange = onToggleAutoSpeak,
                        testTag = "settings_autospeak_toggle",
                    )
                    SectionHairline()
                    ProfileSwitchRow(
                        icon = Icons.Filled.Subtitles,
                        title = "Live Transcript",
                        subtitle = "Display live speech text beneath the orb",
                        checked = settings.liveVoiceTranscript,
                        onCheckedChange = onToggleLiveTranscript,
                    )
                    SectionHairline()
                    Text(
                        text = "Voice Profile",
                        style = MaterialTheme.typography.titleMedium,
                        color = NexisTextPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LunarVoiceProfile.entries.forEach { profile ->
                            SelectablePill(
                                label = profile.label,
                                selected = profile == settings.voiceProfile,
                                onClick = { onSelectVoiceProfile(profile) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_voice_${profile.id}"),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = settings.voiceProfile.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = NexisTextMuted,
                            modifier = Modifier.weight(1f),
                        )
                        FilledTonalButton(
                            onClick = { onPreviewVoiceProfile(settings.voiceProfile) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = NexisOrangeContainer,
                                contentColor = NexisOrangeBright,
                            ),
                            modifier = Modifier.testTag("settings_voice_preview_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Preview voice",
                                modifier = Modifier.size(18.dp),
                            )
                            Text("Preview", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Text(
                        text = "Uses your device's warmest built-in neural English voice tuned for calm, human-like pacing (proprietary third-party voice clones cannot be bundled).",
                        style = MaterialTheme.typography.labelSmall,
                        color = NexisTextMuted,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                    SectionHairline()
                    SettingSliderRow(
                        label = "Speech Rate",
                        valueLabel = String.format("%.2fx", settings.speechRate),
                        value = settings.speechRate,
                        valueRange = 0.75f..1.45f,
                        onValueChange = onSpeechRateChange,
                    )
                    SettingSliderRow(
                        label = "Voice Pitch",
                        valueLabel = String.format("%.2f", settings.speechPitch),
                        value = settings.speechPitch,
                        valueRange = 0.8f..1.3f,
                        onValueChange = onSpeechPitchChange,
                    )
                }
            }

            // Appearance & Performance
            item {
                ProfileSectionCard(title = "Appearance & Performance") {
                    Text(
                        text = "Orange Glow Intensity",
                        style = MaterialTheme.typography.titleMedium,
                        color = NexisTextPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("Subtle" to 0.75f, "Bright" to 1.25f, "Radiant" to 1.6f).forEach { (label, glow) ->
                            SelectablePill(
                                label = label,
                                selected = abs(settings.glowIntensity - glow) < 0.12f,
                                onClick = { onGlowIntensityChange(glow) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Editorial Serif Scale",
                        style = MaterialTheme.typography.titleMedium,
                        color = NexisTextPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("Standard" to 1.0f, "Large" to 1.12f, "X-Large" to 1.22f).forEach { (label, scale) ->
                            SelectablePill(
                                label = label,
                                selected = abs(settings.fontScale - scale) < 0.03f,
                                onClick = { onFontScaleChange(scale) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    SectionHairline()
                    ProfileSwitchRow(
                        icon = Icons.Filled.DesktopWindows,
                        title = "PC / Windows Window Mode",
                        subtitle = "Red exit, dark-yellow minimize & green split/maximize bar (auto-on for tablets & PC screens)",
                        checked = settings.desktopWindowMode,
                        onCheckedChange = onToggleDesktopWindowMode,
                        testTag = "settings_desktop_window_toggle",
                    )
                    SectionHairline()
                    ProfileSwitchRow(
                        icon = Icons.Filled.AutoAwesome,
                        title = "Auto-Optimize for Device",
                        subtitle = "Detected ${performanceProfile.deviceClass.label} · ${performanceProfile.tier.label} (${performanceProfile.totalRamMb} MB RAM · ${performanceProfile.cpuCores} cores)",
                        checked = settings.autoOptimizeLowEnd,
                        onCheckedChange = onToggleAutoOptimize,
                        testTag = "settings_auto_optimize_toggle",
                    )
                    SectionHairline()
                    ProfileSwitchRow(
                        icon = Icons.Filled.Speed,
                        title = "Reduced Motion",
                        subtitle = "Lightweight static orb & sky for maximum battery savings",
                        checked = settings.reducedMotion,
                        onCheckedChange = onToggleReducedMotion,
                        testTag = "settings_reduced_motion_toggle",
                    )
                    SectionHairline()
                    ProfileSwitchRow(
                        icon = Icons.Filled.Palette,
                        title = "High-Contrast Borders",
                        subtitle = "Crisper amber outlines around panels",
                        checked = settings.highContrastBorders,
                        onCheckedChange = onToggleHighContrast,
                    )
                }
            }

            // Self-Check & Auto-Recovery Diagnostics
            item {
                ProfileSectionCard(title = "Self-Check & Recovery") {
                    AboutInfoRow(
                        "System Health",
                        if (healthReport.overallHealthy) "Healthy" else "Needs attention",
                    )
                    SectionHairline()
                    AboutInfoRow("Network", if (healthReport.networkOnline) "Online" else "Offline")
                    SectionHairline()
                    AboutInfoRow("Memory Headroom", "${healthReport.memoryHeadroomPercent}%")
                    SectionHairline()
                    AboutInfoRow("Caught Errors", "${healthReport.recordedErrorCount}")
                    if (!healthReport.lastErrorSummary.isNullOrBlank()) {
                        Text(
                            text = healthReport.lastErrorSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = NexisTextMuted,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        )
                    }
                    SectionHairline()
                    ProfileActionRow(
                        icon = Icons.Filled.Healing,
                        title = "Run Self-Check",
                        subtitle = "Last checked ${healthReport.timestampLabel}",
                        tint = NexisSuccess,
                        onClick = onRunHealthCheck,
                    )
                    SectionHairline()
                    ProfileActionRow(
                        icon = Icons.Filled.RestartAlt,
                        title = "Recover Stuck Services",
                        subtitle = "Cancels stalled replies, resets voice & clears error log",
                        onClick = onResetStuckServices,
                    )
                    Text(
                        text = "Note: Android & Google Play do not allow apps to rewrite their own code or silently self-update. Install updates from the app release whenever available.",
                        style = MaterialTheme.typography.labelSmall,
                        color = NexisTextMuted,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                }
            }

            // Data Management
            item {
                ProfileSectionCard(title = "Data & Reset") {
                    ProfileActionRow(
                        icon = Icons.Filled.DeleteOutline,
                        title = "Clear All Conversations",
                        subtitle = "Remove all locally stored chat threads",
                        tint = NexisError,
                        onClick = { showClearConfirm = true },
                    )
                    SectionHairline()
                    ProfileActionRow(
                        icon = Icons.Filled.RestartAlt,
                        title = "Reset Preferences",
                        subtitle = "Restore default model, voice & display settings",
                        onClick = { showResetConfirm = true },
                    )
                }
            }

            // About Lunar
            item {
                ProfileSectionCard(title = "About Lunar") {
                    AboutInfoRow("App", "Lunar-The Next Gen AI")
                    SectionHairline()
                    AboutInfoRow("Creator", "MuffinBytes")
                    SectionHairline()
                    AboutInfoRow("Version", "1.0.0")
                    SectionHairline()
                    AboutInfoRow("AI Engine", "Firebase AI Logic · Active")
                    SectionHairline()
                    AboutInfoRow("Typography", "Lora Serif · JetBrains Mono")
                    SectionHairline()
                    AboutInfoRow("Platform Modes", "Android Adaptive + Desktop Chrome")
                    SectionHairline()
                    AboutInfoRow("Palette", "OLED Black & Dynamic World Accent")
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = NexisCharcoal,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Clear all conversations?", color = NexisTextPrimary) },
            text = { Text("All saved messages will be deleted from this device.", color = NexisTextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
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

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = NexisCharcoal,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Reset preferences?", color = NexisTextPrimary) },
            text = { Text("Your profile info and chat history will stay intact.", color = NexisTextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetPreferences()
                        showResetConfirm = false
                    },
                ) { Text("Reset", color = NexisOrangeBright) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = NexisTextSecondary)
                }
            },
        )
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalNexisVisualExtras.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) NexisOrangeContainer else NexisSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) NexisOrange else extras.borderColor),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) NexisOrangeBright else NexisTextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun SettingSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = MaterialTheme.typography.titleMedium, color = NexisTextPrimary)
            Text(text = valueLabel, style = MaterialTheme.typography.labelLarge, color = NexisOrangeBright)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = NexisOrangeBright,
                activeTrackColor = NexisOrange,
                inactiveTrackColor = NexisSurfaceHigh,
            ),
        )
    }
}

@Composable
private fun AboutInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = NexisTextSecondary)
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = NexisTextPrimary)
    }
}
