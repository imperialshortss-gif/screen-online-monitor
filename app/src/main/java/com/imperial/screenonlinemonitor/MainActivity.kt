package com.imperial.screenonlinemonitor

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var history: TextView
    private val requestCapture = 4102

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 4103)
        buildScreen()
        refresh()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 24)
            setBackgroundColor(0xFFF4F7FB.toInt())
        }
        val heading = TextView(this).apply {
            text = "Screen Online Monitor"
            textSize = 25f
            setTextColor(0xFF142B4A.toInt())
        }
        status = TextView(this).apply {
            textSize = 17f
            setPadding(0, 22, 0, 18)
            setTextColor(0xFF26384D.toInt())
        }
        val start = Button(this).apply {
            text = "Start screen monitoring"
            setOnClickListener {
                val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                startActivityForResult(manager.createScreenCaptureIntent(), requestCapture)
            }
        }
        val stop = Button(this).apply {
            text = "Stop monitoring"
            setOnClickListener {
                stopService(Intent(this@MainActivity, MonitorService::class.java))
                refresh()
            }
        }
        val note = TextView(this).apply {
            text = "Keep the WhatsApp contact chat visible and your phone screen awake. Approve Android's screen-capture prompt, then switch to that chat. Only the word ONLINE is checked; screen images are processed on this phone and are not saved."
            textSize = 14f
            setTextColor(0xFF52657A.toInt())
            setPadding(0, 12, 0, 18)
        }
        val logTitle = TextView(this).apply {
            text = "Detection history"
            textSize = 19f
            setTextColor(0xFF142B4A.toInt())
        }
        history = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFF26384D.toInt())
            setPadding(0, 12, 0, 0)
        }
        val scroll = ScrollView(this).apply { addView(history) }
        root.addView(heading)
        root.addView(status)
        root.addView(start)
        root.addView(stop)
        root.addView(note)
        root.addView(logTitle)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == requestCapture && resultCode == RESULT_OK && data != null) {
            val service = Intent(this, MonitorService::class.java).apply {
                putExtra(MonitorService.EXTRA_RESULT_CODE, resultCode)
                putExtra(MonitorService.EXTRA_RESULT_DATA, data)
            }
            ContextCompat.startForegroundService(this, service)
            status.text = "Monitoring started. Switch to the contact chat."
        } else if (requestCode == requestCapture) {
            status.text = "Screen capture was not approved."
        }
    }

    private fun refresh() {
        val prefs = getSharedPreferences(MonitorService.PREFS, MODE_PRIVATE)
        val active = MonitorService.isRunning
        status.text = if (active) "Monitoring is active" else "Monitoring is stopped"
        val entries = prefs.getString("events", "").orEmpty().lines().filter { it.isNotBlank() }.takeLast(100).asReversed()
        history.text = if (entries.isEmpty()) "No detections recorded yet." else entries.joinToString("\n")
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) refresh()
    }
}
