package com.sakib.floatingtranslator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var contentContainer: FrameLayout
    private lateinit var tabHomeBtn: TextView
    private lateinit var tabIntelBtn: TextView

    private val languages = listOf(
        "en" to "English",
        "bn" to "Bengali",
        "hi" to "Hindi",
        "ar" to "Arabic",
        "es" to "Spanish",
        "fr" to "French",
        "de" to "German",
        "ur" to "Urdu",
        "ja" to "Japanese",
        "ko" to "Korean",
        "zh" to "Chinese",
        "ru" to "Russian",
        "pt" to "Portuguese",
        "id" to "Indonesian",
        "th" to "Thai",
        "tr" to "Turkish"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("floating_translator_prefs", Context.MODE_PRIVATE)
        TtsHelper.init(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F5F7FB"))
        }

        contentContainer = FrameLayout(this)
        root.addView(
            contentContainer,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        root.addView(buildBottomNav())
        setContentView(root)

        showHomeTab()
    }

    private fun buildBottomNav(): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(12), dp(10), dp(12), dp(12))
            elevation = dp(10).toFloat()
        }

        tabHomeBtn = TextView(this).apply {
            text = "A  Home"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(10), dp(8), dp(10))
            setOnClickListener { showHomeTab() }
        }

        tabIntelBtn = TextView(this).apply {
            text = "✦  Intelligence"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(10), dp(8), dp(10))
            setOnClickListener { showIntelligenceTab() }
        }

        val p = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        bar.addView(tabHomeBtn, p)
        bar.addView(tabIntelBtn, p)
        return bar
    }

    private fun updateNavState(isHome: Boolean) {
        if (isHome) {
            tabHomeBtn.setTextColor(Color.parseColor("#2563EB"))
            tabHomeBtn.background = roundedBg("#EFF6FF", 16f)
            tabIntelBtn.setTextColor(Color.parseColor("#64748B"))
            tabIntelBtn.background = null
        } else {
            tabIntelBtn.setTextColor(Color.parseColor("#2563EB"))
            tabIntelBtn.background = roundedBg("#EFF6FF", 16f)
            tabHomeBtn.setTextColor(Color.parseColor("#64748B"))
            tabHomeBtn.background = null
        }
    }

    private fun showHomeTab() {
        updateNavState(true)
        contentContainer.removeAllViews()

        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(22))
        }

        // Top Bar
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val connectBadge = TextView(this).apply {
            text = "● Ready"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#1E293B"))
            background = roundedBg("#FFFFFF", 20f, "#E2E8F0")
            setPadding(dp(12), dp(6), dp(12), dp(6))
        }
        topRow.addView(connectBadge)
        col.addView(topRow)

        val title = TextView(this).apply {
            text = "Hi Translate"
            textSize = 28f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#0F172A"))
            setPadding(0, dp(14), 0, dp(10))
        }
        col.addView(title)

        // Tools Label
        col.addView(sectionLabel("Tools"))

        val toolsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        toolsRow.addView(
            toolMiniCard("Face to face", "Live translation", "#6366F1") {
                Toast.makeText(this, "Live translation ready", Toast.LENGTH_SHORT).show()
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = dp(8)
            }
        )
        toolsRow.addView(
            toolMiniCard("Call", "Smooth Chat", "#0EA5E9") {
                Toast.makeText(this, "Use floating bubble during chat", Toast.LENGTH_SHORT).show()
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = dp(8)
            }
        )
        col.addView(toolsRow)

        // Main Floating Translator Hero Card
        val heroCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundedBg("#FFFFFF", 22f, "#E2E8F0")
            setPadding(dp(18), dp(20), dp(18), dp(20))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(16)
            }
            setOnClickListener { showIntelligenceTab() }
        }

        val heroTextCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        heroTextCol.addView(TextView(this).apply {
            text = "Floating translator"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#0F172A"))
        })
        heroTextCol.addView(TextView(this).apply {
            text = "Translate messages with one click"
            textSize = 13f
            setTextColor(Color.parseColor("#64748B"))
            setPadding(0, dp(4), 0, dp(10))
        })
        heroTextCol.addView(TextView(this).apply {
            text = "GET STARTED  →"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#2563EB"))
        })

        val glowBall = TextView(this).apply {
            text = "T"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#2563EB"))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#EFF6FF"))
                setStroke(dp(5), Color.parseColor("#60A5FA"))
            }
        }

        heroCard.addView(heroTextCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        heroCard.addView(glowBall, LinearLayout.LayoutParams(dp(64), dp(64)))
        col.addView(heroCard)

        // Quick Pills Row
        val pillsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(18)
                bottomMargin = dp(12)
            }
        }
        listOf("Camera", "Document", "Audio").forEach { label ->
            val pill = TextView(this).apply {
                text = label
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#334155"))
                gravity = Gravity.CENTER
                background = roundedBg("#FFFFFF", 14f, "#E2E8F0")
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setOnClickListener {
                    Toast.makeText(this@MainActivity, "$label selected", Toast.LENGTH_SHORT).show()
                }
            }
            pillsRow.addView(
                pill,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    rightMargin = dp(8)
                }
            )
        }
        col.addView(pillsRow)

        // Language & Text Input Card
        val inputCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg("#FFFFFF", 20f, "#CBD5E1")
            setPadding(dp(16), dp(14), dp(16), dp(16))
        }

        val langRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val sourceCode = prefs.getString("source_lang_code", "en") ?: "en"
        val targetCode = prefs.getString("target_lang_code", "bn") ?: "bn"

        val srcBtn = TextView(this).apply {
            text = "${langName(sourceCode)} ▾"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#0F172A"))
            setPadding(dp(6), dp(6), dp(10), dp(6))
        }

        val swapBtn = TextView(this).apply {
            text = "⇄"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#2563EB"))
            setPadding(dp(10), dp(4), dp(10), dp(4))
        }

        val tgtBtn = TextView(this).apply {
            text = "${langName(targetCode)} ▾"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#0F172A"))
            setPadding(dp(10), dp(6), dp(6), dp(6))
        }

        srcBtn.setOnClickListener {
            pickLanguage(true) { showHomeTab() }
        }
        tgtBtn.setOnClickListener {
            pickLanguage(false) { showHomeTab() }
        }
        swapBtn.setOnClickListener {
            val s = prefs.getString("source_lang_code", "en") ?: "en"
            val t = prefs.getString("target_lang_code", "bn") ?: "bn"
            prefs.edit().putString("source_lang_code", t).putString("target_lang_code", s).apply()
            showHomeTab()
        }

        langRow.addView(srcBtn)
        langRow.addView(swapBtn)
        langRow.addView(tgtBtn)
        inputCard.addView(langRow)

        val editText = EditText(this).apply {
            hint = "Enter text to translate"
            setHintTextColor(Color.parseColor("#94A3B8"))
            setTextColor(Color.parseColor("#0F172A"))
            textSize = 15f
            background = null
            minLines = 3
            gravity = Gravity.TOP or Gravity.START
            setPadding(dp(4), dp(10), dp(4), dp(8))
        }
        inputCard.addView(editText)

        val resultView = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.parseColor("#1D4ED8"))
            visibility = View.GONE
            setPadding(dp(4), dp(6), dp(4), dp(8))
        }
        inputCard.addView(resultView)

        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val modeBadge = TextView(this).apply {
            val isSimple = !prefs.getBoolean("text_enabled", true)
            text = if (isSimple) "Simple mode ▾" else "Standard ▾"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#334155"))
            background = roundedBg("#F1F5F9", 16f)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setOnClickListener {
                val cur = prefs.getBoolean("text_enabled", true)
                prefs.edit().putBoolean("text_enabled", !cur).apply()
                text = if (!cur) "Standard ▾" else "Simple mode ▾"
            }
        }

        val translateBtn = Button(this).apply {
            text = "Translate"
            textSize = 12f
            setTextColor(Color.WHITE)
            background = roundedBg("#2563EB", 18f)
            setPadding(dp(14), dp(6), dp(14), dp(6))
            setOnClickListener {
                val raw = editText.text.toString().trim()
                if (raw.isEmpty()) {
                    Toast.makeText(this@MainActivity, "Please enter text", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val s = prefs.getString("source_lang_code", "en") ?: "en"
                val t = prefs.getString("target_lang_code", "bn") ?: "bn"
                resultView.visibility = View.VISIBLE
                resultView.text = "Translating..."
                OcrHelper.translateText(
                    text = raw,
                    sourceCode = s,
                    targetCode = t,
                    onTranslated = { translated ->
                        resultView.text = translated
                        TtsHelper.speakIfAutoEnabled(this@MainActivity, translated, t)
                    },
                    onError = { err ->
                        resultView.text = err
                    }
                )
            }
        }

        val speakBtn = TextView(this).apply {
            text = "🔊"
            textSize = 18f
            gravity = Gravity.CENTER
            background = roundedBg("#2563EB", 24f)
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener {
                val txt = if (resultView.visibility == View.VISIBLE && resultView.text.isNotBlank()) {
                    resultView.text.toString()
                } else {
                    editText.text.toString()
                }
                if (txt.isNotBlank()) {
                    val t = prefs.getString("target_lang_code", "bn") ?: "bn"
                    TtsHelper.speak(this@MainActivity, txt, t)
                }
            }
        }

        val copyBtn = TextView(this).apply {
            text = "Copy"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#2563EB"))
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener {
                val txt = if (resultView.visibility == View.VISIBLE && resultView.text.isNotBlank()) {
                    resultView.text.toString()
                } else {
                    editText.text.toString()
                }
                if (txt.isNotBlank()) {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("TranslatedText", txt))
                    Toast.makeText(this@MainActivity, "Copied", Toast.LENGTH_SHORT).show()
                }
            }
        }

        actionRow.addView(modeBadge)
        actionRow.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        actionRow.addView(copyBtn)
        actionRow.addView(translateBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(36)).apply {
            rightMargin = dp(8)
        })
        actionRow.addView(speakBtn)
        inputCard.addView(actionRow)

        col.addView(inputCard)

        scroll.addView(col)
        contentContainer.addView(scroll)
    }

    private fun showIntelligenceTab() {
        updateNavState(false)
        contentContainer.removeAllViews()

        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(22))
        }

        col.addView(TextView(this).apply {
            text = "Intelligence"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#0F172A"))
            setPadding(0, 0, 0, dp(14))
        })

        // Floating Ball Card
        val ballCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg("#FFFFFF", 22f, "#E2E8F0")
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }

        ballCard.addView(TextView(this).apply {
            text = "Floating ball"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#0F172A"))
        })
        ballCard.addView(TextView(this).apply {
            text = "Translate while using other apps"
            textSize = 13f
            setTextColor(Color.parseColor("#64748B"))
            setPadding(0, dp(4), 0, dp(14))
        })

        val masterSwitch = Switch(this).apply {
            isChecked = prefs.getBoolean("master_enabled", false)
            text = if (isChecked) "ON  " else "OFF  "
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(if (isChecked) Color.parseColor("#2563EB") else Color.parseColor("#64748B"))
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("master_enabled", checked).apply()
                text = if (checked) "ON  " else "OFF  "
                setTextColor(if (checked) Color.parseColor("#2563EB") else Color.parseColor("#64748B"))
                if (checked) {
                    if (!hasOverlayPermission()) {
                        requestOverlayPermission()
                        isChecked = false
                        prefs.edit().putBoolean("master_enabled", false).apply()
                        return@setOnCheckedChangeListener
                    }
                    startService(Intent(this@MainActivity, FloatingBubbleService::class.java))
                    Toast.makeText(this@MainActivity, "Floating ball started", Toast.LENGTH_SHORT).show()
                } else {
                    stopService(Intent(this@MainActivity, FloatingBubbleService::class.java))
                    Toast.makeText(this@MainActivity, "Floating ball stopped", Toast.LENGTH_SHORT).show()
                }
            }
        }
        ballCard.addView(masterSwitch)

        // Divider
        ballCard.addView(View(this).apply {
            setBackgroundColor(Color.parseColor("#E2E8F0"))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply {
                topMargin = dp(16)
                bottomMargin = dp(14)
            }
        })

        // Mode options
        ballCard.addView(settingRow("Standard", "Reliable and fast translation") {
            prefs.edit().putBoolean("text_enabled", true).apply()
            Toast.makeText(this, "Standard mode enabled", Toast.LENGTH_SHORT).show()
        })
        ballCard.addView(settingRow("Simple mode", "Show translation only") {
            prefs.edit().putBoolean("text_enabled", false).apply()
            Toast.makeText(this, "Simple mode enabled", Toast.LENGTH_SHORT).show()
        })

        col.addView(ballCard)

        // Voice Profile & Auto Speak
        col.addView(sectionLabel("Voice & Permissions"))

        val voiceCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg("#FFFFFF", 20f, "#E2E8F0")
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }

        val currentVoice = TtsHelper.getVoiceType(this)
        val voiceBtn = settingRow("Voice Profile", "Current: ${currentVoice.name}") {
            val voices = arrayOf("FEMALE", "MALE", "CHILD")
            AlertDialog.Builder(this)
                .setTitle("Select Voice Profile")
                .setItems(voices) { _, which ->
                    val chosen = TtsHelper.VoiceType.valueOf(voices[which])
                    TtsHelper.setVoiceType(this, chosen)
                    showIntelligenceTab()
                }
                .show()
        }
        voiceCard.addView(voiceBtn)

        val autoSpeakSwitch = Switch(this).apply {
            text = "Auto Read Aloud"
            textSize = 14f
            setTextColor(Color.parseColor("#0F172A"))
            isChecked = TtsHelper.isAutoSpeakEnabled(this@MainActivity)
            setPadding(0, dp(8), 0, dp(8))
            setOnCheckedChangeListener { _, checked ->
                TtsHelper.setAutoSpeakEnabled(this@MainActivity, checked)
            }
        }
        voiceCard.addView(autoSpeakSwitch)

        val overlayBtn = Button(this).apply {
            text = "1. Overlay Permission"
            textSize = 12f
            setTextColor(Color.WHITE)
            background = roundedBg("#2563EB", 14f)
            setOnClickListener { requestOverlayPermission() }
        }
        val accessBtn = Button(this).apply {
            text = "2. Accessibility Service"
            textSize = 12f
            setTextColor(Color.WHITE)
            background = roundedBg("#0F172A", 14f)
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        voiceCard.addView(overlayBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)).apply {
            topMargin = dp(8)
        })
        voiceCard.addView(accessBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)).apply {
            topMargin = dp(8)
        })
        col.addView(voiceCard)

        // Functions Grid
        col.addView(sectionLabel("Functions"))
        col.addView(gridPair("Messaging", "Instant chat", "Input translate", "Type & translate"))
        col.addView(gridPair("Voice messages", "Read aloud", "Caption", "Screen subtitles"))
        col.addView(gridPair("Grammar", "Smart check", "Box translate", "Select area"))

        scroll.addView(col)
        contentContainer.addView(scroll)
    }

    private fun gridPair(t1: String, s1: String, t2: String, s2: String): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(10)
            }
        }
        row.addView(
            toolMiniCard(t1, s1, "#2563EB") {
                Toast.makeText(this, "$t1 enabled", Toast.LENGTH_SHORT).show()
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = dp(6)
            }
        )
        row.addView(
            toolMiniCard(t2, s2, "#0EA5E9") {
                Toast.makeText(this, "$t2 enabled", Toast.LENGTH_SHORT).show()
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = dp(6)
            }
        )
        return row
    }

    private fun toolMiniCard(title: String, subtitle: String, dotColor: String, onClick: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg("#FFFFFF", 18f, "#E2E8F0")
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setOnClickListener { onClick() }
            addView(View(this@MainActivity).apply {
                background = roundedBg(dotColor, 10f)
                layoutParams = LinearLayout.LayoutParams(dp(26), dp(26)).apply {
                    bottomMargin = dp(10)
                }
            })
            addView(TextView(this@MainActivity).apply {
                text = title
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#0F172A"))
            })
            addView(TextView(this@MainActivity).apply {
                text = subtitle
                textSize = 12f
                setTextColor(Color.parseColor("#64748B"))
                setPadding(0, dp(2), 0, 0)
            })
        }
    }

    private fun settingRow(title: String, subtitle: String, onClick: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, dp(8))
            setOnClickListener { onClick() }
            addView(TextView(this@MainActivity).apply {
                text = "$title  ›"
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#0F172A"))
            })
            addView(TextView(this@MainActivity).apply {
                text = subtitle
                textSize = 12f
                setTextColor(Color.parseColor("#64748B"))
            })
        }
    }

    private fun sectionLabel(label: String): TextView {
        return TextView(this).apply {
            text = label
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#64748B"))
            setPadding(dp(2), dp(16), 0, dp(8))
        }
    }

    private fun pickLanguage(isSource: Boolean, onDone: () -> Unit) {
        val names = languages.map { it.second }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(if (isSource) "Translate From" else "Translate To")
            .setItems(names) { _, which ->
                val code = languages[which].first
                val key = if (isSource) "source_lang_code" else "target_lang_code"
                prefs.edit().putString(key, code).apply()
                onDone()
            }
            .show()
    }

    private fun langName(code: String): String {
        return languages.firstOrNull { it.first == code }?.second ?: code.uppercase()
    }

    private fun hasOverlayPermission(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)
    }

    private fun requestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        } else {
            Toast.makeText(this, "Overlay permission already granted", Toast.LENGTH_SHORT).show()
        }
    }

    private fun roundedBg(fillHex: String, radiusDp: Float, strokeHex: String? = null): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = dp(radiusDp.toInt()).toFloat()
            setColor(Color.parseColor(fillHex))
            if (strokeHex != null) {
                setStroke(dp(1), Color.parseColor(strokeHex))
            }
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
