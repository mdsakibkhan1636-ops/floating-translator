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
        tts = TextToSpeech(context.applicationContext) { status ->
            isInitialized = (status == TextToSpeech.SUCCESS)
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
        if (text.isBlank()) return

        if (tts == null || !isInitialized) {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isInitialized = true
                    performSpeak(text, languageCode, voiceType)
                }
            }
        } else {
            performSpeak(text, languageCode, voiceType)
        }
    }

    private fun performSpeak(text: String, languageCode: String, voiceType: VoiceType) {
        val engine = tts ?: return
        val locale = when (languageCode.lowercase()) {
            "bn" -> Locale("bn", "BD")
            "en" -> Locale.US
            "hi" -> Locale("hi", "IN")
            "ar" -> Locale("ar")
            else -> Locale.forLanguageTag(languageCode)
        }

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
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
    }
}
