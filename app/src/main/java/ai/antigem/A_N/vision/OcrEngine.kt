package ai.antigem.A_N.vision

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Offline text recognition with ML Kit. The model ships inside the app, so this
 * works with no network and no download step.
 */
class OcrEngine {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun recognize(bitmap: Bitmap): String = suspendCancellableCoroutine { cont ->
        recognizer.process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { result ->
                val text = result.text.trim()
                if (cont.isActive) {
                    cont.resume(
                        if (text.isEmpty()) "No readable text was found in this image." else text
                    )
                }
            }
            .addOnFailureListener { error ->
                if (cont.isActive) {
                    cont.resumeWithException(
                        IllegalStateException(error.message ?: "Text recognition failed", error)
                    )
                }
            }
    }

    fun close() {
        try {
            recognizer.close()
        } catch (_: Exception) {
        }
    }
}
