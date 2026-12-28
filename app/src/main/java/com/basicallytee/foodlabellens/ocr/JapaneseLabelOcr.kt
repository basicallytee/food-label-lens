package com.basicallytee.foodlabellens.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import kotlinx.coroutines.tasks.await

/**
 * 100% offline on-device OCR using the bundled ML Kit Japanese + Latin text recognition model.
 * No internet connection or model download is required at runtime.
 */
class JapaneseLabelOcr(private val context: Context) {

    private val recognizer by lazy {
        TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
    }

    suspend fun recognizeText(imageUri: Uri): Result<String> = runCatching {
        val inputImage = InputImage.fromFilePath(context, imageUri)
        val result = recognizer.process(inputImage).await()
        result.text
    }

    fun close() {
        recognizer.close()
    }
}
