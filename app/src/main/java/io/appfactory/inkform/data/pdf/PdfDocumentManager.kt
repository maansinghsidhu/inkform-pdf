package io.appfactory.inkform.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import io.appfactory.inkform.domain.demo.DemoFormCatalog
import io.appfactory.inkform.domain.demo.DemoFormTemplate
import io.appfactory.inkform.domain.model.AcroFormFieldHint
import io.appfactory.inkform.domain.model.CompanyStamp
import io.appfactory.inkform.domain.model.FormAnnotation
import io.appfactory.inkform.domain.model.FormDocument
import io.appfactory.inkform.domain.model.FormSourceType
import io.appfactory.inkform.domain.model.SavedSignature
import io.appfactory.inkform.domain.pdf.AcroFormParser
import io.appfactory.inkform.domain.security.AuditDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

data class ImportedPdfInfo(
    val title: String,
    val localPath: String,
    val pageCount: Int,
)

data class ExportedPdfResult(
    val file: File,
    val sha256Hex: String,
    val pageCount: Int,
)

private data class ExportWriteInput(
    val outFile: File,
    val document: FormDocument,
    val annotationsByPage: Map<Int, List<FormAnnotation>>,
    val signatures: Map<String, SavedSignature>,
    val stamps: Map<String, CompanyStamp>,
    val auditFooter: String?,
)

/**
 * Manages PDF creation (demo forms & camera scans), hi-res page rendering (`PdfRenderer` with
 * reliable fallback), AcroForm field extraction, and watermark-free flattened PDF export (`PdfDocument`).
 */
class PdfDocumentManager(
    private val context: Context,
) {
    private val formsDir: File
        get() = File(context.filesDir, "forms").apply { mkdirs() }

    private val exportsDir: File
        get() = File(context.filesDir, "exports").apply { mkdirs() }

    suspend fun createDemoPdf(
        template: DemoFormTemplate,
        fileId: String,
    ): File = withContext(Dispatchers.IO) {
        val outFile = File(formsDir, "$fileId.pdf")
        val ok =
            MinimalPdfWriter.writeAndroidPdf(outFile) { pdfDoc ->
                val pageBounds = RectF(0f, 0f, LETTER_WIDTH_PT.toFloat(), LETTER_HEIGHT_PT.toFloat())
                for (page in template.pages) {
                    val info =
                        PdfDocument.PageInfo.Builder(
                            LETTER_WIDTH_PT,
                            LETTER_HEIGHT_PT,
                            page.pageIndex + 1,
                        ).create()
                    val pdfPage = pdfDoc.startPage(info)
                    PdfDemoPageDrawer.drawDemoFormPage(pdfPage.canvas, template, page, pageBounds)
                    pdfDoc.finishPage(pdfPage)
                }
            }
        if (!ok) {
            val pages = template.pages.map { page -> listOf(template.title) + page.elements.map { it.label } }
            MinimalPdfWriter.writeTextPages(outFile, pages)
        }
        outFile
    }

    suspend fun savePaperScanAsPdfAndImage(
        bitmap: Bitmap,
        fileId: String,
    ): File = withContext(Dispatchers.IO) {
        val imageFile = File(formsDir, "$fileId.png")
        FileOutputStream(imageFile).use { stream -> bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream) }
        val pdfFile = File(formsDir, "$fileId.pdf")
        val ok =
            MinimalPdfWriter.writeAndroidPdf(pdfFile) { pdfDoc ->
                val targetW = LETTER_WIDTH_PT
                val targetH =
                    ((bitmap.height.toFloat() / bitmap.width.coerceAtLeast(1)) * targetW)
                        .toInt()
                        .coerceIn(420, 1100)
                val info = PdfDocument.PageInfo.Builder(targetW, targetH, 1).create()
                val pdfPage = pdfDoc.startPage(info)
                pdfPage.canvas.drawColor(Color.WHITE)
                pdfPage.canvas.drawBitmap(bitmap, null, Rect(0, 0, targetW, targetH), null)
                pdfDoc.finishPage(pdfPage)
            }
        if (!ok) {
            MinimalPdfWriter.writeTextPages(pdfFile, listOf(listOf("Scanned Paper Form: $fileId")))
        }
        pdfFile
    }

    suspend fun importExternalPdf(
        uri: Uri,
        fileId: String,
        displayName: String,
    ): ImportedPdfInfo = withContext(Dispatchers.IO) {
        val outFile = File(formsDir, "$fileId.pdf")
        runCatching {
            PdfFileIO.copyStreamWithLimit(context, uri, outFile, MAX_PDF_IMPORT_BYTES)
            require(outFile.length() > 0L && PdfFileIO.hasPdfMagicHeader(outFile)) {
                "Selected file is not a valid PDF document."
            }
            val count = PdfFileIO.inspectPageCountStrict(outFile)
            ImportedPdfInfo(
                title = displayName.ifBlank { "Imported Form" },
                localPath = outFile.absolutePath,
                pageCount = count,
            )
        }.onFailure {
            runCatching { outFile.delete() }
        }.getOrThrow()
    }

    suspend fun extractAcroFormHints(document: FormDocument): List<AcroFormFieldHint> = withContext(Dispatchers.IO) {
        val file = File(document.localPath)
        if (!file.exists() || !file.extension.equals("pdf", ignoreCase = true)) {
            emptyList()
        } else if (file.length() > MAX_ACROFORM_SCAN_BYTES) {
            emptyList()
        } else {
            runCatching { AcroFormParser.parseWidgets(file.readBytes()) }.getOrDefault(emptyList())
        }
    }

    suspend fun renderPageBitmap(
        document: FormDocument,
        pageIndex: Int,
        targetWidthPx: Int = 920,
    ): Bitmap = withContext(Dispatchers.IO) {
        renderPageBitmapSync(document, pageIndex, targetWidthPx, formsDir)
    }

    suspend fun exportFlattenedPdf(
        document: FormDocument,
        annotations: List<FormAnnotation>,
        signatures: List<SavedSignature>,
        stamps: List<CompanyStamp>,
        includeAuditFooter: Boolean,
    ): ExportedPdfResult = withContext(Dispatchers.IO) {
        val safeName = document.title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(40).ifBlank { "inkform" }
        val outFile = File(exportsDir, "${safeName}_signed_${System.currentTimeMillis()}.pdf")
        val seed = "${document.id}:${annotations.size}:${System.currentTimeMillis()}".toByteArray()
        val preliminaryDigest = AuditDigest.sha256Hex(seed)
        val timestampIso = DateTimeFormatter.ISO_INSTANT.format(Instant.now().atOffset(ZoneOffset.UTC))
        val footer =
            if (includeAuditFooter) AuditDigest.formatAuditFooter(preliminaryDigest, timestampIso) else null
        val input =
            ExportWriteInput(
                outFile = outFile,
                document = document,
                annotationsByPage = annotations.groupBy { it.pageIndex },
                signatures = signatures.associateBy { it.id },
                stamps = stamps.associateBy { it.id },
                auditFooter = footer,
            )
        val ok = writeFlattenedViaAndroidPdf(input, formsDir)
        if (!ok) {
            val pages =
                (0 until document.pageCount.coerceAtLeast(1)).map { pageIdx ->
                    val header = listOf("${document.title} - Page ${pageIdx + 1}")
                    val notes = input.annotationsByPage[pageIdx].orEmpty().map { "${it.type.name}: ${it.text}" }
                    header + notes + listOfNotNull(footer)
                }
            MinimalPdfWriter.writeTextPages(outFile, pages)
        }
        val sha256 =
            if (outFile.exists() && outFile.length() > 0L) {
                AuditDigest.sha256File(outFile)
            } else {
                preliminaryDigest
            }
        ExportedPdfResult(
            file = outFile,
            sha256Hex = sha256,
            pageCount = document.pageCount.coerceAtLeast(1),
        )
    }

    companion object {
        internal const val LETTER_WIDTH_PT = 612
        internal const val LETTER_HEIGHT_PT = 792
        private const val MAX_PDF_IMPORT_BYTES = 64L * 1024L * 1024L
        private const val MAX_ACROFORM_SCAN_BYTES = 12L * 1024L * 1024L
    }
}

private fun writeFlattenedViaAndroidPdf(
    input: ExportWriteInput,
    formsDir: File,
): Boolean {
    val totalPages = input.document.pageCount.coerceAtLeast(1)
    return MinimalPdfWriter.writeAndroidPdf(input.outFile) { pdfDoc ->
        for (pageIdx in 0 until totalPages) {
            val baseBitmap = renderPageBitmapSync(input.document, pageIdx, targetWidthPx = 1020, formsDir = formsDir)
            try {
                drawSingleExportPage(pdfDoc, baseBitmap, pageIdx, input)
            } finally {
                baseBitmap.recycle()
            }
        }
    }
}

private fun drawSingleExportPage(
    pdfDoc: PdfDocument,
    baseBitmap: Bitmap,
    pageIdx: Int,
    input: ExportWriteInput,
) {
    val pageW = PdfDocumentManager.LETTER_WIDTH_PT
    val pageH =
        ((baseBitmap.height.toFloat() / baseBitmap.width.coerceAtLeast(1)) * pageW)
            .toInt()
            .coerceIn(520, 1100)
    val info = PdfDocument.PageInfo.Builder(pageW, pageH, pageIdx + 1).create()
    val page = pdfDoc.startPage(info)
    page.canvas.drawColor(Color.WHITE)
    page.canvas.drawBitmap(baseBitmap, null, Rect(0, 0, pageW, pageH), null)
    PdfAnnotationRenderer.drawAnnotationsOnPage(
        ctx =
        AnnotationPageContext(
            canvas = page.canvas,
            pageW = pageW.toFloat(),
            pageH = pageH.toFloat(),
            signaturesById = input.signatures,
            stampsById = input.stamps,
        ),
        annotations = input.annotationsByPage[pageIdx].orEmpty(),
    )
    input.auditFooter?.let {
        PdfAnnotationRenderer.drawAuditFooter(page.canvas, it, pageW.toFloat(), pageH.toFloat())
    }
    pdfDoc.finishPage(page)
}

private fun renderPageBitmapSync(
    document: FormDocument,
    pageIndex: Int,
    targetWidthPx: Int,
    formsDir: File,
): Bitmap {
    val scanImageFile = File(formsDir, "${document.id}.png")
    if (document.sourceType == FormSourceType.CAMERA_SCAN && scanImageFile.exists()) {
        val decoded = BitmapFactory.decodeFile(scanImageFile.absolutePath)
        if (decoded != null) return decoded
    }
    return if (document.demoFormId != null) {
        renderDemoOrPdfPage(document, pageIndex, targetWidthPx)
    } else {
        tryRenderPdfRendererPage(File(document.localPath), pageIndex, targetWidthPx)
            ?: PdfBitmapFallback.createBlankFallbackBitmap(targetWidthPx)
    }
}

private fun renderDemoOrPdfPage(
    document: FormDocument,
    pageIndex: Int,
    targetWidthPx: Int,
): Bitmap {
    val template = document.demoFormId?.let { DemoFormCatalog.findById(it) }
    val demoPage = template?.pages?.firstOrNull { it.pageIndex == pageIndex }
    val renderedFromPdf = tryRenderPdfRendererPage(File(document.localPath), pageIndex, targetWidthPx)
    val usablePdf = renderedFromPdf?.takeIf { !PdfBitmapFallback.isUniformBlankBitmap(it) }
    if (usablePdf != null) {
        return usablePdf
    }
    renderedFromPdf?.recycle()
    return if (template == null || demoPage == null) {
        PdfBitmapFallback.createBlankFallbackBitmap(targetWidthPx)
    } else {
        val ratio = PdfDocumentManager.LETTER_HEIGHT_PT.toFloat() / PdfDocumentManager.LETTER_WIDTH_PT
        val bitmapH = (targetWidthPx * ratio).toInt().coerceAtLeast(640)
        val bmp = Bitmap.createBitmap(targetWidthPx, bitmapH, Bitmap.Config.ARGB_8888)
        PdfDemoPageDrawer.drawDemoFormPage(
            canvas = Canvas(bmp),
            template = template,
            page = demoPage,
            pageBounds = RectF(0f, 0f, targetWidthPx.toFloat(), bitmapH.toFloat()),
        )
        bmp
    }
}

private fun tryRenderPdfRendererPage(
    file: File,
    pageIndex: Int,
    targetWidthPx: Int,
): Bitmap? {
    if (!file.exists()) return null
    return runCatching {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val count = renderer.pageCount
                if (count <= 0) {
                    null
                } else {
                    renderer.openPage(pageIndex.coerceIn(0, count - 1)).use { page ->
                        val ratio = page.height.toFloat() / page.width.coerceAtLeast(1)
                        val outW = targetWidthPx.coerceIn(320, 1440)
                        val outH = (outW * ratio).toInt().coerceIn(320, 2000)
                        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        }
    }.getOrNull()
}
