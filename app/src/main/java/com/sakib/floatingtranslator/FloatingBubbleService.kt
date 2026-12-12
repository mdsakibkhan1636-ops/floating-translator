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
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

class FloatingBubbleService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: SharedPreferences

    private var bubbleView: View? = null
    private var popupView: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var popupParams: WindowManager.LayoutParams? = null

    private var lastSpeakableText: String = ""
    private var lastSpeakLangCode: String = "bn"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = getSharedPreferences("floating_translator_prefs", Context.MODE_PRIVATE)
        TtsHelper.init(this)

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
                    if (abs(dx) > 10 || abs(dy) > 10) {
                        moved = true
                    }
                    params.x = (initialX + dx).coerceAtLeast(0)
                    params.y = (initialY + dy).coerceAtLeast(0)
                    windowManager.updateViewLayout(bubble, params)
                    true
                }

                MotionEvent.ACTION_UP -> {
                    val dropX = params.x + (bubble.width / 2)
                    val dropY = params.y + (bubble.height / 2)
                    if (!moved) {
                        handleBubbleAction(dropX, dropY)
                    } else {
                        handleBubbleAction(dropX, dropY)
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

    private fun handleBubbleAction(targetX: Int, targetY: Int) {
        if (!prefs.getBoolean("master_enabled", true)) {
            stopSelf()
            return
        }

        val sourceCode = prefs.getString("source_lang_code", "en") ?: "en"
        val targetCode = prefs.getString("target_lang_code", "bn") ?: "bn"
        val textEnabled = prefs.getBoolean("text_enabled", true)

        val screenText = ScreenReaderService.instance?.extractTextAtPoint(targetX, targetY)?.trim().orEmpty()
        val clipText = getClipboardText().trim()

        val rawText = when {
            screenText.isNotEmpty() -> screenText
            clipText.isNotEmpty() -> clipText
            else -> ""
        }

        if (rawText.isBlank()) {
            val guideText = "Drag the bubble onto any text or copy text first ($sourceCode -> $targetCode)."
            lastSpeakableText = ""
            showResultBarPopup(guideText)
            return
        }

        val initialDisplay = if (textEnabled) {
            "[$sourceCode -> $targetCode]\n$rawText\n\nTranslating..."
        } else {
            "$rawText\n\nTranslating..."
        }
        showResultBarPopup(initialDisplay)

        OcrHelper.translateText(
            text = rawText,
            sourceCode = sourceCode,
            targetCode = targetCode,
            onTranslated = { translated ->
                val finalSpeakText = translated.trim().ifEmpty { rawText }
                lastSpeakableText = finalSpeakText
                lastSpeakLangCode = targetCode

                val finalDisplay = if (textEnabled) {
                    "[$sourceCode -> $targetCode]\nOriginal: $rawText\n\nTranslated: $finalSpeakText"
                } else {
                    finalSpeakText
                }
                showResultBarPopup(finalDisplay)
                TtsHelper.speakIfAutoEnabled(this, finalSpeakText, targetCode)
            },
            onError = { _ ->
                lastSpeakableText = rawText
                lastSpeakLangCode = sourceCode

                val fallbackDisplay = if (textEnabled) {
                    "[$sourceCode -> $targetCode]\n$rawText"
                } else {
                    rawText
                }
                showResultBarPopup(fallbackDisplay)
                TtsHelper.speakIfAutoEnabled(this, rawText, sourceCode)
            }
        )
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
                val textToCopy = if (lastSpeakableText.isNotBlank()) lastSpeakableText else content
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("HiDictionary", textToCopy))
                Toast.makeText(this@FloatingBubbleService, "Copied", Toast.LENGTH_SHORT).show()
            }
        }

        val speakBtn = Button(this).apply {
            text = "Speak"
            textSize = 12f
            setBackgroundColor(Color.parseColor("#059669"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val textToSpeak = if (lastSpeakableText.isNotBlank()) lastSpeakableText else content
                val langToUse = if (lastSpeakableText.isNotBlank()) lastSpeakLangCode else {
                    prefs.getString("target_lang_code", "bn") ?: "bn"
                }
                TtsHelper.speak(this@FloatingBubbleService, textToSpeak, langToUse)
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

    override fun onDestroy() {
        removePopup()
        removeBubble()
        TtsHelper.stop()
        super.onDestroy()
    }
}
