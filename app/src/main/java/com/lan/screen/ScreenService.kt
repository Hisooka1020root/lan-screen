package com.lan.screen

import android.app.*
import android.content.*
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
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.concurrent.Executors

class ScreenService : Service() {
    private lateinit var projection: MediaProjection
    private var vd: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private val handler = Handler()
    private val exec = Executors.newSingleThreadExecutor()
    private var serverUrl: String = "ws://192.168.1.100:8000/ws/device"

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) return START_NOT_STICKY
        val code = intent.getIntExtra("resultCode", Activity.RESULT_CANCELED)
        val data = intent.getParcelableExtra<Intent>("data") ?: return START_NOT_STICKY
        serverUrl = intent.getStringExtra("server") ?: serverUrl
        val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = mgr.getMediaProjection(code, data)
        val dm = resources.displayMetrics
        val w = dm.widthPixels; val h = dm.heightPixels; val dpi = dm.densityDpi
        reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        vd = projection.createVirtualDisplay("LAN", w, h, dpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader!!.surface, null, handler)
        startForeground(1, notification())
        // Connect WebSocket to server
        WsClient.connect(serverUrl) { did ->
            android.util.Log.i("LAN", "connected as device $did")
        }
        reader!!.setOnImageAvailableListener({ ir ->
            val img = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
            val buf = img.planes[0].buffer
            val bytes = ByteArray(buf.remaining()); buf.get(bytes)
            img.close()
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bmp.copyPixelsFromBuffer(ByteBuffer.wrap(bytes))
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 50, baos)
            val jpeg = baos.toByteArray()
            sendFrame(jpeg)
        }, handler)
        return START_STICKY
    }

    private fun sendFrame(jpeg: ByteArray) {
        exec.submit {
            try {
                val b64 = Base64.encodeToString(jpeg, Base64.NO_WRAP)
                WsClient.sendFrame(b64)
            } catch (e: Exception) { }
        }
    }

    private fun notification(): Notification {
        val ch = NotificationChannel("lan", "LAN Screen", NotificationManager.IMPORTANCE_LOW)
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        return Notification.Builder(this, "lan")
            .setContentTitle("LAN Screen Control")
            .setContentText("Screen streaming active — consent given")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build()
    }

    override fun onDestroy() {
        vd?.release(); reader?.close(); projection.stop(); super.onDestroy()
    }
}
