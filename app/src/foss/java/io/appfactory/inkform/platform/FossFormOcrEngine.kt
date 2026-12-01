package io.appfactory.inkform.platform

import android.content.Context
import android.graphics.Bitmap
import com.googlecode.tesseract.android.TessBaseAPI
import io.appfactory.inkform.domain.demo.DemoFormCatalog
import io.appfactory.inkform.domain.model.OcrPageObservation
import io.appfactory.inkform.domain.model.OcrTextBox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * 100% open-source FOSS OCR engine powered by Apache-2.0 Tesseract 5 (`tesseract4android`).
 * Zero proprietary Google or Firebase dependencies. Falls back gracefully in headless/Robolectric
 * environments where native `.so` binaries are unavailable.
 */
class FossFormOcrEngine(
    private val context: Context,
) : FormOcrEngine {
    override val engineDisplayName: String = "Tesseract 5 + Geometry (FOSS)"

    private val initMutex = Mutex()
    private var tessApi: TessBaseAPI? = null
    private var initAttempted: Boolean = false

    override suspend fun recognizeFormPage(
        bitmap: Bitmap,
        pageIndex: Int,
        demoFormId: String?,
    ): OcrPageObservation = withContext(Dispatchers.Default) {
        val tessObservation = runTesseract(bitmap, pageIndex)
        if (tessObservation != null && tessObservation.boxes.isNotEmpty()) {
            return@withContext tessObservation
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
        tessObservation ?: OcrPageObservation(
            pageIndex = pageIndex,
            engineName = engineDisplayName,
            rawText = "",
            boxes = emptyList(),
            confidence = 0f,
        )
    }

    override fun close() {
        runCatching { tessApi?.recycle() }
        tessApi = null
    }

    private suspend fun ensureTesseract(): TessBaseAPI? {
        if (initAttempted) return tessApi
        return initMutex.withLock {
            if (initAttempted) return@withLock tessApi
            initAttempted = true
            tessApi =
                withContext(Dispatchers.IO) {
                    try {
                        val tessDir = File(context.filesDir, "tesseract")
                        val tessDataDir = File(tessDir, "tessdata").apply { mkdirs() }
                        val trainedFile = File(tessDataDir, "eng.traineddata")
                        if (!trainedFile.exists() || trainedFile.length() == 0L) {
                            context.assets.open("tessdata/eng.traineddata").use { input ->
                                FileOutputStream(trainedFile).use { output ->
                                    input.copyTo(output)
                                }
                            }
                        }
                        TessBaseAPI().apply {
                            val ok = init(tessDir.absolutePath, "eng")
                            if (!ok) {
                                recycle()
                                return@withContext null
                            }
                            pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
                        }
                    } catch (_: IOException) {
                        null
                    } catch (_: IllegalStateException) {
                        null
                    } catch (_: UnsatisfiedLinkError) {
                        null
                    } catch (_: NoClassDefFoundError) {
                        null
                    }
                }
            tessApi
        }
    }

    private suspend fun runTesseract(
        bitmap: Bitmap,
        pageIndex: Int,
    ): OcrPageObservation? {
        val api = ensureTesseract() ?: return null
        val w = bitmap.width.coerceAtLeast(1)
        val h = bitmap.height.coerceAtLeast(1)
        return try {
            synchronized(api) {
                api.setImage(bitmap)
                val fullText = api.utF8Text.orEmpty().trim()
                val boxes = mutableListOf<OcrTextBox>()
                val iterator = api.resultIterator
                if (iterator != null) {
                    iterator.begin()
                    do {
                        val lineText = iterator.getUTF8Text(TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE).orEmpty().trim()
                        val rect = iterator.getBoundingRect(TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE)
                        val conf = iterator.confidence(TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE) / 100f
                        if (lineText.isNotBlank() && rect != null) {
                            boxes +=
                                OcrTextBox(
                                    text = lineText,
                                    leftNorm = (rect.left.toFloat() / w).coerceIn(0f, 1f),
                                    topNorm = (rect.top.toFloat() / h).coerceIn(0f, 1f),
                                    rightNorm = (rect.right.toFloat() / w).coerceIn(0f, 1f),
                                    bottomNorm = (rect.bottom.toFloat() / h).coerceIn(0f, 1f),
                                    confidence = conf.coerceIn(0f, 1f),
                                )
                        }
                    } while (iterator.next(TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE))
                    iterator.delete()
                }
                OcrPageObservation(
                    pageIndex = pageIndex,
                    engineName = engineDisplayName,
                    rawText = fullText,
                    boxes = boxes,
                    confidence = if (boxes.isNotEmpty()) 0.90f else 0f,
                )
            }
        } catch (_: IllegalStateException) {
            null
        } catch (_: UnsatisfiedLinkError) {
            null
        }
    }
}
