package io.appfactory.inkform.platform

import android.graphics.Bitmap
import io.appfactory.inkform.domain.model.OcrPageObservation

/**
 * Dual-flavor on-device form OCR engine:
 * - `foss`: Apache-2.0 Tesseract 5 (`tesseract4android`) + geometric/demo fallback
 * - `play`: Bundled Google ML Kit Text Recognition v2
 */
interface FormOcrEngine : AutoCloseable {
    val engineDisplayName: String

    suspend fun recognizeFormPage(
        bitmap: Bitmap,
        pageIndex: Int,
        demoFormId: String? = null,
    ): OcrPageObservation
}
