package com.lan.screen

import okhttp3.*
import org.json.JSONObject

object WsClient {
    private var ws: WebSocket? = null
    private val client = OkHttpClient()
    private var connected = false

    fun connect(url: String, onHello: (String) -> Unit) {
        if (connected && ws != null) return
        val req = Request.Builder().url(url).build()
        ws = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(w: WebSocket, r: Response) {
                connected = true
            }
            override fun onMessage(w: WebSocket, text: String) {
                try {
                    val j = JSONObject(text)
                    if (j.optString("type") == "hello") {
                        val did = j.optString("device_id")
                        onHello(did)
                        // Send device info + pair response automatically
                        w.send("{\"type\":\"info\",\"name\":\"Android Device\",\"model\":\"${android.os.Build.MODEL}\",\"ip\":\"192.168.1.x\"}")
                    }
                } catch (e: Exception) { }
            }
            override fun onFailure(w: WebSocket, t: Throwable, r: Response?) {
                connected = false
            }
            override fun onClosing(w: WebSocket, code: Int, reason: String) {
                connected = false
                w.close(code, reason)
            }
        })
    }

    fun sendFrame(base64: String) {
        if (!connected) return
        ws?.send("{\"type\":\"frame\",\"data\":\"$base64\"}")
    }

    fun sendJson(json: String) {
        if (!connected) return
        ws?.send(json)
    }

    fun isConnected(): Boolean = connected
}
