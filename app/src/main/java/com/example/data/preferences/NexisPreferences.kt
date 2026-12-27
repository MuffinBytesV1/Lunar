package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.ai.NexisModel
import com.example.data.ai.ResponseStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nexisDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nexis_preferences"
)

data class NexisUserSettings(
    // Profile
    val displayName: String = "Lunar Explorer",
    val accountHandle: String = "@lunar.member",
    val accountEmail: String = "member@lunar.local",
    val bio: String = "Exploring ideas with Lunar",
    // AI settings
    val selectedModelId: String = NexisModel.FLASH_LITE.id,
    val responseStyleId: String = ResponseStyle.BALANCED.id,
    val streamingEnabled: Boolean = true,
    // Voice settings
    val autoSpeakVoiceReplies: Boolean = true,
    val speechRate: Float = 0.93f,
    val speechPitch: Float = 0.94f,
    val liveVoiceTranscript: Boolean = true,
    val voiceProfileId: String = LunarVoiceProfile.CLAUDE_WARM.id,
    // Appearance & Accessibility
    val fontScale: Float = 1.0f,
    val highContrastBorders: Boolean = false,
    val glowIntensity: Float = 1.25f,
    val reducedMotion: Boolean = false,
    val autoOptimizeLowEnd: Boolean = true,
    val orbStyleId: String = LunarOrbStyle.STAR.id,
    val backdropThemeId: String = LunarBackdropTheme.ANDROMEDA.id,
    val vfxPresetId: String = LunarVfxPreset.SHOOTING_STARS.id,
    val desktopWindowMode: Boolean = false,
    // Safety & Privacy
    val safeContentGuardrails: Boolean = true,
    val saveChatHistory: Boolean = true,
    val onDeviceVoicePrivacy: Boolean = false,
    // Usage & Credits (local session metrics)
    val voiceSessionsCount: Int = 0,
    val creditsUsedToday: Int = 0,
    val hydrogenMessages: Int = 0,
    val flashLiteMessages: Int = 0,
    val flashMessages: Int = 0,
    val lastUsageDayEpoch: Int = 0,
    val dailyCreditAllowance: Int = 500,
) {
    val selectedModel: NexisModel get() = NexisModel.fromId(selectedModelId)
    val responseStyle: ResponseStyle get() = ResponseStyle.fromId(responseStyleId)
    val orbStyle: LunarOrbStyle get() = LunarOrbStyle.fromId(orbStyleId)
    val backdropTheme: LunarBackdropTheme get() = LunarBackdropTheme.fromId(backdropThemeId)
    val vfxPreset: LunarVfxPreset get() = LunarVfxPreset.fromId(vfxPresetId)
    val voiceProfile: LunarVoiceProfile get() = LunarVoiceProfile.fromId(voiceProfileId)
}

class NexisPreferences(private val context: Context) {

    private object Keys {
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val ACCOUNT_HANDLE = stringPreferencesKey("account_handle")
        val ACCOUNT_EMAIL = stringPreferencesKey("account_email")
        val BIO = stringPreferencesKey("bio")
        val SELECTED_MODEL = stringPreferencesKey("selected_model_id_v2")
        val RESPONSE_STYLE = stringPreferencesKey("response_style_id")
        val STREAMING_ENABLED = booleanPreferencesKey("streaming_enabled")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_voice_replies")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val LIVE_TRANSCRIPT = booleanPreferencesKey("live_voice_transcript")
        val VOICE_PROFILE = stringPreferencesKey("voice_profile_id")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast_borders")
        val GLOW_INTENSITY = floatPreferencesKey("glow_intensity")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val AUTO_OPTIMIZE_LOW_END = booleanPreferencesKey("auto_optimize_low_end")
        val ORB_STYLE = stringPreferencesKey("orb_style_id_v3")
        val BACKDROP_THEME = stringPreferencesKey("backdrop_theme_id_v3")
        val VFX_PRESET = stringPreferencesKey("vfx_preset_id_v3")
        val DESKTOP_WINDOW_MODE = booleanPreferencesKey("desktop_window_mode")
        val SAFE_GUARDRAILS = booleanPreferencesKey("safe_content_guardrails")
        val SAVE_HISTORY = booleanPreferencesKey("save_chat_history")
        val VOICE_PRIVACY = booleanPreferencesKey("on_device_voice_privacy_v2")
        val VOICE_SESSIONS = intPreferencesKey("voice_sessions_count")
        val CREDITS_USED_TODAY = intPreferencesKey("credits_used_today")
        val HYDROGEN_MSGS = intPreferencesKey("hydrogen_messages")
        val FLASH_LITE_MSGS = intPreferencesKey("flash_lite_messages")
        val FLASH_MSGS = intPreferencesKey("flash_messages")
        val LAST_USAGE_DAY = intPreferencesKey("last_usage_day_epoch")
    }

    private fun currentEpochDay(): Int =
        (System.currentTimeMillis() / 86_400_000L).toInt()

    val settingsFlow: Flow<NexisUserSettings> = context.nexisDataStore.data.map { prefs ->
        val today = currentEpochDay()
        val storedDay = prefs[Keys.LAST_USAGE_DAY] ?: today
        val creditsToday = if (storedDay == today) prefs[Keys.CREDITS_USED_TODAY] ?: 0 else 0
        NexisUserSettings(
            displayName = prefs[Keys.DISPLAY_NAME] ?: "Lunar Explorer",
            accountHandle = prefs[Keys.ACCOUNT_HANDLE] ?: "@lunar.member",
            accountEmail = prefs[Keys.ACCOUNT_EMAIL] ?: "member@lunar.local",
            bio = prefs[Keys.BIO] ?: "Exploring ideas with Lunar",
            selectedModelId = prefs[Keys.SELECTED_MODEL] ?: NexisModel.FLASH_LITE.id,
            responseStyleId = prefs[Keys.RESPONSE_STYLE] ?: ResponseStyle.BALANCED.id,
            streamingEnabled = prefs[Keys.STREAMING_ENABLED] ?: true,
            autoSpeakVoiceReplies = prefs[Keys.AUTO_SPEAK] ?: true,
            speechRate = prefs[Keys.SPEECH_RATE] ?: 0.93f,
            speechPitch = prefs[Keys.SPEECH_PITCH] ?: 0.94f,
            liveVoiceTranscript = prefs[Keys.LIVE_TRANSCRIPT] ?: true,
            voiceProfileId = prefs[Keys.VOICE_PROFILE] ?: LunarVoiceProfile.CLAUDE_WARM.id,
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            highContrastBorders = prefs[Keys.HIGH_CONTRAST] ?: false,
            glowIntensity = prefs[Keys.GLOW_INTENSITY] ?: 1.25f,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            autoOptimizeLowEnd = prefs[Keys.AUTO_OPTIMIZE_LOW_END] ?: true,
            orbStyleId = prefs[Keys.ORB_STYLE] ?: LunarOrbStyle.STAR.id,
            backdropThemeId = prefs[Keys.BACKDROP_THEME] ?: LunarBackdropTheme.ANDROMEDA.id,
            vfxPresetId = prefs[Keys.VFX_PRESET] ?: LunarVfxPreset.SHOOTING_STARS.id,
            desktopWindowMode = prefs[Keys.DESKTOP_WINDOW_MODE] ?: false,
            safeContentGuardrails = prefs[Keys.SAFE_GUARDRAILS] ?: true,
            saveChatHistory = prefs[Keys.SAVE_HISTORY] ?: true,
            onDeviceVoicePrivacy = prefs[Keys.VOICE_PRIVACY] ?: false,
            voiceSessionsCount = prefs[Keys.VOICE_SESSIONS] ?: 0,
            creditsUsedToday = creditsToday,
            hydrogenMessages = prefs[Keys.HYDROGEN_MSGS] ?: 0,
            flashLiteMessages = prefs[Keys.FLASH_LITE_MSGS] ?: 0,
            flashMessages = prefs[Keys.FLASH_MSGS] ?: 0,
            lastUsageDayEpoch = storedDay,
        )
    }

    suspend fun updateProfile(name: String, handle: String, email: String, bio: String) {
        context.nexisDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = name.trim().ifEmpty { "Lunar Explorer" }
            prefs[Keys.ACCOUNT_HANDLE] = handle.trim().ifEmpty { "@lunar.member" }
            prefs[Keys.ACCOUNT_EMAIL] = email.trim().ifEmpty { "member@lunar.local" }
            prefs[Keys.BIO] = bio.trim()
        }
    }

    suspend fun setSelectedModel(model: NexisModel) {
        context.nexisDataStore.edit { it[Keys.SELECTED_MODEL] = model.id }
    }

    suspend fun setResponseStyle(style: ResponseStyle) {
        context.nexisDataStore.edit { it[Keys.RESPONSE_STYLE] = style.id }
    }

    suspend fun setStreamingEnabled(enabled: Boolean) {
        context.nexisDataStore.edit { it[Keys.STREAMING_ENABLED] = enabled }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.nexisDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.nexisDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.6f) }
    }

    suspend fun setSpeechPitch(pitch: Float) {
        context.nexisDataStore.edit { it[Keys.SPEECH_PITCH] = pitch.coerceIn(0.7f, 1.4f) }
    }

    suspend fun setLiveVoiceTranscript(enabled: Boolean) {
        context.nexisDataStore.edit { it[Keys.LIVE_TRANSCRIPT] = enabled }
    }

    suspend fun setFontScale(scale: Float) {
        context.nexisDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.9f, 1.25f) }
    }

    suspend fun setHighContrastBorders(enabled: Boolean) {
        context.nexisDataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun setGlowIntensity(intensity: Float) {
        context.nexisDataStore.edit { it[Keys.GLOW_INTENSITY] = intensity.coerceIn(0.4f, 1.65f) }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.nexisDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setAutoOptimizeLowEnd(enabled: Boolean) {
        context.nexisDataStore.edit { it[Keys.AUTO_OPTIMIZE_LOW_END] = enabled }
    }

    suspend fun setOrbStyle(style: LunarOrbStyle) {
        context.nexisDataStore.edit { it[Keys.ORB_STYLE] = style.id }
    }

    suspend fun setBackdropTheme(theme: LunarBackdropTheme) {
        context.nexisDataStore.edit { it[Keys.BACKDROP_THEME] = theme.id }
    }

    suspend fun setVfxPreset(preset: LunarVfxPreset) {
        context.nexisDataStore.edit { it[Keys.VFX_PRESET] = preset.id }
    }

    suspend fun setVoiceProfile(profile: LunarVoiceProfile) {
        context.nexisDataStore.edit {
            it[Keys.VOICE_PROFILE] = profile.id
            it[Keys.SPEECH_RATE] = profile.rate
            it[Keys.SPEECH_PITCH] = profile.pitch
        }
    }

    suspend fun setDesktopWindowMode(enabled: Boolean) {
        context.nexisDataStore.edit { it[Keys.DESKTOP_WINDOW_MODE] = enabled }
    }

    suspend fun setSafeGuardrails(enabled: Boolean) {
        context.nexisDataStore.edit { it[Keys.SAFE_GUARDRAILS] = enabled }
    }

    suspend fun setSaveChatHistory(enabled: Boolean) {
        context.nexisDataStore.edit { it[Keys.SAVE_HISTORY] = enabled }
    }

    suspend fun setOnDeviceVoicePrivacy(enabled: Boolean) {
        context.nexisDataStore.edit { it[Keys.VOICE_PRIVACY] = enabled }
    }

    suspend fun recordAiUsage(model: NexisModel, isVoice: Boolean) {
        context.nexisDataStore.edit { prefs ->
            val today = currentEpochDay()
            val storedDay = prefs[Keys.LAST_USAGE_DAY] ?: today
            val currentCredits = if (storedDay == today) prefs[Keys.CREDITS_USED_TODAY] ?: 0 else 0
            prefs[Keys.LAST_USAGE_DAY] = today
            prefs[Keys.CREDITS_USED_TODAY] = currentCredits + model.creditWeight
            if (isVoice) {
                prefs[Keys.VOICE_SESSIONS] = (prefs[Keys.VOICE_SESSIONS] ?: 0) + 1
            }
            when (model) {
                NexisModel.FLASH_LITE -> prefs[Keys.FLASH_LITE_MSGS] = (prefs[Keys.FLASH_LITE_MSGS] ?: 0) + 1
                NexisModel.FLASH -> prefs[Keys.FLASH_MSGS] = (prefs[Keys.FLASH_MSGS] ?: 0) + 1
                NexisModel.HYDROGEN -> prefs[Keys.HYDROGEN_MSGS] = (prefs[Keys.HYDROGEN_MSGS] ?: 0) + 1
            }
        }
    }

    suspend fun resetUsageCounters() {
        context.nexisDataStore.edit { prefs ->
            prefs[Keys.VOICE_SESSIONS] = 0
            prefs[Keys.CREDITS_USED_TODAY] = 0
            prefs[Keys.HYDROGEN_MSGS] = 0
            prefs[Keys.FLASH_LITE_MSGS] = 0
            prefs[Keys.FLASH_MSGS] = 0
        }
    }

    suspend fun resetPreferencesToDefault() {
        context.nexisDataStore.edit { prefs ->
            prefs[Keys.SELECTED_MODEL] = NexisModel.FLASH_LITE.id
            prefs[Keys.RESPONSE_STYLE] = ResponseStyle.BALANCED.id
            prefs[Keys.STREAMING_ENABLED] = true
            prefs[Keys.AUTO_SPEAK] = true
            prefs[Keys.SPEECH_RATE] = 0.93f
            prefs[Keys.SPEECH_PITCH] = 0.94f
            prefs[Keys.LIVE_TRANSCRIPT] = true
            prefs[Keys.VOICE_PROFILE] = LunarVoiceProfile.CLAUDE_WARM.id
            prefs[Keys.FONT_SCALE] = 1.0f
            prefs[Keys.HIGH_CONTRAST] = false
            prefs[Keys.GLOW_INTENSITY] = 1.25f
            prefs[Keys.REDUCED_MOTION] = false
            prefs[Keys.AUTO_OPTIMIZE_LOW_END] = true
            prefs[Keys.ORB_STYLE] = LunarOrbStyle.STAR.id
            prefs[Keys.BACKDROP_THEME] = LunarBackdropTheme.ANDROMEDA.id
            prefs[Keys.VFX_PRESET] = LunarVfxPreset.SHOOTING_STARS.id
            prefs[Keys.DESKTOP_WINDOW_MODE] = false
            prefs[Keys.SAFE_GUARDRAILS] = true
            prefs[Keys.SAVE_HISTORY] = true
            prefs[Keys.VOICE_PRIVACY] = false
        }
    }
}
