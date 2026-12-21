package com.ieltsmastery.app.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * On-device ML Kit Text Recognition for handwritten/paper IELTS Writing Task 1 & Task 2 essays.
 */
object HandwritingOcrEngine {
    suspend fun recognizeFromUri(context: Context, imageUri: Uri): String {
        val image = InputImage.fromFilePath(context, imageUri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    recognizer.close()
                    if (cont.isActive) {
                        cont.resume(result.text.trim())
                    }
                }
                .addOnFailureListener { err ->
                    recognizer.close()
                    if (cont.isActive) {
                        cont.resumeWithException(err)
                    }
                }
        }
    }
}
