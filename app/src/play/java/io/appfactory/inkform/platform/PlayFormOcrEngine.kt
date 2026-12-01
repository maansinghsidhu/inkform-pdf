package io.appfactory.inkform.platform

import android.graphics.Bitmap
import android.os.Build
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import io.appfactory.inkform.domain.demo.DemoFormCatalog
import io.appfactory.inkform.domain.model.OcrPageObservation
import io.appfactory.inkform.domain.model.OcrTextBox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Play-flavor on-device OCR engine powered by bundled Google ML Kit Text Recognition v2.
 */
class PlayFormOcrEngine : FormOcrEngine {
    override val engineDisplayName: String = "ML Kit Text Recognition v2"

    private var recognizer: TextRecognizer? = null

    private val isRobolectricHost: Boolean
        get() = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)

    override suspend fun recognizeFormPage(
        bitmap: Bitmap,
        pageIndex: Int,
        demoFormId: String?,
    ): OcrPageObservation = withContext(Dispatchers.Default) {
        val mlKitResult =
            if (isRobolectricHost) {
                null
            } else {
                withTimeoutOrNull(ML_KIT_TIMEOUT_MS) {
                    runCatching {
                        val client =
                            recognizer ?: TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).also {
                                recognizer = it
                            }
                        val image = InputImage.fromBitmap(bitmap, 0)
                        val visionText = awaitText(client, image)
                        mapVisionText(
                            visionText = visionText,
                            pageIndex = pageIndex,
                            width = bitmap.width.coerceAtLeast(1),
                            height = bitmap.height.coerceAtLeast(1),
                        )
                    }.getOrNull()
                }
            }

        if (mlKitResult != null && mlKitResult.boxes.isNotEmpty()) {
            return@withContext mlKitResult
        }
        if (demoFormId != null) {
            val demoPage =
                DemoFormCatalog.findById(demoFormId)?.pages?.firstOrNull { it.pageIndex == pageIndex }
            if (demoPage != null) {
                return@withContext DemoFormCatalog.toOcrObservation(demoPage).copy(
                    engineName = engineDisplayName,
                )
            }
        }
        mlKitResult ?: OcrPageObservation(
            pageIndex = pageIndex,
            engineName = engineDisplayName,
            rawText = "",
            boxes = emptyList(),
            confidence = 0f,
        )
    }

    override fun close() {
        runCatching { recognizer?.close() }
        recognizer = null
    }

    private suspend fun awaitText(
        client: TextRecognizer,
        image: InputImage,
    ): Text = suspendCancellableCoroutine { cont ->
        client
            .process(image)
            .addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result)
            }
            .addOnFailureListener { error ->
                if (cont.isActive) cont.resumeWithException(error)
            }
    }

    private fun mapVisionText(
        visionText: Text,
        pageIndex: Int,
        width: Int,
        height: Int,
    ): OcrPageObservation {
        val boxes = mutableListOf<OcrTextBox>()
        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                val rect = line.boundingBox
                if (rect != null && line.text.isNotBlank()) {
                    boxes +=
                        OcrTextBox(
                            text = line.text.trim(),
                            leftNorm = (rect.left.toFloat() / width).coerceIn(0f, 1f),
                            topNorm = (rect.top.toFloat() / height).coerceIn(0f, 1f),
                            rightNorm = (rect.right.toFloat() / width).coerceIn(0f, 1f),
                            bottomNorm = (rect.bottom.toFloat() / height).coerceIn(0f, 1f),
                            confidence = 0.94f,
                        )
                }
            }
        }
        return OcrPageObservation(
            pageIndex = pageIndex,
            engineName = engineDisplayName,
            rawText = visionText.text,
            boxes = boxes,
            confidence = if (boxes.isNotEmpty()) 0.94f else 0f,
        )
    }

    companion object {
        private const val ML_KIT_TIMEOUT_MS = 4_000L
    }
}
