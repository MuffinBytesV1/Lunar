package com.example.data.diagnostics

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.speech.SpeechRecognizer
import androidx.compose.runtime.compositionLocalOf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PerformanceTier(val label: String, val summary: String) {
    LOW_END("Low-End Auto", "Streamlined flames & particles for smooth speed"),
    BALANCED("Balanced", "Rich fire VFX & particles with low battery draw"),
    HIGH_END("High-End", "Maximum lunar detail, flames & stardust"),
}

enum class DeviceClass(val label: String) {
    COMPACT_PHONE("Compact Phone"),
    LARGE_PHONE("Large Phone / Foldable"),
    TABLET_OR_PC("Tablet / Windows / Desktop"),
}

data class DevicePerformanceProfile(
    val tier: PerformanceTier = PerformanceTier.BALANCED,
    val deviceClass: DeviceClass = DeviceClass.COMPACT_PHONE,
    val totalRamMb: Int = 4096,
    val cpuCores: Int = 8,
    val isLowRamFlag: Boolean = false,
    val flameLayerCount: Int = 10,
    val sparkCount: Int = 10,
    val ambientMoteCount: Int = 10,
    val surfaceDetailCount: Int = 14,
) {
    companion object {
        fun detect(context: Context): DevicePerformanceProfile {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            val totalRamMb = if (memInfo.totalMem > 0L) {
                (memInfo.totalMem / (1024L * 1024L)).toInt()
            } else {
                (am?.memoryClass ?: 192) * 16
            }
            val isLowRam = am?.isLowRamDevice == true
            val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
            val swDp = context.resources.configuration.smallestScreenWidthDp
            val deviceClass = when {
                swDp >= 600 -> DeviceClass.TABLET_OR_PC
                swDp >= 400 -> DeviceClass.LARGE_PHONE
                else -> DeviceClass.COMPACT_PHONE
            }

            val tier = when {
                isLowRam || totalRamMb <= 4200 || cores <= 4 -> PerformanceTier.LOW_END
                totalRamMb <= 6800 || cores <= 6 -> PerformanceTier.BALANCED
                else -> PerformanceTier.HIGH_END
            }

            return when (tier) {
                PerformanceTier.LOW_END -> DevicePerformanceProfile(
                    tier = tier,
                    deviceClass = deviceClass,
                    totalRamMb = totalRamMb,
                    cpuCores = cores,
                    isLowRamFlag = isLowRam,
                    flameLayerCount = 6,
                    sparkCount = 5,
                    ambientMoteCount = 5,
                    surfaceDetailCount = 6,
                )
                PerformanceTier.BALANCED -> DevicePerformanceProfile(
                    tier = tier,
                    deviceClass = deviceClass,
                    totalRamMb = totalRamMb,
                    cpuCores = cores,
                    isLowRamFlag = isLowRam,
                    flameLayerCount = 10,
                    sparkCount = 9,
                    ambientMoteCount = 9,
                    surfaceDetailCount = 12,
                )
                PerformanceTier.HIGH_END -> DevicePerformanceProfile(
                    tier = tier,
                    deviceClass = deviceClass,
                    totalRamMb = totalRamMb,
                    cpuCores = cores,
                    isLowRamFlag = isLowRam,
                    flameLayerCount = 14,
                    sparkCount = 12,
                    ambientMoteCount = 12,
                    surfaceDetailCount = 18,
                )
            }
        }
    }
}

val LocalDevicePerformance = compositionLocalOf { DevicePerformanceProfile() }

data class HealthCheckReport(
    val timestampLabel: String,
    val networkOnline: Boolean,
    val speechAvailable: Boolean,
    val memoryHeadroomPercent: Int,
    val recordedErrorCount: Int,
    val lastErrorSummary: String?,
    val overallHealthy: Boolean,
)

object LunarCrashGuard {
    private const val PREFS_NAME = "lunar_health_prefs"
    private const val KEY_ERROR_COUNT = "error_count"
    private const val KEY_LAST_ERROR = "last_error"
    private const val KEY_INSTALLED = "handler_installed"

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                recordError(
                    appContext,
                    "Crash(${thread.name})",
                    throwable.message ?: throwable.javaClass.simpleName,
                )
            } catch (_: Exception) {
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_INSTALLED, true)
            .apply()
    }

    fun recordError(context: Context, source: String, message: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val count = prefs.getInt(KEY_ERROR_COUNT, 0) + 1
        val time = SimpleDateFormat("MMM d h:mm a", Locale.getDefault()).format(Date())
        prefs.edit()
            .putInt(KEY_ERROR_COUNT, count)
            .putString(KEY_LAST_ERROR, "$time · $source: ${message.take(120)}")
            .commit()
    }

    fun clearDiagnostics(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_ERROR_COUNT, 0)
            .remove(KEY_LAST_ERROR)
            .apply()
    }

    fun runSelfCheck(context: Context): HealthCheckReport {
        val appContext = context.applicationContext
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = cm?.activeNetwork
        val caps = if (network != null) cm.getNetworkCapabilities(network) else null
        val online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

        val speechOk = try {
            SpeechRecognizer.isRecognitionAvailable(appContext)
        } catch (_: Exception) {
            false
        }

        val rt = Runtime.getRuntime()
        val maxMem = rt.maxMemory().coerceAtLeast(1L)
        val usedMem = (rt.totalMemory() - rt.freeMemory()).coerceAtLeast(0L)
        val headroom = (((maxMem - usedMem).toDouble() / maxMem.toDouble()) * 100.0).toInt().coerceIn(0, 100)

        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val errorCount = prefs.getInt(KEY_ERROR_COUNT, 0)
        val lastError = prefs.getString(KEY_LAST_ERROR, null)
        val time = SimpleDateFormat("h:mm:ss a", Locale.getDefault()).format(Date())

        return HealthCheckReport(
            timestampLabel = time,
            networkOnline = online,
            speechAvailable = speechOk,
            memoryHeadroomPercent = headroom,
            recordedErrorCount = errorCount,
            lastErrorSummary = lastError,
            overallHealthy = online && headroom >= 12,
        )
    }
}
