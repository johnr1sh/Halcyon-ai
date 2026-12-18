package com.halcyon.agent.capture

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.os.Handler
import android.os.HandlerThread
import android.app.PendingIntent
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicLong

class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var captureThread: HandlerThread? = null
    private val lastFrameAt = AtomicLong(0L)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopCapture()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> runCatching { startCapture(intent) }.onFailure {
                stopCapture()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startCapture(intent: Intent) {
        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
        @Suppress("DEPRECATION")
        val resultData = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        else intent.getParcelableExtra(EXTRA_RESULT_DATA)
        if (resultData == null) {
            stopSelf()
            return
        }

        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = manager.getMediaProjection(resultCode, resultData)
        val activeProjection = projection ?: run { stopSelf(); return }
        activeProjection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                // Android has already revoked this projection; do not call stop() on it again.
                projection = null
                stopCapture()
                stopSelf()
            }
        }, null)

        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        val width = metrics.widthPixels.coerceIn(1, 2_160)
        val height = metrics.heightPixels.coerceIn(1, 3_840)
        val density = metrics.densityDpi
        captureThread = HandlerThread("HalcyonFrameCapture").also { it.start() }
        reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2).also { imageReader ->
            imageReader.setOnImageAvailableListener({ source -> captureLatest(source) }, Handler(captureThread!!.looper))
        }
        virtualDisplay = activeProjection.createVirtualDisplay(
            "HalcyonScreenContext",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader!!.surface,
            null,
            null,
        )
        ScreenContextStore.setSharing(true)
    }

    private fun captureLatest(source: ImageReader) {
        val now = System.currentTimeMillis()
        if (now - lastFrameAt.get() < 1_500L) return
        val image = runCatching { source.acquireLatestImage() }.getOrNull() ?: return
        image.use {
            val jpeg = runCatching { imageToJpeg(it) }.getOrNull() ?: return
            lastFrameAt.set(now)
            ScreenContextStore.update(jpeg)
        }
    }

    private fun imageToJpeg(image: Image): ByteArray {
        val plane = image.planes[0]
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val paddedWidth = rowStride / pixelStride
        val paddedBitmap = Bitmap.createBitmap(paddedWidth, image.height, Bitmap.Config.ARGB_8888)
        paddedBitmap.copyPixelsFromBuffer(plane.buffer)
        val cropped = Bitmap.createBitmap(paddedBitmap, 0, 0, image.width, image.height)
        paddedBitmap.recycle()
        val targetWidth = minOf(cropped.width, 1_280)
        val targetHeight = (cropped.height * (targetWidth.toFloat() / cropped.width)).toInt().coerceAtLeast(1)
        val scaled = if (targetWidth != cropped.width) Bitmap.createScaledBitmap(cropped, targetWidth, targetHeight, true) else cropped
        val output = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 68, output)
        if (scaled !== cropped) scaled.recycle()
        cropped.recycle()
        return output.toByteArray()
    }

    private fun stopCapture() {
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { reader?.setOnImageAvailableListener(null, null); reader?.close() }
        reader = null
        runCatching { captureThread?.quitSafely() }
        captureThread = null
        val activeProjection = projection
        projection = null
        runCatching { activeProjection?.stop() }
        ScreenContextStore.clear()
        if (Build.VERSION.SDK_INT >= 24) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Halcyon screen context", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_menu_view)
        .setContentTitle("Halcyon is sharing your screen")
        .setContentText("Your screen stays on-device until you send a request.")
        .setOngoing(true)
        .setCategory(NotificationCompat.CATEGORY_SERVICE)
        .addAction(
            android.R.drawable.ic_media_pause,
            "Stop sharing",
            PendingIntent.getService(
                this,
                0,
                Intent(this, ScreenCaptureService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ),
        )
        .build()

    override fun onDestroy() {
        stopCapture()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.halcyon.agent.capture.START"
        const val ACTION_STOP = "com.halcyon.agent.capture.STOP"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        private const val CHANNEL_ID = "halcyon_screen_context"
        private const val NOTIFICATION_ID = 4107
    }
}
