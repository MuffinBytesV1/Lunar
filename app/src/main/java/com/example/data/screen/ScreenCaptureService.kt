package com.example.data.screen

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "ScreenCaptureService"
private const val CHANNEL_ID = "nexis_screen_share_channel"
private const val NOTIFICATION_ID = 7042
private const val ACTION_START = "com.example.nexis.ACTION_START_SCREEN_SHARE"
private const val ACTION_STOP = "com.example.nexis.ACTION_STOP_SCREEN_SHARE"
private const val EXTRA_RESULT_CODE = "extra_result_code"
private const val EXTRA_RESULT_DATA = "extra_result_data"
private const val MAX_CAPTURE_WIDTH = 720
private const val FRAME_THROTTLE_MS = 900L

data class ScreenShareState(
    val isSharing: Boolean = false,
    val latestFrame: Bitmap? = null,
    val statusText: String = "",
    val lastUpdatedMs: Long = 0L,
)

/**
 * Shared state holder for live MediaProjection frames so Voice Mode can preview and send
 * the latest screen snapshot directly to Gemini Vision.
 */
object ScreenShareHolder {
    private val _state = MutableStateFlow(ScreenShareState())
    val state: StateFlow<ScreenShareState> = _state.asStateFlow()

    fun updateSharing(active: Boolean, status: String = "") {
        _state.value = _state.value.copy(
            isSharing = active,
            statusText = status,
            latestFrame = if (!active) null else _state.value.latestFrame,
        )
    }

    fun updateFrame(bitmap: Bitmap) {
        _state.value = _state.value.copy(
            isSharing = true,
            latestFrame = bitmap,
            lastUpdatedMs = System.currentTimeMillis(),
            statusText = "Sharing screen with MAKI",
        )
    }
}

/**
 * Android 14+ compliant foreground service with foregroundServiceType="mediaProjection".
 * Captures periodic scaled screen frames via VirtualDisplay + ImageReader for Gemini Vision
 * while showing a clear persistent notification with a Stop control.
 */
class ScreenCaptureService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastFrameTimestamp = 0L

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopCaptureAndSelf()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopCaptureAndSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                startForegroundCompat()
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, -1)
                val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }
                if (resultCode != -1 && resultData != null) {
                    startProjection(resultCode, resultData)
                } else {
                    Log.w(TAG, "Missing MediaProjection result code or data")
                    stopCaptureAndSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundCompat() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startProjection(resultCode: Int, data: Intent) {
        try {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
                ?: run {
                    stopCaptureAndSelf()
                    return
                }
            val projection = manager.getMediaProjection(resultCode, data) ?: run {
                stopCaptureAndSelf()
                return
            }
            mediaProjection = projection
            projection.registerCallback(projectionCallback, mainHandler)

            val (captureWidth, captureHeight, densityDpi) = resolveScaledMetrics()
            val reader = ImageReader.newInstance(
                captureWidth,
                captureHeight,
                PixelFormat.RGBA_8888,
                2,
            )
            imageReader = reader

            reader.setOnImageAvailableListener({ ir ->
                val now = System.currentTimeMillis()
                val image = try {
                    ir.acquireLatestImage()
                } catch (_: Exception) {
                    null
                } ?: return@setOnImageAvailableListener

                try {
                    if (now - lastFrameTimestamp < FRAME_THROTTLE_MS && ScreenShareHolder.state.value.latestFrame != null) {
                        return@setOnImageAvailableListener
                    }
                    lastFrameTimestamp = now

                    val plane = image.planes[0]
                    val buffer = plane.buffer
                    val pixelStride = plane.pixelStride
                    val rowStride = plane.rowStride
                    val rowPadding = rowStride - pixelStride * captureWidth
                    val paddedWidth = captureWidth + rowPadding / pixelStride

                    val rawBitmap = Bitmap.createBitmap(
                        paddedWidth,
                        captureHeight,
                        Bitmap.Config.ARGB_8888,
                    )
                    rawBitmap.copyPixelsFromBuffer(buffer)
                    val cropped = if (paddedWidth > captureWidth) {
                        val c = Bitmap.createBitmap(rawBitmap, 0, 0, captureWidth, captureHeight)
                        rawBitmap.recycle()
                        c
                    } else {
                        rawBitmap
                    }
                    ScreenShareHolder.updateFrame(cropped)
                } catch (e: Exception) {
                    Log.w(TAG, "Frame capture failed", e)
                } finally {
                    image.close()
                }
            }, mainHandler)

            virtualDisplay = projection.createVirtualDisplay(
                "NexisScreenShare",
                captureWidth,
                captureHeight,
                densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                mainHandler,
            )
            ScreenShareHolder.updateSharing(true, "Sharing screen with MAKI")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start MediaProjection", e)
            stopCaptureAndSelf()
        }
    }

    private fun resolveScaledMetrics(): Triple<Int, Int, Int> {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val dm = getSystemService(DisplayManager::class.java)
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        dm?.getDisplay(android.view.Display.DEFAULT_DISPLAY)?.getRealMetrics(metrics)
            ?: wm.defaultDisplay.getRealMetrics(metrics)

        val origW = metrics.widthPixels.coerceAtLeast(360)
        val origH = metrics.heightPixels.coerceAtLeast(640)
        val scale = if (origW > MAX_CAPTURE_WIDTH) MAX_CAPTURE_WIDTH.toFloat() / origW else 1f
        val targetW = (origW * scale).toInt().coerceAtLeast(320)
        val targetH = (origH * scale).toInt().coerceAtLeast(480)
        return Triple(targetW, targetH, metrics.densityDpi)
    }

    private fun stopCaptureAndSelf() {
        try {
            virtualDisplay?.release()
            virtualDisplay = null
        } catch (_: Exception) {
        }
        try {
            imageReader?.setOnImageAvailableListener(null, null)
            imageReader?.close()
            imageReader = null
        } catch (_: Exception) {
        }
        try {
            mediaProjection?.unregisterCallback(projectionCallback)
            mediaProjection?.stop()
            mediaProjection = null
        } catch (_: Exception) {
        }
        ScreenShareHolder.updateSharing(false, "")
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        stopSelf()
    }

    override fun onDestroy() {
        stopCaptureAndSelf()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Lunar Screen Sharing",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Active while sharing your screen with MAKI in Voice Mode."
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, ScreenCaptureService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Lunar is viewing your screen")
            .setContentText("Tap Stop anytime to end screen sharing.")
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        fun start(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, ScreenCaptureService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            ScreenShareHolder.updateSharing(false, "")
            val intent = Intent(context, ScreenCaptureService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.stopService(intent)
            } catch (_: Exception) {
            }
        }
    }
}
