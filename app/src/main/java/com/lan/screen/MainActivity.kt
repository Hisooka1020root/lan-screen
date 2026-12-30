package com.lan.screen

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val REQ = 1001
    private lateinit var serverInput: EditText

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 50, 50, 50)
        }
        val title = TextView(this).apply {
            text = "LAN Screen Client\nBroadcasts screen with explicit consent"
            textSize = 16f
        }
        serverInput = EditText(this).apply {
            hint = "Server WS URL"
            setText("ws://192.168.1.100:8000/ws/device")
        }
        val startBtn = Button(this).apply {
            text = "Start Screen Streaming"
            setOnClickListener { startProjection() }
        }
        val stopBtn = Button(this).apply {
            text = "Stop"
            setOnClickListener { stopService(Intent(this@MainActivity, ScreenService::class.java)) }
        }
        layout.addView(title)
        layout.addView(serverInput)
        layout.addView(startBtn)
        layout.addView(stopBtn)
        setContentView(layout)
    }

    private fun startProjection() {
        val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(mgr.createScreenCaptureIntent(), REQ)
    }

    override fun onActivityResult(req: Int, code: Int, data: Intent?) {
        if (req == REQ && code == RESULT_OK && data != null) {
            val i = Intent(this, ScreenService::class.java)
            i.putExtra("resultCode", code)
            i.putExtra("data", data)
            i.putExtra("server", serverInput.text.toString())
            startForegroundService(i)
        }
    }
}
