package com.sakib.floatingtranslator

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

object TtsHelper {

    private const val PREFS_NAME = "floating_translator_prefs"
    private const val KEY_AUTO_SPEAK = "auto_speak_enabled"
    private const val KEY_VOICE_TYPE = "voice_type"

    enum class VoiceType {
        FEMALE,
        MALE,
        CHILD
    }

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var pendingSpeak: Triple<String, String, VoiceType>? = null

    fun isAutoSpeakEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_AUTO_SPEAK, true)
    }

    fun setAutoSpeakEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_AUTO_SPEAK, enabled).apply()
    }

    fun getVoiceType(context: Context): VoiceType {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_VOICE_TYPE, VoiceType.FEMALE.name)
        return try {
            VoiceType.valueOf(saved ?: VoiceType.FEMALE.name)
        } catch (_: Exception) {
            VoiceType.FEMALE
        }
    }

    fun setVoiceType(context: Context, voiceType: VoiceType) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_VOICE_TYPE, voiceType.name).apply()
    }

    fun init(context: Context) {
        if (tts != null) return
        val appContext = context.applicationContext
        tts = TextToSpeech(appContext) { status ->
            isInitialized = (status == TextToSpeech.SUCCESS)
            if (isInitialized) {
                pendingSpeak?.let { (text, lang, voice) ->
                    pendingSpeak = null
                    performSpeak(text, lang, voice)
                }
            } else {
                pendingSpeak = null
            }
        }
    }

    fun speakIfAutoEnabled(
        context: Context,
        text: String,
        languageCode: String = "bn"
    ) {
        if (isAutoSpeakEnabled(context)) {
            speak(context, text, languageCode, getVoiceType(context))
        }
    }

    fun speak(
        context: Context,
        text: String,
        languageCode: String = "bn",
        voiceType: VoiceType = getVoiceType(context)
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return

        if (tts == null) {
            isInitialized = false
            pendingSpeak = Triple(cleanText, languageCode, voiceType)
            init(context)
            return
        }

        if (!isInitialized) {
            pendingSpeak = Triple(cleanText, languageCode, voiceType)
            return
        }

        performSpeak(cleanText, languageCode, voiceType)
    }

    private fun resolveLocale(languageCode: String): Locale {
        val base = languageCode.trim()
            .substringBefore("-")
            .substringBefore("_")
            .lowercase(Locale.ROOT)

        return when (base) {
            "bn", "ben" -> Locale("bn", "BD")
            "en", "eng" -> Locale.US
            "hi", "hin" -> Locale("hi", "IN")
            "ar", "ara" -> Locale("ar")
            else -> if (languageCode.isNotBlank()) {
                Locale.forLanguageTag(languageCode)
            } else {
                Locale.US
            }
        }
    }

    private fun performSpeak(text: String, languageCode: String, voiceType: VoiceType) {
        val engine = tts ?: return
        val locale = resolveLocale(languageCode)

        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
        }

        when (voiceType) {
            VoiceType.FEMALE -> {
                engine.setPitch(1.15f)
                engine.setSpeechRate(1.0f)
            }
            VoiceType.MALE -> {
                engine.setPitch(0.75f)
                engine.setSpeechRate(0.95f)
            }
            VoiceType.CHILD -> {
                engine.setPitch(1.55f)
                engine.setSpeechRate(1.08f)
            }
        }

        engine.stop()
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "translator_tts")
    }

    fun stop() {
        pendingSpeak = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun shutdown() {
        pendingSpeak = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        isInitialized = false
    }
}
