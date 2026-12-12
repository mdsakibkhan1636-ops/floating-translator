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
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

data class LanguageOption(
    val label: String,
    val code: String,
    val ttsLocale: Locale
)

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var masterSwitch: Switch
    private lateinit var fromSpinner: Spinner
    private lateinit var toSpinner: Spinner
    private var permissionDialogShown = false

    private val flagMap = mapOf(
        "bn" to "🇧🇩",
        "en" to "🇺🇸",
        "hi" to "🇮🇳",
        "ar" to "🇸🇦",
        "es" to "🇪🇸",
        "fr" to "🇫🇷",
        "de" to "🇩🇪",
        "ja" to "🇯🇵",
        "ko" to "🇰🇷",
        "zh" to "🇨🇳",
        "ru" to "🇷🇺",
        "pt" to "🇵🇹",
        "it" to "🇮🇹",
        "tr" to "🇹🇷",
        "th" to "🇹🇭",
        "id" to "🇮🇩",
        "ur" to "🇵🇰",
        "ta" to "🇮🇳",
        "te" to "🇮🇳",
        "mr" to "🇮🇳",
        "gu" to "🇮🇳",
        "pa" to "🇮🇳",
        "ml" to "🇮🇳",
        "kn" to "🇮🇳",
        "ne" to "🇳🇵",
        "si" to "🇱🇰",
        "my" to "🇲🇲",
        "km" to "🇰🇭",
        "lo" to "🇱🇦",
        "vi" to "🇻🇳",
        "ms" to "🇲🇾",
        "tl" to "🇵🇭",
        "fa" to "🇮🇷",
        "he" to "🇮🇱",
        "nl" to "🇳🇱",
        "sv" to "🇸🇪",
        "no" to "🇳🇴",
        "da" to "🇩🇰",
        "fi" to "🇫🇮",
        "pl" to "🇵🇱",
        "uk" to "🇺🇦",
        "el" to "🇬🇷",
        "hu" to "🇭🇺",
        "cs" to "🇨🇿",
        "ro" to "🇷🇴",
        "bg" to "🇧🇬",
        "sr" to "🇷🇸",
        "hr" to "🇭🇷",
        "sk" to "🇸🇰",
        "sl" to "🇸🇮",
        "et" to "🇪🇪",
        "lv" to "🇱🇻",
        "lt" to "🇱🇹",
        "sw" to "🇰🇪",
        "am" to "🇪🇹",
        "zu" to "🇿🇦",
        "af" to "🇿🇦",
        "ha" to "🇳🇬",
        "yo" to "🇳🇬",
        "ig" to "🇳🇬"
    )

    private val languages: List<LanguageOption> by lazy {
        buildAllLanguagesList()
    }

    private fun buildAllLanguagesList(): List<LanguageOption> {
        val seenKeys = mutableSetOf<String>()
        val result = mutableListOf<LanguageOption>()

        val locales = Locale.getAvailableLocales()
            .filter {
                it.language.isNotBlank() && it.language.length in 2..3
            }
            .sortedBy { locale ->
                val langName = locale.getDisplayLanguage(Locale.ENGLISH)
                val countryName = locale.getDisplayCountry(Locale.ENGLISH)
                if (countryName.isNotBlank()) "$langName ($countryName)" else langName
            }

        for (locale in locales) {
            val langCode = locale.language.lowercase(Locale.ROOT)
            val countryCode = locale.country.uppercase(Locale.ROOT)
            val key = if (countryCode.isNotBlank()) "$langCode-$countryCode" else langCode
            if (!seenKeys.add(key)) continue

            val langName = locale.getDisplayLanguage(Locale.ENGLISH).ifBlank { langCode }
            val countryName = locale.getDisplayCountry(Locale.ENGLISH)
            val flag = flagMap[langCode] ?: "🌐"

            val fullName = if (countryName.isNotBlank()) {
                "$flag $langName - $countryName"
            } else {
                "$flag $langName"
            }

            val mlCode = if (countryCode.isNotBlank()) "$langCode-$countryCode" else langCode
            result.add(
                LanguageOption(
                    label = fullName,
                    code = mlCode,
                    ttsLocale = locale
                )
            )
        }

        val priority = listOf("en-US", "bn-BD", "en", "bn")
        val topItems = mutableListOf<LanguageOption>()
        for (p in priority) {
            result.find { it.code.equals(p, ignoreCase = true) }?.let { match ->
                if (topItems.none { it.label == match.label }) {
                    topItems.add(match)
                }
            }
        }

        val remaining = result.filter { item -> topItems.none { it.label == item.label } }
        return topItems + remaining
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = getSharedPreferences("floating_translator_prefs", Context.MODE_PRIVATE)
        TtsHelper.init(this)

        val scrollView = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0B1120"))
            setPadding(36, 44, 36, 60)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val bannerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 26, 28, 26)
            background = GradientDrawable().apply {
                cornerRadius = 24f
                setColor(Color.parseColor("#1D4ED8"))
            }
        }

        val titleView = TextView(this).apply {
            text = "T  Hi Floating Translator"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }

        val subtitleView = TextView(this).apply {
            text = "Fast screen & text translator • ${languages.size} language options"
            textSize = 13f
            setTextColor(Color.parseColor("#DBEAFE"))
            setPadding(0, 6, 0, 0)
        }

        bannerCard.addView(titleView)
        bannerCard.addView(subtitleView)
        root.addView(bannerCard)
        root.addView(spacer(22))

        masterSwitch = Switch(this).apply {
            text = "Floating Ball Service (ON / OFF)"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("master_enabled", false)
            setPadding(24, 24, 24, 24)
            background = cardDrawable("#1E293B")
        }

        masterSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("master_enabled", isChecked).apply()
            if (isChecked) {
                if (!hasOverlayPermission()) {
                    Toast.makeText(
                        this,
                        "প্রথমে Display over other apps পারমিশন দিন",
                        Toast.LENGTH_SHORT
                    ).show()
                    masterSwitch.isChecked = false
                    prefs.edit().putBoolean("master_enabled", false).apply()
                    openOverlayPermissionScreen()
                } else {
                    startBubbleService()
                    Toast.makeText(this, "Floating Translator চালু হয়েছে", Toast.LENGTH_SHORT).show()
                }
            } else {
                stopBubbleService()
                TtsHelper.stop()
                Toast.makeText(this, "Floating Translator বন্ধ হয়েছে", Toast.LENGTH_SHORT).show()
            }
        }

        root.addView(masterSwitch)
        root.addView(spacer(16))

        val textSwitch = Switch(this).apply {
            text = "Show Original & Translated Text"
            textSize = 15f
            setTextColor(Color.parseColor("#E2E8F0"))
            isChecked = prefs.getBoolean("text_enabled", true)
            setPadding(24, 20, 24, 20)
            background = cardDrawable("#1E293B")
        }

        textSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("text_enabled", isChecked).apply()
        }

        root.addView(textSwitch)
        root.addView(spacer(12))

        val voiceSwitch = Switch(this).apply {
            text = "Auto Read Aloud / Voice (ON / OFF)"
            textSize = 15f
            setTextColor(Color.parseColor("#E2E8F0"))
            isChecked = TtsHelper.isAutoSpeakEnabled(this@MainActivity)
            setPadding(24, 20, 24, 20)
            background = cardDrawable("#1E293B")
        }

        voiceSwitch.setOnCheckedChangeListener { _, isChecked ->
            TtsHelper.setAutoSpeakEnabled(this@MainActivity, isChecked)
            prefs.edit().putBoolean("voice_enabled", isChecked).apply()
            if (!isChecked) {
                TtsHelper.stop()
            }
        }

        root.addView(voiceSwitch)
        root.addView(spacer(18))

        root.addView(sectionLabel("Voice Profile (Female / Male / Child)"))
        val voiceLabels = listOf(
            "👩 Female Voice",
            "👨 Male Voice",
            "🧒 Child Voice"
        )

        val voiceSpinner = Spinner(this).apply {
            background = cardDrawable("#1E293B")
            setPadding(20, 20, 20, 20)
        }

        val voiceAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            voiceLabels
        )
        voiceSpinner.adapter = voiceAdapter
        val initialVoiceIndex = when (TtsHelper.getVoiceType(this)) {
            TtsHelper.VoiceType.MALE -> 1
            TtsHelper.VoiceType.CHILD -> 2
            else -> 0
        }
        voiceSpinner.setSelection(initialVoiceIndex)

        var voiceSpinnerInitialized = false
        voiceSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                pos: Int,
                id: Long
            ) {
                val selectedType = when (pos) {
                    1 -> TtsHelper.VoiceType.MALE
                    2 -> TtsHelper.VoiceType.CHILD
                    else -> TtsHelper.VoiceType.FEMALE
                }
                TtsHelper.setVoiceType(this@MainActivity, selectedType)

                if (!voiceSpinnerInitialized) {
                    voiceSpinnerInitialized = true
                    return
                }

                val sampleText = when (selectedType) {
                    TtsHelper.VoiceType.FEMALE -> "Female voice selected"
                    TtsHelper.VoiceType.MALE -> "Male voice selected"
                    TtsHelper.VoiceType.CHILD -> "Child voice selected"
                }
                TtsHelper.speak(this@MainActivity, sampleText, "en", selectedType)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        root.addView(voiceSpinner)
        root.addView(spacer(20))

        root.addView(sectionLabel("Translate From (Source)"))
        fromSpinner = Spinner(this).apply {
            background = cardDrawable("#1E293B")
            setPadding(20, 20, 20, 20)
        }

        val langAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            languages.map { it.label }
        )

        fromSpinner.adapter = langAdapter
        val savedSourceIndex = prefs.getInt("source_lang_index", 0).coerceIn(0, languages.lastIndex)
        fromSpinner.setSelection(savedSourceIndex)
        fromSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                pos: Int,
                id: Long
            ) {
                prefs.edit().apply {
                    putInt("source_lang_index", pos)
                    putString("source_lang_code", languages[pos].code)
                    apply()
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        root.addView(fromSpinner)
        root.addView(spacer(12))

        val swapBtn = Button(this).apply {
            text = "⇄  Swap Languages"
            textSize = 13f
            setBackgroundColor(Color.parseColor("#334155"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val fromPos = fromSpinner.selectedItemPosition
                val toPos = toSpinner.selectedItemPosition
                fromSpinner.setSelection(toPos)
                toSpinner.setSelection(fromPos)
            }
        }
        root.addView(swapBtn)
        root.addView(spacer(12))

        root.addView(sectionLabel("Translate To (Target)"))
        toSpinner = Spinner(this).apply {
            background = cardDrawable("#1E293B")
            setPadding(20, 20, 20, 20)
        }

        toSpinner.adapter = langAdapter
        val defaultTarget = if (languages.size > 1) 1 else 0
        val savedTargetIndex = prefs.getInt("target_lang_index", defaultTarget).coerceIn(0, languages.lastIndex)
        toSpinner.setSelection(savedTargetIndex)
        toSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                pos: Int,
                id: Long
            ) {
                prefs.edit().apply {
                    putInt("target_lang_index", pos)
                    putString("target_lang_code", languages[pos].code)
                    apply()
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        root.addView(toSpinner)
        root.addView(spacer(22))

        root.addView(sectionLabel("Quick Text / Copy & Speak"))
        val sampleInput = EditText(this).apply {
            hint = "Paste or type text here..."
            setHintTextColor(Color.parseColor("#94A3B8"))
            setTextColor(Color.WHITE)
            background = cardDrawable("#1E293B")
            setPadding(24, 24, 24, 24)
            minLines = 3
        }

        root.addView(sampleInput)
        root.addView(spacer(14))

        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val copyBtn = Button(this).apply {
            text = "Copy"
            textSize = 12f
            setBackgroundColor(Color.parseColor("#2563EB"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val textToCopy = sampleInput.text.toString()
                if (textToCopy.isNotBlank()) {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("TranslatedText", textToCopy))
                    Toast.makeText(this@MainActivity, "Copied", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@MainActivity, "আগে লেখা লিখুন বা পেস্ট করুন", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val speakBtn = Button(this).apply {
            text = "Speak"
            textSize = 12f
            setBackgroundColor(Color.parseColor("#059669"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val textToSpeak = sampleInput.text.toString()
                if (textToSpeak.isNotBlank()) {
                    val targetLang = languages[toSpinner.selectedItemPosition]
                    TtsHelper.speak(this@MainActivity, textToSpeak, targetLang.code)
                } else {
                    Toast.makeText(this@MainActivity, "আগে লেখা লিখুন বা পেস্ট করুন", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val stopBtn = Button(this).apply {
            text = "Stop"
            textSize = 12f
            setBackgroundColor(Color.parseColor("#DC2626"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                TtsHelper.stop()
            }
        }

        actionRow.addView(
            copyBtn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = 10
            }
        )
        actionRow.addView(
            speakBtn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = 10
            }
        )
        actionRow.addView(
            stopBtn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        root.addView(actionRow)
        root.addView(spacer(22))

        root.addView(sectionLabel("Required Permissions"))
        val overlayBtn = Button(this).apply {
            text = "1. Overlay Permission (Display over other apps)"
            textSize = 13f
            setBackgroundColor(Color.parseColor("#1E3A8A"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                openOverlayPermissionScreen()
            }
        }

        val accessBtn = Button(this).apply {
            text = "2. Accessibility Service (Screen Text)"
            textSize = 13f
            setBackgroundColor(Color.parseColor("#1E3A8A"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        root.addView(overlayBtn)
        root.addView(spacer(12))
        root.addView(accessBtn)

        scrollView.addView(root)
        setContentView(scrollView)

        promptPermissionsIfNeeded()
    }

    override fun onResume() {
        super.onResume()
        if (hasOverlayPermission() && prefs.getBoolean("master_enabled", false)) {
            masterSwitch.isChecked = true
            startBubbleService()
        }
    }

    private fun hasOverlayPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else {
            true
        }
    }

    private fun openOverlayPermissionScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
    }

    private fun promptPermissionsIfNeeded() {
        if (permissionDialogShown) return
        if (!hasOverlayPermission()) {
            permissionDialogShown = true
            AlertDialog.Builder(this)
                .setTitle("অনুমতি প্রয়োজন")
                .setMessage("অন্য অ্যাপের ওপর ফ্লোটিং অনুবাদ বল দেখাতে Overlay পারমিশন এবং স্ক্রিনের লেখা ধরতে Accessibility সার্ভিস চালু করুন।")
                .setPositiveButton("Overlay চালু করুন") { _, _ ->
                    openOverlayPermissionScreen()
                }
                .setNeutralButton("Accessibility") { _, _ ->
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
                .setNegativeButton("পরে করবো", null)
                .show()
        }
    }

    private fun cardDrawable(hexColor: String): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = 18f
            setColor(Color.parseColor(hexColor))
        }
    }

    private fun sectionLabel(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#93C5FD"))
            setPadding(0, 0, 0, 8)
        }
    }

    private fun spacer(heightDp: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                heightDp
            )
        }
    }

    private fun startBubbleService() {
        try {
            val intent = Intent(
                this,
                Class.forName("com.sakib.floatingtranslator.FloatingBubbleService")
            )
            startService(intent)
        } catch (_: Exception) {
        }
    }

    private fun stopBubbleService() {
        try {
            val intent = Intent(
                this,
                Class.forName("com.sakib.floatingtranslator.FloatingBubbleService")
            )
            stopService(intent)
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        TtsHelper.stop()
        super.onDestroy()
    }
}
