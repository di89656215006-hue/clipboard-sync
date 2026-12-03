package com.example.clipboardsync

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.IBinder
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Socket
import kotlin.concurrent.thread

class SyncService : Service() {
    private var socket: Socket? = null
    private var writer: BufferedWriter? = null
    private var suppressText: String? = null

    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(
            "clipboard_sync",
            "Clipboard Sync",
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification: Notification = Notification.Builder(this, "clipboard_sync")
            .setContentTitle("Clipboard Sync")
            .setContentText("Syncing with Windows")
            .setSmallIcon(android.R.drawable.ic_menu_share)
            .setContentIntent(openApp)
            .build()
        startForeground(1, notification)

        val ip = intent?.getStringExtra("ip").orEmpty()
        val pin = intent?.getStringExtra("pin").orEmpty()
        thread { connect(ip, pin) }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun connect(ip: String, pin: String) {
        try {
            val c = Socket(ip, 8765)
            c.soTimeout = 0
            socket = c
            writer = BufferedWriter(OutputStreamWriter(c.getOutputStream()))

            send(mapOf("type" to "auth", "pin" to pin))

            val reader = BufferedReader(InputStreamReader(c.getInputStream()))
            var authenticated = false

            val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.addPrimaryClipChangedListener {
                if (!authenticated) return@addPrimaryClipChangedListener
                val text = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                if (text != null && text != suppressText) {
                    send(mapOf("type" to "set", "text" to text))
                }
            }

            reader.forEachLine { line ->
                val m = JSONObject(line)
                when (m.optString("type")) {
                    "auth_result" -> authenticated = m.optString("text") == "true"
                    "set" -> {
                        val text = m.optString("text")
                        suppressText = text
                        clipboard.setPrimaryClip(ClipData.newPlainText("synced", text))
                        suppressText = null
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    private fun send(values: Map<String, String>) {
        val line = JSONObject(values).toString()
        synchronized(writer ?: return) {
            try {
                writer?.append(line)?.append('\n')?.flush()
            } catch (_: Exception) {}
        }
    }
}
