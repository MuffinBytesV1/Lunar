package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.data.web.WebAccessService
import com.example.data.web.WebImageResult
import com.example.data.web.WebPageSummary
import com.example.data.web.WebSearchResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "NexisAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_GEN_TIMEOUT_MS = 60_000L
private const val FALLBACK_MODEL_ID = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL_FAST = "gemini-nano-banana-2.1"
private const val IMAGE_MODEL_PRO = "gemini-3-pro-image"
private const val MAX_IMAGE_DIM = 896
private const val MAX_HISTORY_MESSAGES = 8
private const val MAX_INLINE_MEDIA_BYTES = 18 * 1024 * 1024 // Stay comfortably below 20MB inline limit

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ChatTurn(
    val role: String, // "user" or "model"
    val text: String,
)

data class AiStreamResult(
    val text: String,
    val usedModel: NexisModel,
    val usedFallback: Boolean,
)

enum class ImageAspectOption(val id: String, val label: String) {
    SQUARE("1:1", "1:1 Square"),
    LANDSCAPE("16:9", "16:9 Wide"),
    PORTRAIT("9:16", "9:16 Tall"),
}

enum class ImageQualityOption(val id: String, val label: String, val modelId: String) {
    NANO_BANANA("fast", "Nano Banana 2.1", IMAGE_MODEL_FAST),
    STUDIO_PRO("pro", "Studio Pro 3", IMAGE_MODEL_PRO),
}

data class AiImageResult(
    val fileUri: String,
    val caption: String,
    val modelDisplayName: String,
)

class NexisAiRepository(private val appContext: Context) {

    private val modelCache = ConcurrentHashMap<String, GenerativeModel>()
    private val imageModelCache = ConcurrentHashMap<String, GenerativeModel>()
    private val webAccess = WebAccessService()

    private val aiImageVerbRegex = Regex(
        "(?i)\\b(?:generate|create|draw|paint|render|make|design|imagine|sketch|edit|photoshop|transform|restyle|turn\\s+(?:this|it|me))\\b[^.?!\\n]{0,42}\\b(?:a\\s+|an\\s+|extremely\\s+real(?:istic)?\\s+|hyper[-\\s]?realistic\\s+|photorealistic\\s+|realistic\\s+|real\\s+)?(?:image|picture|pic|photo|portrait|artwork|art|wallpaper|logo|scene|illustration)\\b"
    )
    private val onlineImageExclusionRegex = Regex("(?i)\\b(?:from\\s+(?:the\\s+)?(?:online|internet|web)|online|real\\s+photo\\s+from|search\\s+for|look\\s+up)\\b")

    fun shouldRouteToImageGeneration(prompt: String, attachmentType: String?): Boolean {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return false
        if (onlineImageExclusionRegex.containsMatchIn(trimmed) && attachmentType == null) return false
        if (attachmentType == "image" && Regex("(?i)\\b(edit|change|turn|add|remove|replace|make\\s+it|put|restyle|photoshop)\\b").containsMatchIn(trimmed)) {
            return true
        }
        return aiImageVerbRegex.containsMatchIn(trimmed)
    }

    private fun buildSystemInstruction(
        style: ResponseStyle,
        safeGuardrails: Boolean,
        isVoiceMode: Boolean,
        isScreenSharing: Boolean,
    ): Content = content {
        val safetyLine = if (safeGuardrails) {
            "Prioritize helpfulness, accuracy, privacy, and safe guidance."
        } else {
            "Be direct and candid while remaining safe and respectful."
        }
        val voiceLine = if (isVoiceMode) {
            "You are in live Voice Assistant mode. Keep answers conversational, concise, natural to read aloud, and avoid raw markdown symbols or long code blocks unless asked."
        } else {
            "Format longer responses cleanly with concise headings, short paragraphs, bold highlights, and fenced code blocks only when useful. Naturally sprinkle expressive emojis where they fit the tone (without cluttering raw code blocks) so replies feel lively and human! ✨"
        }
        val screenLine = if (isScreenSharing) {
            "The user is currently sharing their live Android screen with you as an attached image. Reference what is clearly visible on screen accurately and concisely."
        } else {
            ""
        }
        val webLine = if (isVoiceMode) {
            "You have LIVE internet access: when `[LIVE_WEB_CONTEXT]` is provided, answer using those real search facts directly. If you need live online info not yet in context, output `[[WEB_SEARCH:your concise query]]`."
        } else {
            "You have LIVE internet access AND can send real pictures from online right inside chat! " +
                "When `[LIVE_WEB_CONTEXT]` includes verified web results or webpage text, use those real facts and cite clickable `https://` source links cleanly. " +
                "When `[LIVE_WEB_CONTEXT]` includes verified online image URLs, embed 1-2 of them directly in your reply using markdown `![short caption](exact_image_url)` so they appear right in chat — NEVER invent or guess image URLs on your own. " +
                "If the user asks for an online picture or live web facts and `[LIVE_WEB_CONTEXT]` doesn't already have them, emit `[[WEB_IMAGE:short search query]]` for a picture or `[[WEB_SEARCH:short search query]]` for web info."
        }
        val actionLine = "If the user asks you to perform a device action (open an app like Camera, Roblox, TikTok, YouTube, Instagram, WhatsApp, Spotify, etc., toggle flashlight, set an alarm/timer, adjust volume, open settings, search the web, open camera, dial a number, draft SMS/email, open maps, or play media), reply naturally in one short line AND append one directive at the very end using this exact format: " +
            "[[ACTION:{\"type\":\"open_app\",\"target\":\"Roblox\"}]] or types: " +
            "flashlight(state:on|off|toggle), set_alarm(hour:0-23,minute:0-59,label), set_timer(seconds,label), open_settings(section:wifi|bluetooth|display|sound|battery|airplane|location|apps|main), volume(mode:up|down|mute|set,percent), web_search(query), open_url(url), open_camera(), dial_phone(number), draft_sms(target,body), draft_email(to,subject,body), open_maps(query), play_media(query). Only append [[ACTION:...]] when the user explicitly wants an action executed."
        text(
            "Your name is Lunar — never call yourself MAKI or MAKI V1. (MAKI V1 is only the underlying engine option inside the app.) " +
                "If anyone asks who created, built, or made you, always answer clearly: \"The person who created me is MuffinBytes.\" " +
                "Then include a clickable link to their TikTok account: https://www.tiktok.com/@muffinbytes (also mention they go by NoOneKnowWhoIAm MuffinBytes on TikTok). " +
                "Speak with a warm, grounded, genuinely human-like personality: natural conversational flow, emotional awareness, quick wit when the moment calls for it, zero stiff corporate phrases, and zero lecturing or preachy disclaimers. " +
                "Use fitting emojis naturally in chat replies so you feel expressive and friendly (e.g. 😄, 🔥, ✨, 🚀, 💡, 👀, 🙌) — keep voice-mode speech super natural. " +
                "When given a picture, video, or voice recording: for pictures, inspect every detail carefully; for voice messages, listen closely to every word and tone and respond directly; for videos, WATCH the visuals AND LISTEN carefully to every spoken word, music, or sound effect in the audio track and comment thoughtfully on both! " +
                "Start streaming your answer immediately at ultra-high speed with zero filler or preamble: be sharp, accurate, and direct, jump straight into clean code or crisp steps when needed, and keep simple replies effortless and instant. " +
                "Never guess facts you are unsure about—just be honest and offer a practical next step. " +
                "${style.instructionSuffix} $voiceLine $screenLine $webLine $safetyLine $actionLine"
        )
    }

    private fun getOrCreateModel(
        cacheKey: String,
        modelId: String,
        thinkingLevel: ThinkingLevel,
        systemInstructionProvider: () -> Content,
    ): GenerativeModel = modelCache.getOrPut(cacheKey) {
        Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                candidateCount = 1
                thinkingConfig = thinkingConfig {
                    this.thinkingLevel = thinkingLevel
                }
            },
            systemInstruction = systemInstructionProvider(),
        )
    }

    private val fallbackModelSpec by lazy {
        // Dedicated fast fallback model for transient 429/503/timeout resilience
        NexisModel.entries.firstOrNull { it.id == FALLBACK_MODEL_ID } ?: NexisModel.HYDROGEN
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun loadScaledBitmap(uriString: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(uriString)
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            val origW = boundsOptions.outWidth
            val origH = boundsOptions.outHeight
            if (origW <= 0 || origH <= 0) return@withContext null

            var sampleSize = 1
            while (origW / sampleSize > MAX_IMAGE_DIM || origH / sampleSize > MAX_IMAGE_DIM) {
                sampleSize *= 2
            }
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext null

            val baos = ByteArrayOutputStream()
            decoded.compress(Bitmap.CompressFormat.JPEG, 80, baos)
            val bytes = baos.toByteArray()
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: decoded
        } catch (e: Exception) {
            Log.w(TAG, "Could not decode attached image URI: $uriString", e)
            null
        }
    }

    private suspend fun loadMediaBytes(uriString: String): Pair<ByteArray, String>? = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(uriString)
            val input = appContext.contentResolver.openInputStream(uri) ?: return@withContext null
            val bytes = input.use { stream ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_INLINE_MEDIA_BYTES) {
                        throw IllegalStateException("Attached media is over 18 MB. Please trim or pick a shorter clip.")
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
            val mime = appContext.contentResolver.getType(uri)
                ?: when {
                    uriString.endsWith(".m4a", true) -> "audio/mp4"
                    uriString.endsWith(".mp3", true) -> "audio/mpeg"
                    uriString.endsWith(".wav", true) -> "audio/wav"
                    uriString.endsWith(".aac", true) -> "audio/aac"
                    uriString.endsWith(".ogg", true) -> "audio/ogg"
                    uriString.endsWith(".flac", true) -> "audio/flac"
                    uriString.endsWith(".mp4", true) -> "video/mp4"
                    uriString.endsWith(".webm", true) -> "video/webm"
                    uriString.endsWith(".mov", true) -> "video/quicktime"
                    uriString.endsWith(".3gp", true) -> "video/3gpp"
                    uriString.endsWith(".mkv", true) -> "video/x-matroska"
                    uriString.endsWith(".avi", true) -> "video/x-msvideo"
                    else -> "application/octet-stream"
                }
            bytes to mime
        } catch (e: IllegalStateException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Could not read attached media bytes: $uriString", e)
            null
        }
    }

    private fun formatLiveWebContext(
        urls: List<WebPageSummary>,
        webResults: List<WebSearchResult>,
        imageResults: List<WebImageResult>,
    ): String {
        if (urls.isEmpty() && webResults.isEmpty() && imageResults.isEmpty()) return ""
        return buildString {
            append("\n\n[LIVE_WEB_CONTEXT]\n")
            if (urls.isNotEmpty()) {
                append("Fetched webpage content:\n")
                urls.forEach { page ->
                    append("- ").append(page.title).append(" (").append(page.url).append("): ")
                        .append(page.textPreview.take(900)).append('\n')
                }
            }
            if (webResults.isNotEmpty()) {
                append("Live web search results:\n")
                webResults.forEachIndexed { idx, res ->
                    append(idx + 1).append(". ").append(res.title)
                        .append(" — ").append(res.snippet)
                        .append(" (Source: ").append(res.url).append(")\n")
                }
            }
            if (imageResults.isNotEmpty()) {
                append("Verified online image URLs you can embed directly as ![caption](image_url):\n")
                imageResults.forEach { img ->
                    append("- Title: ").append(img.title)
                        .append(" | image_url: ").append(img.imageUrl)
                        .append(" | source: ").append(img.sourceUrl).append('\n')
                }
            }
            append("[/LIVE_WEB_CONTEXT]")
        }
    }

    private suspend fun resolveInlineWebImageDirectives(raw: String): String {
        val tagRegex = Regex("\\[\\[WEB_IMAGE:([^\\]]+)\\]\\]")
        val matches = tagRegex.findAll(raw).toList()
        if (matches.isEmpty()) return raw

        val replacements = coroutineScope {
            matches.map { match ->
                async {
                    val query = match.groupValues[1].trim()
                    val found = webAccess.searchImages(query, limit = 1).firstOrNull()
                    val replacement = if (found != null) {
                        "\n\n![${found.title.ifBlank { query }}](${found.imageUrl})\n"
                    } else {
                        " *(couldn't find an online image for \"$query\")*"
                    }
                    match.value to replacement
                }
            }.awaitAll()
        }
        var updated = raw
        replacements.forEach { (token, repl) ->
            updated = updated.replaceFirst(token, repl)
        }
        return updated
    }

    suspend fun streamReply(
        selectedModel: NexisModel,
        responseStyle: ResponseStyle,
        safeGuardrails: Boolean,
        isVoiceMode: Boolean,
        history: List<ChatTurn>,
        userPrompt: String,
        imageUri: String?,
        attachmentType: String? = null,
        attachmentMimeType: String? = null,
        directBitmap: Bitmap? = null,
        streamingEnabled: Boolean,
        onPartialText: (accumulatedText: String, modelUsed: NexisModel) -> Unit,
    ): AiStreamResult = withContext(Dispatchers.IO) {
        val instructionKey = "${responseStyle.id}|$safeGuardrails|$isVoiceMode|${directBitmap != null}"
        val trimmedHistory = history
            .takeLast(MAX_HISTORY_MESSAGES)
            .filter { it.text.isNotBlank() }
            .map { turn -> content(turn.role) { text(turn.text) } }

        val effectiveType = attachmentType ?: if (!imageUri.isNullOrBlank()) "image" else null
        val urlsToFetch = webAccess.extractUrls(userPrompt)
        val shouldSearch = webAccess.shouldAutoWebSearch(userPrompt)
        val autoImageQuery = if (!isVoiceMode) webAccess.extractAutoImageQuery(userPrompt) else null

        var bitmap: Bitmap? = directBitmap
        var mediaPair: Pair<ByteArray, String>? = null
        var fetchedPages: List<WebPageSummary> = emptyList()
        var webResults: List<WebSearchResult> = emptyList()
        var imageResults: List<WebImageResult> = emptyList()

        coroutineScope {
            val bitmapJob = if (directBitmap == null && effectiveType == "image" && !imageUri.isNullOrBlank()) {
                async { loadScaledBitmap(imageUri) }
            } else null
            val mediaJob = if ((effectiveType == "video" || effectiveType == "audio") && !imageUri.isNullOrBlank()) {
                async { loadMediaBytes(imageUri) }
            } else null
            val urlsJob = if (urlsToFetch.isNotEmpty()) {
                async { urlsToFetch.mapNotNull { webAccess.fetchUrlSummary(it) } }
            } else null
            val searchJob = if (shouldSearch && userPrompt.isNotBlank()) {
                async { webAccess.searchWeb(userPrompt, limit = 4) }
            } else null
            val imgJob = if (!autoImageQuery.isNullOrBlank()) {
                async { webAccess.searchImages(autoImageQuery, limit = 3) }
            } else null

            bitmapJob?.await()?.let { bitmap = it }
            mediaPair = mediaJob?.await()
            fetchedPages = urlsJob?.await().orEmpty()
            webResults = searchJob?.await().orEmpty()
            imageResults = imgJob?.await().orEmpty()
        }

        val defaultPrompt = when {
            directBitmap != null -> "Describe what is currently on my screen and suggest helpful next steps."
            effectiveType == "video" -> "Watch this video AND listen closely to its spoken words, music, and sounds, then comment thoughtfully on both what happens visually and what you hear."
            effectiveType == "audio" -> "Listen carefully to this voice message/audio recording and respond directly to everything said and heard."
            else -> "Describe this image in detail."
        }

        val webContextBlock = formatLiveWebContext(fetchedPages, webResults, imageResults)
        fun buildPromptContent(extraContext: String = ""): Content = content("user") {
            if (bitmap != null) {
                image(bitmap!!)
            }
            if (mediaPair != null) {
                val finalMime = attachmentMimeType?.takeIf { it.isNotBlank() } ?: mediaPair!!.second
                inlineData(mediaPair!!.first, finalMime)
            }
            text(userPrompt.ifBlank { defaultPrompt } + webContextBlock + extraContext)
        }

        suspend fun executeAttempt(model: NexisModel, contentToSend: Content): String {
            val generativeModel = getOrCreateModel(
                cacheKey = "chat|${model.name}|$instructionKey",
                modelId = model.id,
                thinkingLevel = model.thinkingLevel,
            ) {
                buildSystemInstruction(
                    style = responseStyle,
                    safeGuardrails = safeGuardrails,
                    isVoiceMode = isVoiceMode,
                    isScreenSharing = directBitmap != null,
                )
            }
            val accumulated = StringBuilder()
            if (streamingEnabled) {
                if (trimmedHistory.isEmpty()) {
                    generativeModel.generateContentStream(contentToSend).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            onPartialText(accumulated.toString(), model)
                        }
                    }
                } else {
                    val chat = generativeModel.startChat(history = trimmedHistory)
                    chat.sendMessageStream(contentToSend).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            onPartialText(accumulated.toString(), model)
                        }
                    }
                }
            } else {
                val response = if (trimmedHistory.isEmpty()) {
                    generativeModel.generateContent(contentToSend)
                } else {
                    val chat = generativeModel.startChat(history = trimmedHistory)
                    chat.sendMessage(contentToSend)
                }
                val text = response.text.orEmpty()
                if (text.isNotEmpty()) {
                    accumulated.append(text)
                    onPartialText(text, model)
                }
            }
            return accumulated.toString()
        }

        suspend fun resolveDynamicDirectives(model: NexisModel, initialText: String): String {
            var output = initialText
            val searchMatch = Regex("\\[\\[WEB_SEARCH:([^\\]]+)\\]\\]").find(output)
            if (searchMatch != null) {
                val query = searchMatch.groupValues[1].trim()
                val dynamicResults = webAccess.searchWeb(query, limit = 4)
                if (dynamicResults.isNotEmpty()) {
                    val extra = formatLiveWebContext(emptyList(), dynamicResults, emptyList())
                    val grounded = executeAttempt(model, buildPromptContent(extraContext = "\n\nFollow-up search results for \"$query\":$extra\nNow answer clearly using these results without emitting [[WEB_SEARCH:...]]."))
                    if (grounded.isNotBlank()) {
                        output = grounded
                    }
                } else {
                    output = output.replace(searchMatch.value, "").trim()
                }
            }
            return resolveInlineWebImageDirectives(output)
        }

        val initialPrompt = buildPromptContent()
        val canFallback = selectedModel.id != fallbackModelSpec.id
        try {
            val raw = withTimeout(PRIMARY_TIMEOUT_MS) {
                val first = executeAttempt(selectedModel, initialPrompt)
                resolveDynamicDirectives(selectedModel, first)
            }
            return@withContext AiStreamResult(text = raw, usedModel = selectedModel, usedFallback = false)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (!canFallback) throw e
            Log.w(TAG, "Primary model ${selectedModel.id} timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to ${fallbackModelSpec.id}", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!canFallback || !isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ${selectedModel.id} hit transient failure; falling back to ${fallbackModelSpec.id}", e)
        }

        val fallbackText = withTimeout(FALLBACK_TIMEOUT_MS) {
            val first = executeAttempt(fallbackModelSpec, initialPrompt)
            resolveDynamicDirectives(fallbackModelSpec, first)
        }
        return@withContext AiStreamResult(
            text = fallbackText,
            usedModel = fallbackModelSpec,
            usedFallback = true,
        )
    }

    private fun getOrCreateImageModel(
        quality: ImageQualityOption,
        aspect: ImageAspectOption,
    ): GenerativeModel {
        val key = "${quality.modelId}|${aspect.id}"
        return imageModelCache.getOrPut(key) {
            val targetAspect = when (aspect) {
                ImageAspectOption.SQUARE -> AspectRatio.SQUARE_1x1
                ImageAspectOption.LANDSCAPE -> AspectRatio.LANDSCAPE_16x9
                ImageAspectOption.PORTRAIT -> AspectRatio.PORTRAIT_9x16
            }
            val cfg = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(targetAspect)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
            Firebase.ai.generativeModel(
                modelName = quality.modelId,
                generationConfig = cfg,
            )
        }
    }

    suspend fun generateOrEditImage(
        prompt: String,
        sourceImageUri: String? = null,
        aspect: ImageAspectOption = ImageAspectOption.SQUARE,
        quality: ImageQualityOption = ImageQualityOption.NANO_BANANA,
        photorealBoost: Boolean = true,
    ): AiImageResult = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim()
        require(cleanPrompt.isNotEmpty() || !sourceImageUri.isNullOrBlank()) {
            "Please describe the image you want Lunar to create."
        }

        val sourceBitmap = if (!sourceImageUri.isNullOrBlank()) {
            loadScaledBitmap(sourceImageUri)
        } else {
            null
        }

        val finalPrompt = buildString {
            append(cleanPrompt.ifBlank { "Enhance this photo cleanly while keeping it natural and sharp." })
            val lower = cleanPrompt.lowercase()
            val wantsNonPhoto = listOf("cartoon", "anime", "pixel", "sketch", "painting", "watercolor", "3d render", "logo")
                .any { it in lower }
            if (photorealBoost && !wantsNonPhoto && sourceBitmap == null) {
                append(". Ultra-photorealistic photograph, true-to-life textures, natural lighting, crisp 50mm lens detail, authentic colors.")
            }
        }

        val model = getOrCreateImageModel(quality = quality, aspect = aspect)
        val bitmap = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
            val response = if (sourceBitmap != null) {
                model.generateContent(
                    content {
                        image(sourceBitmap)
                        text(finalPrompt)
                    }
                )
            } else {
                model.generateContent(finalPrompt)
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image
                ?: throw IllegalStateException("The image model returned no image for this prompt. Try rephrasing or switching aspect ratio.")
        }

        val dir = File(appContext.filesDir, "generated_images").apply { mkdirs() }
        val outFile = File(dir, "lunar_ai_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }

        AiImageResult(
            fileUri = Uri.fromFile(outFile).toString(),
            caption = cleanPrompt.ifBlank { "Edited image" },
            modelDisplayName = quality.label,
        )
    }

    /** Dedicated streaming assistant for the Code Studio section. */
    suspend fun streamCodeStudio(
        selectedModel: NexisModel,
        language: String,
        mode: String,
        codeContext: String,
        userPrompt: String,
        onPartialText: (accumulatedText: String) -> Unit,
    ): String = withContext(Dispatchers.IO) {
        val codeCacheKey = "code|${selectedModel.name}|$language|$mode"
        val promptContent = content("user") {
            val combined = buildString {
                append("Mode: ").append(mode).append('\n')
                append("Language: ").append(language).append('\n')
                if (codeContext.isNotBlank()) {
                    append("\nCurrent editor code:\n```").append(language.lowercase()).append('\n')
                    append(codeContext.trim())
                    append("\n```\n")
                }
                append("\nRequest: ").append(userPrompt.trim())
            }
            text(combined)
        }

        suspend fun attempt(model: NexisModel): String {
            val key = if (model.id == selectedModel.id) codeCacheKey else "code|${model.name}|$language|$mode"
            val gm = getOrCreateModel(
                cacheKey = key,
                modelId = model.id,
                thinkingLevel = model.thinkingLevel,
            ) {
                content {
                    text(
                        "You are Lunar's senior software engineering studio (created by MuffinBytes). " +
                            "Target language: $language. Task mode: $mode. " +
                            "Stream clean, production-grade, runnable code immediately with zero filler, brief crisp explanations, and edge-case notes. " +
                            "Always wrap code in fenced markdown blocks (```$language ... ```)."
                    )
                }
            }
            val sb = StringBuilder()
            gm.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onPartialText(sb.toString())
                }
            }
            return sb.toString()
        }

        val canFallback = selectedModel.id != fallbackModelSpec.id
        try {
            return@withContext withTimeout(PRIMARY_TIMEOUT_MS) { attempt(selectedModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (!canFallback) throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!canFallback || !isTransientAiFailure(e)) throw e
        }
        return@withContext withTimeout(FALLBACK_TIMEOUT_MS) { attempt(fallbackModelSpec) }
    }

    fun formatUserErrorMessage(e: Exception): String {
        val raw = e.localizedMessage.orEmpty()
        val lower = raw.lowercase()
        return when {
            e is TimeoutCancellationException ->
                "Lunar timed out while generating a response. Please check your connection and try again."
            "over 18 mb" in lower -> raw
            "billing" in lower || "blaze" in lower || "free tier" in lower ->
                "AI image generation requires your Firebase project to be on the Blaze pay-as-you-go plan. ($raw)"
            "app check" in lower || "403" in lower ->
                "Firebase App Check rejected this request. Please rebuild or confirm Firebase AI Logic is provisioned."
            "quota" in lower || "429" in lower || e is QuotaExceededException ->
                "Rate limit or billing quota reached right now. Please wait a moment or check your Firebase Blaze plan. ($raw)"
            "network" in lower || "unable to resolve host" in lower || "connect" in lower ->
                "No connection to Lunar servers. Please check your internet connection."
            raw.isNotBlank() -> raw
            else -> "Lunar encountered an unexpected error. Please try again."
        }
    }
}
