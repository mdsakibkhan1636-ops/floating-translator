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
        val src = mapToMlKitLanguage(sourceCode)
        val tgt = mapToMlKitLanguage(targetCode)

        if (src == null || tgt == null) {
            onError("Language model not supported locally")
            return
        }

        if (src == tgt) {
            onTranslated(text)
            return
        }

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(src)
            .setTargetLanguage(tgt)
            .build()

        val translator = Translation.getClient(options)
        val conditions = DownloadConditions.Builder()
            .build()

        translator.downloadModelIfNeeded(conditions)
            .addOnSuccessListener {
                translator.translate(text)
                    .addOnSuccessListener { translated ->
                        onTranslated(translated)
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

    private fun mapToMlKitLanguage(code: String): String? {
        val base = code.substringBefore("-").lowercase()
        return TranslateLanguage.fromLanguageTag(base)
    }
}
