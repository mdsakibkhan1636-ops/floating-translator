package com.sakib.floatingtranslator

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 80, 48, 48)
        }

        val title = TextView(this).apply {
            text = "Floating Translator"
            textSize = 24f
        }

        val statusText = TextView(this).apply {
            text = "১. Overlay ও Accessibility অনুমতি দিন\n২. তারপর ফ্লোটিং বাবল চালু করুন"
            textSize = 15f
            setPadding(0, 24, 0, 32)
        }

        val overlayBtn = Button(this).apply {
            text = "Overlay অনুমতি দিন"
            setOnClickListener {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }
        }

        val accessibilityBtn = Button(this).apply {
            text = "Accessibility চালু করুন"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val startBubbleBtn = Button(this).apply {
            text = "ফ্লোটিং বাবল চালু করুন"
            setOnClickListener {
                startService(Intent(this@MainActivity, FloatingBubbleService::class.java))
            }
        }

        layout.addView(title)
        layout.addView(statusText)
        layout.addView(overlayBtn)
        layout.addView(accessibilityBtn)
        layout.addView(startBubbleBtn)

        setContentView(layout)
    }
}
