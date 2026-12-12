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
            text = "T"
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#1D4ED8"))
                setStroke(4, Color.WHITE)
            }
        }

        val params = WindowManager.LayoutParams(
            124,
            124,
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
                    handleBubbleAction(dropX, dropY, params.x, params.y)
                    true
                }

                else -> false
            }
        }

        bubbleView = bubble
        bubbleParams = params
        windowManager.addView(bubble, params)
    }

    private fun handleBubbleAction(targetX: Int, targetY: Int, anchorX: Int, anchorY: Int) {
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
            lastSpeakableText = ""
            showFloatingTranslationCard(
                headerText = "$sourceCode -> $targetCode",
                bodyText = "লেখার ওপর বাবল ছেড়ে দিন অথবা লেখা কপি করুন",
                anchorX = anchorX,
                anchorY = anchorY
            )
            return
        }

        OcrHelper.translateText(
            text = rawText,
            sourceCode = sourceCode,
            targetCode = targetCode,
            onTranslated = { translated ->
                val finalSpeakText = translated.trim().ifEmpty { rawText }
                lastSpeakableText = finalSpeakText
                lastSpeakLangCode = targetCode

                val cardBody = if (textEnabled) {
                    "$rawText\n\n$finalSpeakText"
                } else {
                    finalSpeakText
                }

                showFloatingTranslationCard(
                    headerText = "$sourceCode -> $targetCode",
                    bodyText = cardBody,
                    anchorX = anchorX,
                    anchorY = anchorY
                )
                TtsHelper.speakIfAutoEnabled(this, finalSpeakText, targetCode)
            },
            onError = { _ ->
                lastSpeakableText = rawText
                lastSpeakLangCode = sourceCode

                showFloatingTranslationCard(
                    headerText = "$sourceCode -> $targetCode",
                    bodyText = rawText,
                    anchorX = anchorX,
                    anchorY = anchorY
                )
                TtsHelper.speakIfAutoEnabled(this, rawText, sourceCode)
            }
        )
    }

    private fun showFloatingTranslationCard(
        headerText: String,
        bodyText: String,
        anchorX: Int,
        anchorY: Int
    ) {
        removePopup()

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 18, 24, 18)
            background = GradientDrawable().apply {
                cornerRadius = 24f
                setColor(Color.parseColor("#0F172A"))
                setStroke(2, Color.parseColor("#38BDF8"))
            }
        }

        val header = TextView(this).apply {
            text = headerText
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#38BDF8"))
        }

        val body = TextView(this).apply {
            text = bodyText
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(0, 8, 0, 12)
        }

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val copyBtn = Button(this).apply {
            text = "Copy"
            textSize = 11f
            setBackgroundColor(Color.parseColor("#2563EB"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val textToCopy = if (lastSpeakableText.isNotBlank()) lastSpeakableText else bodyText
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("TranslatedText", textToCopy))
                Toast.makeText(this@FloatingBubbleService, "Copied", Toast.LENGTH_SHORT).show()
            }
        }

        val speakBtn = Button(this).apply {
            text = "Speak"
            textSize = 11f
            setBackgroundColor(Color.parseColor("#059669"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val textToSpeak = if (lastSpeakableText.isNotBlank()) lastSpeakableText else bodyText
                val langToUse = if (lastSpeakableText.isNotBlank()) lastSpeakLangCode else {
                    prefs.getString("target_lang_code", "bn") ?: "bn"
                }
                TtsHelper.speak(this@FloatingBubbleService, textToSpeak, langToUse)
            }
        }

        val closeBtn = Button(this).apply {
            text = "Close"
            textSize = 11f
            setBackgroundColor(Color.parseColor("#DC2626"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                removePopup()
            }
        }

        val btnParams = LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f
        ).apply {
            setMargins(0, 0, 10, 0)
        }

        val lastBtnParams = LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f
        )

        btnRow.addView(copyBtn, btnParams)
        btnRow.addView(speakBtn, btnParams)
        btnRow.addView(closeBtn, lastBtnParams)

        card.addView(header)
        card.addView(body)
        card.addView(btnRow)

        val displayMetrics = resources.displayMetrics
        val cardWidth = (displayMetrics.widthPixels * 0.86f).toInt().coerceAtLeast(360)
        val maxX = (displayMetrics.widthPixels - cardWidth - 16).coerceAtLeast(16)
        val posX = (anchorX + 136).coerceIn(16, maxX)
        val posY = (anchorY - 20).coerceAtLeast(40)

        val params = WindowManager.LayoutParams(
            cardWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = posX
            y = posY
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
