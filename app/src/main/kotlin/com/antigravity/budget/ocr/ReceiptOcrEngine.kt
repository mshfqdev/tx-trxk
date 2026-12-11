package com.antigravity.budget.ocr

import android.content.Context
import android.net.Uri
import com.antigravity.budget.model.ParsedReceiptDraft
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class ReceiptOcrEngine(private val context: Context) {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun recognizeFromUri(uri: Uri, savedImagePath: String? = null): ParsedReceiptDraft {
        val image = InputImage.fromFilePath(context, uri)
        val result = suspendCancellableCoroutine { continuation ->
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    continuation.resume(visionText)
                }
                .addOnFailureListener { error ->
                    continuation.resumeWithException(error)
                }
        }

        val ocrLines = result.textBlocks.flatMap { block ->
            block.lines.mapNotNull { line ->
                val box = line.boundingBox ?: return@mapNotNull null
                OcrTextLine(
                    text = line.text,
                    left = box.left,
                    top = box.top,
                    right = box.right,
                    bottom = box.bottom
                )
            }
        }

        return if (ocrLines.isNotEmpty()) {
            ReceiptParser.parseFromGeometry(ocrLines, imagePath = savedImagePath)
        } else {
            ReceiptParser.parseFromText(result.text, imagePath = savedImagePath)
        }
    }
}
