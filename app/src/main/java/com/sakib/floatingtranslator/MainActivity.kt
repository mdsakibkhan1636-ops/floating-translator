package com.sakib.floatingtranslator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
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
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

data class LanguageOption(
    val label: String,
    val code: String,
    val ttsLocale: Locale
)

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences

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
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(40, 48, 40, 64)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val titleView = TextView(this).apply {
            text = "🔍 Hi Dictionary & Floating Translator"
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        }

        val subtitleView = TextView(this).apply {
            text = "Free instant screen & voice translator • ${languages.size} language/region options"
            textSize = 13f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 8, 0, 28)
        }

        root.addView(titleView)
        root.addView(subtitleView)

        val masterSwitch = Switch(this).apply {
            text = "Master Floating Service (ON / OFF)"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("master_enabled", false)
            setPadding(24, 24, 24, 24)
            setBackgroundColor(Color.parseColor("#1E293B"))
        }

        masterSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("master_enabled", isChecked).apply()
            if (isChecked) {
                if (!Settings.canDrawOverlays(this)) {
                    Toast.makeText(
                        this,
                        "Please allow Display over other apps first",
                        Toast.LENGTH_SHORT
                    ).show()
                    masterSwitch.isChecked = false
                    prefs.edit().putBoolean("master_enabled", false).apply()
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                } else {
                    startBubbleService()
                    Toast.makeText(this, "Floating Translator ON", Toast.LENGTH_SHORT).show()
                }
            } else {
                stopBubbleService()
                TtsHelper.stop()
                Toast.makeText(this, "Floating Translator OFF", Toast.LENGTH_SHORT).show()
            }
        }

        root.addView(masterSwitch)
        root.addView(spacer(20))

        val textSwitch = Switch(this).apply {
            text = "Text Translation (ON / OFF)"
            textSize = 15f
            setTextColor(Color.parseColor("#E2E8F0"))
            isChecked = prefs.getBoolean("text_enabled", true)
            setPadding(24, 20, 24, 20)
            setBackgroundColor(Color.parseColor("#1E293B"))
        }

        textSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("text_enabled", isChecked).apply()
        }

        root.addView(textSwitch)
        root.addView(spacer(14))

        val voiceSwitch = Switch(this).apply {
            text = "Auto Read Aloud / Voice (ON / OFF)"
            textSize = 15f
            setTextColor(Color.parseColor("#E2E8F0"))
            isChecked = TtsHelper.isAutoSpeakEnabled(this@MainActivity)
            setPadding(24, 20, 24, 20)
            setBackgroundColor(Color.parseColor("#1E293B"))
        }

        voiceSwitch.setOnCheckedChangeListener { _, isChecked ->
            TtsHelper.setAutoSpeakEnabled(this@MainActivity, isChecked)
            prefs.edit().putBoolean("voice_enabled", isChecked).apply()
            if (!isChecked) {
                TtsHelper.stop()
            }
        }

        root.addView(voiceSwitch)
        root.addView(spacer(16))

        root.addView(sectionLabel("Voice Profile (Female / Male / Child)"))
        val voiceLabels = listOf(
            "👩 Female Voice",
            "👨 Male Voice",
            "🧒 Child Voice"
        )
        val voiceSpinner = Spinner(this).apply {
            setBackgroundColor(Color.parseColor("#1E293B"))
            setPadding(20, 20, 20, 20)
        }
        val voiceAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            voiceLabels
        )
        voiceSpinner.adapter = voiceAdapter
        val initialVoiceIndex = when (TtsHelper.getVoiceType(this)) {
            TtsHelper.VoiceType.FEMALE -> 0
            TtsHelper.VoiceType.MALE -> 1
            TtsHelper.VoiceType.CHILD -> 2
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
        root.addView(spacer(24))

        root.addView(sectionLabel("Translate From (Source Language)"))
        val fromSpinner = Spinner(this).apply {
            setBackgroundColor(Color.parseColor("#1E293B"))
            setPadding(20, 20, 20, 20)
        }

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            languages.map { it.label }
        )

        fromSpinner.adapter = adapter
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
        root.addView(spacer(16))

        root.addView(sectionLabel("Translate To (Target Language)"))
        val toSpinner = Spinner(this).apply {
            setBackgroundColor(Color.parseColor("#1E293B"))
            setPadding(20, 20, 20, 20)
        }

        toSpinner.adapter = adapter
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
        root.addView(spacer(24))

        root.addView(sectionLabel("Quick Text / Copy & Read Aloud Test"))
        val sampleInput = EditText(this).apply {
            hint = "Paste or type text to copy or speak..."
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1E293B"))
            setPadding(24, 24, 24, 24)
            minLines = 3
        }

        root.addView(sampleInput)
        root.addView(spacer(16))

        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val copyBtn = Button(this).apply {
            text = "Copy Text"
            setBackgroundColor(Color.parseColor("#2563EB"))
            setTextColor(Color.WHITE)
        }
        copyBtn.setOnClickListener {
            val textToCopy = sampleInput.text.toString()
            if (textToCopy.isNotBlank()) {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("TranslatedText", textToCopy))
                Toast.makeText(this, "Copied to clipboard", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Enter text first", Toast.LENGTH_SHORT).show()
            }
        }

        val speakBtn = Button(this).apply {
            text = "Speak"
            setBackgroundColor(Color.parseColor("#059669"))
            setTextColor(Color.WHITE)
        }
        speakBtn.setOnClickListener {
            val textToSpeak = sampleInput.text.toString()
            if (textToSpeak.isNotBlank()) {
                val targetLang = languages[toSpinner.selectedItemPosition]
                TtsHelper.speak(this, textToSpeak, targetLang.code)
            } else {
                Toast.makeText(this, "Enter text first", Toast.LENGTH_SHORT).show()
            }
        }

        val stopBtn = Button(this).apply {
            text = "Stop"
            setBackgroundColor(Color.parseColor("#DC2626"))
            setTextColor(Color.WHITE)
        }
        stopBtn.setOnClickListener {
            TtsHelper.stop()
        }

        actionRow.addView(
            copyBtn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                .apply { rightMargin = 10 }
        )
        actionRow.addView(
            speakBtn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                .apply { rightMargin = 10 }
        )
        actionRow.addView(
            stopBtn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        root.addView(actionRow)
        root.addView(spacer(24))

        val overlayBtn = Button(this).apply {
            text = "1. Overlay Permission"
            setBackgroundColor(Color.parseColor("#334155"))
            setTextColor(Color.WHITE)
        }
        overlayBtn.setOnClickListener {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        }

        val accessBtn = Button(this).apply {
            text = "2. Accessibility Service"
            setBackgroundColor(Color.parseColor("#334155"))
            setTextColor(Color.WHITE)
        }
        accessBtn.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        root.addView(overlayBtn)
        root.addView(spacer(12))
        root.addView(accessBtn)

        scrollView.addView(root)
        setContentView(scrollView)
    }

    private fun sectionLabel(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 14f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.parseColor("#CBD5E1"))
        setPadding(0, 0, 0, 8)
    }

    private fun spacer(heightDp: Int): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, heightDp)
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
