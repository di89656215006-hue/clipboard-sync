package com.example.clipboardsync

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : androidx.activity.ComponentActivity() {
    override fun onCreate(saved: Bundle?) {
        super.onCreate(saved)

        if (Build.VERSION.SDK_INT >= 33) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                10
            )
        }

        val prefs = getSharedPreferences("clipboardsync", Context.MODE_PRIVATE)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }
        val status = TextView(this)
        val ip = EditText(this).apply {
            hint = "IP of Windows computer"
            setText(prefs.getString("ip", ""))
        }
        val pin = EditText(this).apply {
            hint = "Six-digit PIN"
            setText(prefs.getString("pin", ""))
        }
        val start = Button(this).apply {
            text = "Start sync"
            setOnClickListener {
                prefs.edit()
                    .putString("ip", ip.text.toString().trim())
                    .putString("pin", pin.text.toString().trim())
                    .apply()
                val intent = Intent(this@MainActivity, SyncService::class.java)
                intent.putExtra("ip", ip.text.toString().trim())
                intent.putExtra("pin", pin.text.toString().trim())
                ContextCompat.startForegroundService(this@MainActivity, intent)
                status.text = "Sync service started"
            }
        }
        layout.addView(status)
        layout.addView(ip)
        layout.addView(pin)
        layout.addView(start)
        setContentView(layout)
    }
}
