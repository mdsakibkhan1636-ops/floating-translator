package com.sakib.floatingtranslator

import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class FloatingBubbleService : Service(), TextToSpeech.OnInitListener {

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: SharedPreferences
    private lateinit var tts: TextToSpeech
    private var isTtsReady = false

    private var bubbleView: View? = null
    private var popupView: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var popupParams: WindowManager.LayoutParams? = null

    private var lastTranslatedText: String = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = getSharedPreferences("floating_translator_prefs", Context.MODE_PRIVATE)
        tts = TextToSpeech(this, this)

        if (!prefs.getBoolean("master_enabled", true)) {
            stopSelf()
            return
        }

        showFloatingSearchBubble()
    }

    private fun overlayType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun showFloatingSearchBubble() {
        if (bubbleView != null) return

        val bubble = TextView(this).apply {
            text = "🔍"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#2563EB"))
                setStroke(4, Color.WHITE)
            }
        }

        val params = WindowManager.LayoutParams(
            136,
            136,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 420
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        bubble.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (Math.abs(dx) > 10 || Math.abs(dy) > 10) {
                        moved = true
                    }
                    params.x = (initialX + dx).coerceAtLeast(0)
                    params.y = (initialY + dy).coerceAtLeast(0)
                    windowManager.updateViewLayout(bubble, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        handleBubbleAction()
                    } else {
                        // Dragged to a spot -> trigger quick inspect/translate at dropped position
                        handleBubbleAction()
                    }
                    true
                }
                else -> false
            }
        }

        bubbleView = bubble
        bubbleParams = params
        windowManager.addView(bubble, params)
    }

    private fun handleBubbleAction() {
        if (!prefs.getBoolean("master_enabled", true)) {
            stopSelf()
            return
        }

        val clipText = getClipboardText().trim()
        val sourceCode = prefs.getString("source_lang_code", "en") ?: "en"
        val targetCode = prefs.getString("target_lang_code", "bn") ?: "bn"
        val textEnabled = prefs.getBoolean("text_enabled", true)
        val voiceEnabled = prefs.getBoolean("voice_enabled", true)

        val baseText = if (clipText.isNotBlank()) {
            clipText
        } else {
            "Copy any text or image text, then tap 🔍 to translate & speak ($sourceCode → $targetCode)."
        }

        val displayText = if (textEnabled) {
            "[$sourceCode → $targetCode]\n$baseText"
        } else {
            baseText
        }

        lastTranslatedText = baseText
        showResultBarPopup(displayText)

        if (voiceEnabled && isTtsReady && baseText.isNotBlank()) {
            speakText(baseText, targetCode)
        }
    }

    private fun showResultBarPopup(content: String) {
        removePopup()

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 20, 24, 20)
            background = GradientDrawable().apply {
                cornerRadius = 24f
                setColor(Color.parseColor("#0F172A"))
                setStroke(3, Color.parseColor("#38BDF8"))
            }
        }

        val header = TextView(this).apply {
            text = "🔍 Hi Dictionary Mini Bar"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#38BDF8"))
        }

        val body = TextView(this).apply {
            text = content
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(0, 10, 0, 14)
        }

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val copyBtn = Button(this).apply {
            text = "Copy"
            textSize = 12f
            setBackgroundColor(Color.parseColor("#2563EB"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("HiDictionary", lastTranslatedText))
                Toast.makeText(this@FloatingBubbleService, "Copied", Toast.LENGTH_SHORT).show()
            }
        }

        val speakBtn = Button(this).apply {
            text = "Speak"
            textSize = 12f
            setBackgroundColor(Color.parseColor("#059669"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val targetCode = prefs.getString("target_lang_code", "bn") ?: "bn"
                speakText(lastTranslatedText, targetCode)
            }
        }

        val closeBtn = Button(this).apply {
            text = "Close"
            textSize = 12f
            setBackgroundColor(Color.parseColor("#DC2626"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                removePopup()
            }
        }

        btnRow.addView(copyBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = 8 })
        btnRow.addView(speakBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = 8 })
        btnRow.addView(closeBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        card.addView(header)
        card.addView(body)
        card.addView(btnRow)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM
            x = 0
            y = 120
        }

        popupView = card
        popupParams = params
        windowManager.addView(card, params)
    }

    private fun speakText(text: String, langCode: String) {
        if (!isTtsReady || text.isBlank()) return
        val baseLang = langCode.substringBefore("-").lowercase(Locale.ROOT)
        tts.language = Locale(baseLang)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "bubble_tts")
    }

    private fun getClipboardText(): String {
        return try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val item = cm.primaryClip?.getItemAt(0)
            item?.coerceToText(this)?.toString().orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun removePopup() {
        popupView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        popupView = null
        popupParams = null
    }

    private fun removeBubble() {
        bubbleView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        bubbleView = null
        bubbleParams = null
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsReady = true
        }
    }

    override fun onDestroy() {
        removePopup()
        removeBubble()
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
        super.onDestroy()
    }
}
