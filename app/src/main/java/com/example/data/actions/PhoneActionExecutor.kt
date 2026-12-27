package com.example.data.actions

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import org.json.JSONObject
import java.util.Locale

private const val TAG = "PhoneActionExecutor"

private val ACTION_DIRECTIVE_REGEX = Regex("\\[\\[ACTION:(\\{.*?\\})\\]\\]", RegexOption.DOT_MATCHES_ALL)

private val KNOWN_APP_PACKAGES: Map<String, List<String>> = mapOf(
    "roblox" to listOf("com.roblox.client"),
    "tiktok" to listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
    "youtube" to listOf("com.google.android.youtube"),
    "instagram" to listOf("com.instagram.android"),
    "whatsapp" to listOf("com.whatsapp"),
    "snapchat" to listOf("com.snapchat.android"),
    "spotify" to listOf("com.spotify.music"),
    "discord" to listOf("com.discord"),
    "chrome" to listOf("com.android.chrome"),
    "maps" to listOf("com.google.android.apps.maps"),
    "googlemaps" to listOf("com.google.android.apps.maps"),
    "messages" to listOf("com.google.android.apps.messaging", "com.samsung.android.messaging"),
    "netflix" to listOf("com.netflix.mediaclient"),
    "facebook" to listOf("com.facebook.katana"),
    "twitter" to listOf("com.twitter.android"),
    "x" to listOf("com.twitter.android"),
    "gmail" to listOf("com.google.android.gm"),
    "telegram" to listOf("org.telegram.messenger"),
    "minecraft" to listOf("com.mojang.minecraftpe"),
    "fortnite" to listOf("com.epicgames.fortnite"),
)

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
)

data class PhoneActionResult(
    val success: Boolean,
    val actionTitle: String,
    val detail: String,
)

sealed interface PhoneCommand {
    data class OpenApp(val appName: String) : PhoneCommand
    data class Flashlight(val turnOn: Boolean?) : PhoneCommand // null = toggle
    data class SetAlarm(val hour: Int, val minute: Int, val label: String = "Lunar Alarm") : PhoneCommand
    data class SetTimer(val seconds: Int, val label: String = "Lunar Timer") : PhoneCommand
    data class OpenSettings(val section: String) : PhoneCommand
    data class AdjustVolume(val mode: String, val percent: Int? = null) : PhoneCommand // "up","down","mute","set"
    data class WebSearch(val query: String) : PhoneCommand
    data class OpenUrl(val url: String) : PhoneCommand
    data object OpenCamera : PhoneCommand
    data class DialPhone(val number: String) : PhoneCommand
    data class DraftSms(val target: String, val body: String) : PhoneCommand
    data class DraftEmail(val to: String, val subject: String, val body: String) : PhoneCommand
    data class OpenMaps(val query: String) : PhoneCommand
    data class PlayMedia(val query: String) : PhoneCommand
}

data class ParsedAiOutput(
    val cleanText: String,
    val command: PhoneCommand?,
)

class PhoneActionExecutor(private val context: Context) {

    @Volatile
    var isFlashlightOn: Boolean = false
        private set

    fun getInstalledApps(): List<InstalledAppInfo> {
        return try {
            val intent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val pm = context.packageManager
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            resolveInfos
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                    if (label.isBlank()) return@mapNotNull null
                    InstalledAppInfo(label = label, packageName = pkg)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }
        } catch (e: Exception) {
            Log.w(TAG, "Could not list installed apps", e)
            emptyList()
        }
    }

    /** Fast local parser so common phone commands execute in milliseconds without waiting on the cloud. */
    fun parseLocalCommand(rawInput: String): PhoneCommand? {
        val stripped = rawInput
            .trim()
            .replace(Regex("(?i)^(?:hey\\s+lunar|ok\\s+lunar|hi\\s+lunar|lunar)[,\\s.:!?-]*"), "")
            .trim()
        val text = stripped.ifBlank { rawInput.trim() }
        val lower = text.lowercase(Locale.getDefault())

        // Flashlight
        if ("flashlight" in lower || "torch" in lower) {
            return when {
                "off" in lower || "disable" in lower || "stop" in lower -> PhoneCommand.Flashlight(false)
                "on" in lower || "enable" in lower || "start" in lower -> PhoneCommand.Flashlight(true)
                else -> PhoneCommand.Flashlight(null)
            }
        }

        // Camera
        if (Regex("^(open|launch|start|go to)\\s+(the\\s+)?(camera|cam)\\b").containsMatchIn(lower) ||
            Regex("^take\\s+(a\\s+)?(photo|picture|pic|selfie)\\b").containsMatchIn(lower)
        ) {
            return PhoneCommand.OpenCamera
        }

        // Settings shortcuts
        if ("wifi" in lower || "wi-fi" in lower) {
            if ("open" in lower || "turn" in lower || "show" in lower || "go to" in lower || "settings" in lower) {
                return PhoneCommand.OpenSettings("wifi")
            }
        }
        if ("bluetooth" in lower && ("open" in lower || "turn" in lower || "show" in lower || "settings" in lower)) {
            return PhoneCommand.OpenSettings("bluetooth")
        }
        if ("settings" in lower && ("open" in lower || "launch" in lower || "go to" in lower)) {
            val section = when {
                "display" in lower || "brightness" in lower || "screen" in lower -> "display"
                "sound" in lower || "audio" in lower || "ringtone" in lower -> "sound"
                "battery" in lower || "power" in lower -> "battery"
                "airplane" in lower || "flight" in lower -> "airplane"
                "location" in lower || "gps" in lower -> "location"
                "app" in lower -> "apps"
                else -> "main"
            }
            return PhoneCommand.OpenSettings(section)
        }

        // Volume controls
        if ("volume" in lower || lower == "mute" || lower == "unmute") {
            val pctMatch = Regex("(\\d{1,3})\\s*%?").find(lower)
            return when {
                "unmute" in lower -> PhoneCommand.AdjustVolume("set", 55)
                "mute" in lower || "silent" in lower -> PhoneCommand.AdjustVolume("mute")
                "max" in lower || "full" in lower -> PhoneCommand.AdjustVolume("set", 100)
                "up" in lower || "louder" in lower || "increase" in lower || "raise" in lower ->
                    PhoneCommand.AdjustVolume("up")
                "down" in lower || "lower" in lower || "quieter" in lower || "decrease" in lower ->
                    PhoneCommand.AdjustVolume("down")
                pctMatch != null -> {
                    val pct = pctMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 100) ?: 50
                    PhoneCommand.AdjustVolume("set", pct)
                }
                else -> PhoneCommand.AdjustVolume("up")
            }
        }

        // Timer ("set timer for 5 minutes", "timer 30 seconds", "set a 2 hour timer")
        if ("timer" in lower) {
            val match = Regex("(\\d+)\\s*(hour|hours|hr|hrs|minute|minutes|min|mins|second|seconds|sec|secs)").find(lower)
            if (match != null) {
                val amount = match.groupValues[1].toIntOrNull() ?: return null
                val unit = match.groupValues[2]
                val seconds = when {
                    unit.startsWith("h") -> amount * 3600
                    unit.startsWith("m") -> amount * 60
                    else -> amount
                }
                if (seconds > 0) return PhoneCommand.SetTimer(seconds, "Lunar Timer")
            }
        }

        // Alarm ("set alarm for 7:30 am", "alarm 6 pm", "wake me up at 8:15")
        if ("alarm" in lower || "wake me" in lower) {
            val timeMatch = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm|a\\.m\\.|p\\.m\\.)?").find(lower)
            if (timeMatch != null) {
                var hour = timeMatch.groupValues[1].toIntOrNull() ?: return null
                val minute = timeMatch.groupValues[2].toIntOrNull() ?: 0
                val meridiem = timeMatch.groupValues[3].replace(".", "")
                if (meridiem == "pm" && hour in 1..11) hour += 12
                if (meridiem == "am" && hour == 12) hour = 0
                if (hour in 0..23 && minute in 0..59) {
                    return PhoneCommand.SetAlarm(hour, minute, "Lunar Alarm")
                }
            }
        }

        // Dial number
        val callMatch = Regex("^(call|dial|phone)\\s+([+0-9][0-9\\s\\-]{2,})$").find(lower)
        if (callMatch != null) {
            return PhoneCommand.DialPhone(callMatch.groupValues[2].replace(" ", ""))
        }

        // Maps / Navigation
        val navMatch = Regex("^(navigate to|directions to|take me to|show on map|find on maps)\\s+(.+)$").find(lower)
        if (navMatch != null) {
            return PhoneCommand.OpenMaps(navMatch.groupValues[2].trim())
        }

        // Web search
        val searchMatch = Regex("^(search(?: google| the web)? for|google|look up)\\s+(.+)$").find(lower)
        if (searchMatch != null) {
            return PhoneCommand.WebSearch(searchMatch.groupValues[2].trim())
        }

        // Open URL directly
        val urlMatch = Regex("^(open|go to)\\s+(https?://\\S+|www\\.\\S+)$", RegexOption.IGNORE_CASE).find(text)
        if (urlMatch != null) {
            val url = urlMatch.groupValues[2]
            return PhoneCommand.OpenUrl(if (url.startsWith("http")) url else "https://$url")
        }

        // Open installed app ("open YouTube", "open Roblox", "open TikTok", "launch Spotify")
        val openAppMatch = Regex("^(open|launch|start|run|go to)\\s+(.+)$").find(lower)
        if (openAppMatch != null) {
            val target = openAppMatch.groupValues[2]
                .removePrefix("the ")
                .removePrefix("my ")
                .removeSuffix(" app")
                .removeSuffix(" game")
                .trim()
            if (target.isNotBlank() && target.length <= 40) {
                val installed = findMatchingApp(target)
                if (installed != null) {
                    return PhoneCommand.OpenApp(installed.label)
                }
                if (KNOWN_APP_PACKAGES.containsKey(target.replace(" ", ""))) {
                    return PhoneCommand.OpenApp(target)
                }
            }
        }

        // Play music
        val playMatch = Regex("^play\\s+(.+)$").find(lower)
        if (playMatch != null && "game" !in lower) {
            return PhoneCommand.PlayMedia(playMatch.groupValues[1].trim())
        }

        return null
    }

    /** Extracts optional [[ACTION:{...}]] directive emitted by Gemini AI and strips it from display text. */
    fun extractAiAction(rawReply: String): ParsedAiOutput {
        val match = ACTION_DIRECTIVE_REGEX.find(rawReply) ?: return ParsedAiOutput(rawReply, null)
        val jsonStr = match.groupValues[1]
        val cleanText = rawReply.replace(ACTION_DIRECTIVE_REGEX, "").trim()
        val command = try {
            val obj = JSONObject(jsonStr)
            when (obj.optString("type").lowercase(Locale.US)) {
                "open_app" -> PhoneCommand.OpenApp(obj.optString("target"))
                "flashlight" -> PhoneCommand.Flashlight(
                    when (obj.optString("state").lowercase(Locale.US)) {
                        "on" -> true
                        "off" -> false
                        else -> null
                    }
                )
                "set_alarm" -> PhoneCommand.SetAlarm(
                    hour = obj.optInt("hour", 7).coerceIn(0, 23),
                    minute = obj.optInt("minute", 0).coerceIn(0, 59),
                    label = obj.optString("label", "Lunar Alarm"),
                )
                "set_timer" -> PhoneCommand.SetTimer(
                    seconds = obj.optInt("seconds", 60).coerceAtLeast(1),
                    label = obj.optString("label", "Lunar Timer"),
                )
                "open_settings" -> PhoneCommand.OpenSettings(obj.optString("section", "main"))
                "volume" -> PhoneCommand.AdjustVolume(
                    mode = obj.optString("mode", "up"),
                    percent = if (obj.has("percent")) obj.optInt("percent") else null,
                )
                "web_search" -> PhoneCommand.WebSearch(obj.optString("query"))
                "open_url" -> PhoneCommand.OpenUrl(obj.optString("url"))
                "open_camera" -> PhoneCommand.OpenCamera
                "dial_phone" -> PhoneCommand.DialPhone(obj.optString("number"))
                "draft_sms" -> PhoneCommand.DraftSms(obj.optString("target"), obj.optString("body"))
                "draft_email" -> PhoneCommand.DraftEmail(
                    obj.optString("to"),
                    obj.optString("subject"),
                    obj.optString("body"),
                )
                "open_maps" -> PhoneCommand.OpenMaps(obj.optString("query"))
                "play_media" -> PhoneCommand.PlayMedia(obj.optString("query"))
                else -> null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse AI action directive: $jsonStr", e)
            null
        }
        return ParsedAiOutput(cleanText = cleanText, command = command)
    }

    fun execute(command: PhoneCommand): PhoneActionResult {
        return try {
            when (command) {
                is PhoneCommand.Flashlight -> toggleFlashlight(command.turnOn)
                is PhoneCommand.OpenApp -> launchApp(command.appName)
                is PhoneCommand.SetAlarm -> setAlarm(command.hour, command.minute, command.label)
                is PhoneCommand.SetTimer -> setTimer(command.seconds, command.label)
                is PhoneCommand.OpenSettings -> openSettings(command.section)
                is PhoneCommand.AdjustVolume -> adjustVolume(command.mode, command.percent)
                is PhoneCommand.WebSearch -> webSearch(command.query)
                is PhoneCommand.OpenUrl -> openUrl(command.url)
                PhoneCommand.OpenCamera -> openCamera()
                is PhoneCommand.DialPhone -> dialNumber(command.number)
                is PhoneCommand.DraftSms -> draftSms(command.target, command.body)
                is PhoneCommand.DraftEmail -> draftEmail(command.to, command.subject, command.body)
                is PhoneCommand.OpenMaps -> openMaps(command.query)
                is PhoneCommand.PlayMedia -> playMedia(command.query)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error executing phone command: $command", e)
            PhoneActionResult(
                success = false,
                actionTitle = "Action failed",
                detail = e.localizedMessage ?: "Couldn't run that action on this device.",
            )
        }
    }

    fun launchPackage(packageName: String, label: String): PhoneActionResult {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return PhoneActionResult(false, "App unavailable", "Could not launch $label.")
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        return PhoneActionResult(true, "Opened $label", "Launched $label on your phone.")
    }

    private fun toggleFlashlight(turnOn: Boolean?): PhoneActionResult {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return PhoneActionResult(false, "Flashlight unavailable", "Camera service not found.")
        val torchCameraId = cameraManager.cameraIdList.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return PhoneActionResult(false, "Flashlight unavailable", "No flash hardware found on this device.")

        val nextState = turnOn ?: !isFlashlightOn
        cameraManager.setTorchMode(torchCameraId, nextState)
        isFlashlightOn = nextState
        val stateWord = if (nextState) "ON" else "OFF"
        return PhoneActionResult(
            success = true,
            actionTitle = "Flashlight $stateWord",
            detail = "Turned your phone's flashlight $stateWord.",
        )
    }

    private fun findMatchingApp(query: String): InstalledAppInfo? {
        val normalized = query.lowercase(Locale.getDefault()).trim()
        if (normalized.isBlank()) return null
        val apps = getInstalledApps()
        return apps.firstOrNull { it.label.lowercase(Locale.getDefault()) == normalized }
            ?: apps.firstOrNull { it.label.lowercase(Locale.getDefault()).startsWith(normalized) }
            ?: apps.firstOrNull { it.label.lowercase(Locale.getDefault()).contains(normalized) }
            ?: apps.firstOrNull { normalized.contains(it.label.lowercase(Locale.getDefault())) && it.label.length >= 3 }
    }

    private fun launchApp(appName: String): PhoneActionResult {
        val compact = appName.lowercase(Locale.getDefault()).replace(" ", "").trim()
        val knownCandidates = KNOWN_APP_PACKAGES[compact].orEmpty()
        for (pkg in knownCandidates) {
            val intent = context.packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                val pretty = appName.replaceFirstChar { it.uppercase() }
                return PhoneActionResult(true, "Opened $pretty", "Launched $pretty on your phone.")
            }
        }
        val matched = findMatchingApp(appName)
            ?: return PhoneActionResult(
                success = false,
                actionTitle = "App not found",
                detail = "I couldn't find \"$appName\" installed on this phone.",
            )
        return launchPackage(matched.packageName, matched.label)
    }

    private fun setAlarm(hour: Int, minute: Int, label: String): PhoneActionResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        val formatted = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
        return PhoneActionResult(true, "Alarm set ($formatted)", "Created alarm \"$label\" for $formatted.")
    }

    private fun setTimer(seconds: Int, label: String): PhoneActionResult {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        val desc = when {
            seconds >= 3600 -> "${seconds / 3600}h ${(seconds % 3600) / 60}m"
            seconds >= 60 -> "${seconds / 60}m ${if (seconds % 60 > 0) "${seconds % 60}s" else ""}".trim()
            else -> "${seconds}s"
        }
        return PhoneActionResult(true, "Timer started ($desc)", "Set a timer for $desc.")
    }

    private fun openSettings(section: String): PhoneActionResult {
        val (action, label) = when (section.lowercase(Locale.US)) {
            "wifi", "wi-fi" -> Settings.ACTION_WIFI_SETTINGS to "Wi-Fi Settings"
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS to "Bluetooth Settings"
            "display", "brightness" -> Settings.ACTION_DISPLAY_SETTINGS to "Display Settings"
            "sound", "audio" -> Settings.ACTION_SOUND_SETTINGS to "Sound Settings"
            "battery" -> Settings.ACTION_BATTERY_SAVER_SETTINGS to "Battery Settings"
            "airplane" -> Settings.ACTION_AIRPLANE_MODE_SETTINGS to "Airplane Mode"
            "location" -> Settings.ACTION_LOCATION_SOURCE_SETTINGS to "Location Settings"
            "apps" -> Settings.ACTION_APPLICATION_SETTINGS to "Apps Settings"
            else -> Settings.ACTION_SETTINGS to "Settings"
        }
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return PhoneActionResult(true, "Opened $label", "Launched Android $label.")
    }

    private fun adjustVolume(mode: String, percent: Int?): PhoneActionResult {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return PhoneActionResult(false, "Audio unavailable", "Could not access AudioManager.")
        val stream = AudioManager.STREAM_MUSIC
        val max = audioManager.getStreamMaxVolume(stream).coerceAtLeast(1)
        return when (mode.lowercase(Locale.US)) {
            "up" -> {
                audioManager.adjustStreamVolume(stream, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                val now = (audioManager.getStreamVolume(stream) * 100) / max
                PhoneActionResult(true, "Volume up ($now%)", "Increased media volume to ~$now%.")
            }
            "down" -> {
                audioManager.adjustStreamVolume(stream, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                val now = (audioManager.getStreamVolume(stream) * 100) / max
                PhoneActionResult(true, "Volume down ($now%)", "Lowered media volume to ~$now%.")
            }
            "mute" -> {
                audioManager.setStreamVolume(stream, 0, AudioManager.FLAG_SHOW_UI)
                PhoneActionResult(true, "Media muted", "Muted media volume.")
            }
            "set" -> {
                val pct = (percent ?: 50).coerceIn(0, 100)
                val targetIndex = ((pct / 100f) * max).toInt().coerceIn(0, max)
                audioManager.setStreamVolume(stream, targetIndex, AudioManager.FLAG_SHOW_UI)
                PhoneActionResult(true, "Volume set ($pct%)", "Set media volume to ~$pct%.")
            }
            else -> PhoneActionResult(false, "Unknown volume command", "Try volume up, down, mute, or a percent.")
        }
    }

    private fun webSearch(query: String): PhoneActionResult {
        val url = "https://www.google.com/search?q=${Uri.encode(query)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return PhoneActionResult(true, "Searching \"$query\"", "Opened web search in your browser.")
    }

    private fun openUrl(url: String): PhoneActionResult {
        val safeUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return PhoneActionResult(true, "Opened link", "Launched $safeUrl.")
    }

    private fun openCamera(): PhoneActionResult {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return PhoneActionResult(true, "Opened Camera", "Ready to take a photo.")
    }

    private fun dialNumber(number: String): PhoneActionResult {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return PhoneActionResult(true, "Dialer ready", "Opened dialer for $number.")
    }

    private fun draftSms(target: String, body: String): PhoneActionResult {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$target")).apply {
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return PhoneActionResult(true, "Message draft ready", "Opened Messages for $target.")
    }

    private fun draftEmail(to: String, subject: String, body: String): PhoneActionResult {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$to")).apply {
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return PhoneActionResult(true, "Email draft ready", "Opened email composer.")
    }

    private fun openMaps(query: String): PhoneActionResult {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(query)}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return PhoneActionResult(true, "Opened Maps", "Searching for $query on Maps.")
    }

    private fun playMedia(query: String): PhoneActionResult {
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            putExtra(android.app.SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            PhoneActionResult(true, "Playing \"$query\"", "Launched media search for \"$query\".")
        } catch (_: Exception) {
            webSearch("$query listen")
        }
    }
}
