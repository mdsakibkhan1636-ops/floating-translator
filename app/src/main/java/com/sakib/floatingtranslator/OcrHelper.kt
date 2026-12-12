package com.sakib.floatingtranslator

import android.graphics.Bitmap
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

object OcrHelper {

    fun recognizeTextFromBitmap(
        bitmap: Bitmap,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val image = InputImage.fromBitmap(bitmap, 0)

        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                val extracted = visionText.text.trim()
                if (extracted.isNotEmpty()) {
                    onResult(extracted)
                } else {
                    onError("No text found in image")
                }
            }
            .addOnFailureListener { e ->
                onError(e.localizedMessage ?: "OCR failed")
            }
            .addOnCompleteListener {
                recognizer.close()
            }
    }

    fun translateText(
        text: String,
        sourceCode: String,
        targetCode: String,
        onTranslated: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            onTranslated(text)
            return
        }

        val src = mapToMLKitLanguage(sourceCode)
        val tgt = mapToMLKitLanguage(targetCode)

        if (src == null || tgt == null) {
            onError("Language model not supported locally")
            return
        }

        if (src == tgt) {
            onTranslated(cleanText)
            return
        }

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(src)
            .setTargetLanguage(tgt)
            .build()

        val translator = Translation.getClient(options)
        val conditions = DownloadConditions.Builder().build()

        translator.downloadModelIfNeeded(conditions)
            .addOnSuccessListener {
                translator.translate(cleanText)
                    .addOnSuccessListener { translated ->
                        onTranslated(translated.trim().ifEmpty { cleanText })
                        translator.close()
                    }
                    .addOnFailureListener { e ->
                        onError(e.localizedMessage ?: "Translation failed")
                        translator.close()
                    }
            }
            .addOnFailureListener { e ->
                onError(e.localizedMessage ?: "Model download failed")
                translator.close()
            }
    }

    private fun mapToMLKitLanguage(code: String): String? {
        val clean = code.trim()
        if (clean.isEmpty()) return null

        val base = clean.substringBefore("-").substringBefore("_").lowercase()
        return when (base) {
            "en", "eng" -> TranslateLanguage.ENGLISH
            "bn", "ben" -> TranslateLanguage.BENGALI
            "hi", "hin" -> TranslateLanguage.HINDI
            "ar", "ara" -> TranslateLanguage.ARABIC
            "es", "spa" -> TranslateLanguage.SPANISH
            "fr", "fra", "fre" -> TranslateLanguage.FRENCH
            "de", "deu", "ger" -> TranslateLanguage.GERMAN
            "ja", "jpn" -> TranslateLanguage.JAPANESE
            "ko", "kor" -> TranslateLanguage.KOREAN
            "zh", "zho", "chi" -> TranslateLanguage.CHINESE
            "ur", "urd" -> TranslateLanguage.URDU
            "ru", "rus" -> TranslateLanguage.RUSSIAN
            "pt", "por" -> TranslateLanguage.PORTUGUESE
            "id", "ind" -> TranslateLanguage.INDONESIAN
            "th", "tha" -> TranslateLanguage.THAI
            "tr", "tur" -> TranslateLanguage.TURKISH
            else -> TranslateLanguage.fromLanguageTag(base)
        }
    }
}
