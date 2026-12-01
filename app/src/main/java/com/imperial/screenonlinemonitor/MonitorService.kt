package com.imperial.screenonlinemonitor

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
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
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

class MonitorService : Service() {
    companion object {
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        const val PREFS = "monitor_history"
        @Volatile var isRunning = false
    }

    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var virtualDisplay: VirtualDisplay? = null
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private val processing = AtomicBoolean(false)
    private var positiveCount = 0
    private var negativeCount = 0
    private val positiveThreshold = 4
    private val negativeThreshold = 8
    private var online = false
    private var lastFrameAt = 0L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) { stopSelf(); return START_NOT_STICKY }
        startForegroundNotification()
        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
        @Suppress("DEPRECATION")
        val resultData: Intent? = intent.getParcelableExtra(EXTRA_RESULT_DATA)
        if (resultData == null) { stopSelf(); return START_NOT_STICKY }
        try {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = manager.getMediaProjection(resultCode, resultData)
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
            val width = metrics.widthPixels
            val height = metrics.heightPixels
            reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
            reader?.setOnImageAvailableListener({ source ->
                val now = System.currentTimeMillis()
                if (now - lastFrameAt < 900 || !processing.compareAndSet(false, true)) {
                    source.acquireLatestImage()?.close()
                    return@setOnImageAvailableListener
                }
                lastFrameAt = now
                val image = source.acquireLatestImage()
                if (image == null) { processing.set(false); return@setOnImageAvailableListener }
                inspect(image, width, height)
            }, null)
            projection?.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() { stopSelf() }
            }, null)
            virtualDisplay = projection?.createVirtualDisplay(
                "ScreenOnlineMonitor", width, height, metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader?.surface, null, null
            )
            isRunning = true
        } catch (_: Exception) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun inspect(image: Image, width: Int, height: Int) {
        try {
            val plane = image.planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * width
            val padded = Bitmap.createBitmap(width + rowPadding / pixelStride, height, Bitmap.Config.ARGB_8888)
            padded.copyPixelsFromBuffer(buffer)
            val bitmap = Bitmap.createBitmap(padded, 0, 0, width, height)
            padded.recycle()
            // WhatsApp shows presence below the contact name in the chat toolbar.
            // Ignore the message body so "online" in a message cannot trigger detection.
            val statusArea = Bitmap.createBitmap(bitmap, 0, 0, width, (height * 0.22f).toInt().coerceAtLeast(1))
            recognizer.process(InputImage.fromBitmap(statusArea, 0))
                .addOnSuccessListener { result ->
                    val lines = result.textBlocks.flatMap { it.lines }.map { it.text.trim() }
                    val found = lines.any { it.equals("ONLINE", ignoreCase = true) }

                    if (found) {
                        positiveCount++
                        negativeCount = 0
                        if (!online && positiveCount >= positiveThreshold) {
                            online = true
                            record("ONLINE")
                            notifyEvent("Contact is ONLINE")
                        }
                    } else if (lines.isNotEmpty()) {
                        // Empty/unreadable frames do not count as OFFLINE.
                        negativeCount++
                        positiveCount = 0
                        if (online && negativeCount >= negativeThreshold) {
                            online = false
                            record("OFFLINE")
                            notifyEvent("Contact is OFFLINE")
                        }
                    }
                }
                .addOnFailureListener { /* OCR errors never create OFFLINE events. */ }
                .addOnCompleteListener {
                    statusArea.recycle()
                    bitmap.recycle()
                    image.close()
                    processing.set(false)
                }
        } catch (_: Exception) {
            image.close()
            processing.set(false)
        }
    }

    private fun record(event: String) {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val old = prefs.getString("events", "").orEmpty()
        val updated = (old.lines().filter { it.isNotBlank() } + "$stamp  $event").takeLast(2000).joinToString("\n")
        prefs.edit().putString("events", updated).apply()
    }

    private fun startForegroundNotification() {
        val channelId = "screen_monitor"
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(channelId, "Screen monitoring", NotificationManager.IMPORTANCE_LOW))
        }
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Screen Online Monitor")
            .setContentText("Watching the visible screen for ONLINE")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            ServiceCompat.startForeground(this, 1, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(1, notification)
        }
    }

    private fun notifyEvent(message: String) {
        val manager = getSystemService(NotificationManager::class.java)
        val channelId = "detections"
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel(channelId, "Online status alerts", NotificationManager.IMPORTANCE_HIGH))
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Screen Online Monitor")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        manager.notify(if (message.contains("ONLINE")) 2 else 3, notification)
    }

    override fun onDestroy() {
        isRunning = false
        virtualDisplay?.release()
        reader?.close()
        projection?.stop()
        recognizer.close()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
