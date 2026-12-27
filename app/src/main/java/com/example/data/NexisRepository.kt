package com.example.data

import com.example.data.ai.NexisModel
import com.example.data.ai.ResponseStyle
import com.example.data.local.ConversationEntity
import com.example.data.local.FeedbackEntity
import com.example.data.local.MessageEntity
import com.example.data.local.NexisDao
import com.example.data.preferences.NexisPreferences
import com.example.data.preferences.NexisUserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExportSummary(
    val conversationCount: Int,
    val messageCount: Int,
    val feedbackCount: Int,
    val sizeBytes: Int,
    val jsonPayload: String,
)

class NexisRepository(
    private val dao: NexisDao,
    private val preferences: NexisPreferences,
) {
    val conversations: Flow<List<ConversationEntity>> = dao.observeConversations()
    val userMessageCount: Flow<Int> = dao.observeUserMessageCount()
    val totalMessageCount: Flow<Int> = dao.observeTotalMessageCount()
    val conversationCount: Flow<Int> = dao.observeConversationCount()
    val feedbackEntries: Flow<List<FeedbackEntity>> = dao.observeFeedback()
    val settings: Flow<NexisUserSettings> = preferences.settingsFlow

    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
        dao.observeMessages(conversationId)

    suspend fun getMessagesOnce(conversationId: Long): List<MessageEntity> =
        dao.getMessagesForConversation(conversationId)

    suspend fun createConversation(title: String, model: NexisModel): Long =
        dao.insertConversation(
            ConversationEntity(
                title = title.take(48).ifBlank { "New conversation" },
                modelId = model.id,
            )
        )

    suspend fun updateConversationMeta(id: Long, title: String, model: NexisModel) =
        dao.updateConversationMeta(
            id = id,
            title = title.take(48).ifBlank { "Conversation" },
            modelId = model.id,
            updatedAt = System.currentTimeMillis(),
        )

    suspend fun touchConversation(id: Long, model: NexisModel) =
        dao.touchConversation(
            id = id,
            modelId = model.id,
            updatedAt = System.currentTimeMillis(),
        )

    suspend fun deleteConversation(id: Long) = dao.deleteConversation(id)

    suspend fun clearAllConversations() = dao.clearAllConversations()

    suspend fun insertMessage(
        conversationId: Long,
        role: String,
        content: String,
        modelLabel: String = "",
        imageUri: String? = null,
        attachmentType: String? = null,
        attachmentMimeType: String? = null,
        isVoice: Boolean = false,
        isError: Boolean = false,
    ): Long = dao.insertMessage(
        MessageEntity(
            conversationId = conversationId,
            role = role,
            content = content,
            modelLabel = modelLabel,
            imageUri = imageUri,
            attachmentType = attachmentType,
            attachmentMimeType = attachmentMimeType,
            isVoice = isVoice,
            isError = isError,
        )
    )

    suspend fun updateMessageContent(
        id: Long,
        content: String,
        modelLabel: String,
        isError: Boolean = false,
    ) = dao.updateMessageContent(id, content, modelLabel, isError)

    suspend fun deleteMessage(id: Long) = dao.deleteMessage(id)

    suspend fun submitFeedback(category: String, message: String): Long =
        dao.insertFeedback(FeedbackEntity(category = category, message = message.trim()))

    // Preferences delegation
    suspend fun updateProfile(name: String, handle: String, email: String, bio: String) =
        preferences.updateProfile(name, handle, email, bio)

    suspend fun setSelectedModel(model: NexisModel) = preferences.setSelectedModel(model)
    suspend fun setResponseStyle(style: ResponseStyle) = preferences.setResponseStyle(style)
    suspend fun setStreamingEnabled(enabled: Boolean) = preferences.setStreamingEnabled(enabled)
    suspend fun setAutoSpeak(enabled: Boolean) = preferences.setAutoSpeak(enabled)
    suspend fun setSpeechRate(rate: Float) = preferences.setSpeechRate(rate)
    suspend fun setSpeechPitch(pitch: Float) = preferences.setSpeechPitch(pitch)
    suspend fun setLiveVoiceTranscript(enabled: Boolean) = preferences.setLiveVoiceTranscript(enabled)
    suspend fun setFontScale(scale: Float) = preferences.setFontScale(scale)
    suspend fun setHighContrastBorders(enabled: Boolean) = preferences.setHighContrastBorders(enabled)
    suspend fun setGlowIntensity(intensity: Float) = preferences.setGlowIntensity(intensity)
    suspend fun setReducedMotion(enabled: Boolean) = preferences.setReducedMotion(enabled)
    suspend fun setAutoOptimizeLowEnd(enabled: Boolean) = preferences.setAutoOptimizeLowEnd(enabled)
    suspend fun setOrbStyle(style: com.example.data.preferences.LunarOrbStyle) = preferences.setOrbStyle(style)
    suspend fun setBackdropTheme(theme: com.example.data.preferences.LunarBackdropTheme) = preferences.setBackdropTheme(theme)
    suspend fun setVfxPreset(preset: com.example.data.preferences.LunarVfxPreset) = preferences.setVfxPreset(preset)
    suspend fun setVoiceProfile(profile: com.example.data.preferences.LunarVoiceProfile) = preferences.setVoiceProfile(profile)
    suspend fun setDesktopWindowMode(enabled: Boolean) = preferences.setDesktopWindowMode(enabled)
    suspend fun setSafeGuardrails(enabled: Boolean) = preferences.setSafeGuardrails(enabled)
    suspend fun setSaveChatHistory(enabled: Boolean) = preferences.setSaveChatHistory(enabled)
    suspend fun setOnDeviceVoicePrivacy(enabled: Boolean) = preferences.setOnDeviceVoicePrivacy(enabled)
    suspend fun recordAiUsage(model: NexisModel, isVoice: Boolean) =
        preferences.recordAiUsage(model, isVoice)
    suspend fun resetUsageCounters() = preferences.resetUsageCounters()
    suspend fun resetPreferencesToDefault() = preferences.resetPreferencesToDefault()

    suspend fun buildDataExport(): ExportSummary {
        val currentSettings = preferences.settingsFlow.first()
        val convos = dao.getAllConversationsOnce()
        val msgs = dao.getAllMessagesOnce()
        val feedbacks = dao.getAllFeedbackOnce()
        val msgsByConvo = msgs.groupBy { it.conversationId }
        val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)

        val root = JSONObject().apply {
            put("app", "Lunar-The Next Gen AI")
            put("assistant", "Lunar")
            put("creator", "MuffinBytes")
            put("exportedAt", isoFormatter.format(Date()))
            put(
                "profile",
                JSONObject().apply {
                    put("displayName", currentSettings.displayName)
                    put("handle", currentSettings.accountHandle)
                    put("email", currentSettings.accountEmail)
                    put("bio", currentSettings.bio)
                }
            )
            put(
                "usageStatistics",
                JSONObject().apply {
                    put("conversations", convos.size)
                    put("messages", msgs.size)
                    put("voiceSessions", currentSettings.voiceSessionsCount)
                    put("creditsUsedToday", currentSettings.creditsUsedToday)
                    put("hydrogenMessages", currentSettings.hydrogenMessages)
                    put("flashLiteMessages", currentSettings.flashLiteMessages)
                    put("flashMessages", currentSettings.flashMessages)
                }
            )
            put(
                "conversations",
                JSONArray().apply {
                    convos.forEach { convo ->
                        put(
                            JSONObject().apply {
                                put("id", convo.id)
                                put("title", convo.title)
                                put("modelId", convo.modelId)
                                put("createdAt", isoFormatter.format(Date(convo.createdAt)))
                                put("updatedAt", isoFormatter.format(Date(convo.updatedAt)))
                                put(
                                    "messages",
                                    JSONArray().apply {
                                        msgsByConvo[convo.id].orEmpty().forEach { msg ->
                                            put(
                                                JSONObject().apply {
                                                    put("role", msg.role)
                                                    put("content", msg.content)
                                                    put("model", msg.modelLabel)
                                                    put("isVoice", msg.isVoice)
                                                    put("timestamp", isoFormatter.format(Date(msg.timestamp)))
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        )
                    }
                }
            )
            put(
                "feedback",
                JSONArray().apply {
                    feedbacks.forEach { entry ->
                        put(
                            JSONObject().apply {
                                put("category", entry.category)
                                put("message", entry.message)
                                put("createdAt", isoFormatter.format(Date(entry.createdAt)))
                            }
                        )
                    }
                }
            )
        }
        val payload = root.toString(2)
        return ExportSummary(
            conversationCount = convos.size,
            messageCount = msgs.size,
            feedbackCount = feedbacks.size,
            sizeBytes = payload.toByteArray(Charsets.UTF_8).size,
            jsonPayload = payload,
        )
    }
}
