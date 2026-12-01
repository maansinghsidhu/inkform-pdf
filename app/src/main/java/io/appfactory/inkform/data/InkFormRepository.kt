package io.appfactory.inkform.data

import android.graphics.Bitmap
import android.net.Uri
import androidx.room.withTransaction
import io.appfactory.inkform.data.InkFormMappers.toDomain
import io.appfactory.inkform.data.InkFormMappers.toEntity
import io.appfactory.inkform.data.db.InkFormDatabase
import io.appfactory.inkform.data.pdf.PdfDocumentManager
import io.appfactory.inkform.data.prefs.InkFormPreferences
import io.appfactory.inkform.data.vision.FormGeometryDetector
import io.appfactory.inkform.data.vision.PaperFormImageProcessor
import io.appfactory.inkform.domain.demo.DemoFormTemplate
import io.appfactory.inkform.domain.model.DetectedFormField
import io.appfactory.inkform.domain.model.FieldAnnotationType
import io.appfactory.inkform.domain.model.FormAnnotation
import io.appfactory.inkform.domain.model.FormDocument
import io.appfactory.inkform.domain.model.FormSourceType
import io.appfactory.inkform.domain.model.FormStatus
import io.appfactory.inkform.domain.model.IdentityProfile
import io.appfactory.inkform.domain.model.PaperCleanupMode
import io.appfactory.inkform.domain.vision.FieldDetectionRequest
import io.appfactory.inkform.domain.vision.FormFieldDetectionEngine
import io.appfactory.inkform.platform.FormOcrEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

data class BatchPacketRequest(
    val packetTitle: String,
    val templates: List<DemoFormTemplate>,
    val profile: IdentityProfile,
    val todayFormatted: String,
    val defaultInkHex: Long,
    val activeSignatureId: String?,
)

class InkFormRepository(
    private val database: InkFormDatabase,
    private val pdfManager: PdfDocumentManager,
    private val ocrEngine: FormOcrEngine,
    private val preferences: InkFormPreferences,
) {
    private val documentDao = database.formDocumentDao()
    private val annotationDao = database.formAnnotationDao()

    val documentsFlow: Flow<List<FormDocument>> =
        documentDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeDocument(docId: String): Flow<FormDocument?> = documentDao.observeById(docId).map { it?.toDomain() }

    fun observeAnnotations(docId: String): Flow<List<FormAnnotation>> {
        val entities = annotationDao.observeForDocument(docId)
        return entities.map { list -> list.map { it.toDomain() } }
    }

    suspend fun openOrCreateDemoForm(
        template: DemoFormTemplate,
        packetId: String? = null,
    ): FormDocument = withContext(Dispatchers.IO) {
        val id = "doc_${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        val file = pdfManager.createDemoPdf(template, id)
        val doc =
            FormDocument(
                id = id,
                title = template.title,
                sourceType = FormSourceType.DEMO_FORM,
                localPath = file.absolutePath,
                pageCount = template.pages.size,
                status = FormStatus.DRAFT,
                demoFormId = template.id,
                packetId = packetId,
                createdAtMs = now,
                updatedAtMs = now,
            )
        documentDao.upsert(doc.toEntity())
        preferences.setLastOpenedDocumentId(doc.id)
        doc
    }

    suspend fun importPdfDocument(
        uri: Uri,
        displayName: String,
    ): FormDocument = withContext(Dispatchers.IO) {
        val id = "pdf_${UUID.randomUUID()}"
        val info = pdfManager.importExternalPdf(uri, id, displayName)
        val now = System.currentTimeMillis()
        val doc =
            FormDocument(
                id = id,
                title = info.title,
                sourceType = FormSourceType.PDF,
                localPath = info.localPath,
                pageCount = info.pageCount,
                status = FormStatus.DRAFT,
                createdAtMs = now,
                updatedAtMs = now,
            )
        documentDao.upsert(doc.toEntity())
        preferences.setLastOpenedDocumentId(doc.id)
        doc
    }

    suspend fun saveScannedPaperForm(
        rawBitmap: Bitmap,
        title: String,
        cleanupMode: PaperCleanupMode,
        alreadyCleaned: Boolean = false,
    ): FormDocument = withContext(Dispatchers.IO) {
        val cleaned =
            if (alreadyCleaned) rawBitmap else PaperFormImageProcessor.cleanPaperScan(rawBitmap, cleanupMode)
        val id = "scan_${UUID.randomUUID()}"
        val pdfFile = pdfManager.savePaperScanAsPdfAndImage(cleaned, id)
        if (cleaned !== rawBitmap) cleaned.recycle()
        val now = System.currentTimeMillis()
        val doc =
            FormDocument(
                id = id,
                title = title.ifBlank { "Scanned Paper Form" },
                sourceType = FormSourceType.CAMERA_SCAN,
                localPath = pdfFile.absolutePath,
                pageCount = 1,
                status = FormStatus.DRAFT,
                createdAtMs = now,
                updatedAtMs = now,
            )
        documentDao.upsert(doc.toEntity())
        preferences.setLastOpenedDocumentId(doc.id)
        doc
    }

    suspend fun renderPageBitmap(
        document: FormDocument,
        pageIndex: Int,
        targetWidthPx: Int = 920,
    ): Bitmap = pdfManager.renderPageBitmap(document, pageIndex, targetWidthPx)

    suspend fun detectFieldsOnPage(
        document: FormDocument,
        pageIndex: Int,
        profile: IdentityProfile,
        todayFormatted: String,
        confidenceThreshold: Float = 0.60f,
    ): Pair<String, List<DetectedFormField>> = withContext(Dispatchers.Default) {
        val pageBitmap = pdfManager.renderPageBitmap(document, pageIndex, targetWidthPx = 920)
        val ocr = ocrEngine.recognizeFormPage(pageBitmap, pageIndex, document.demoFormId)
        val geometry = FormGeometryDetector.detectBlankFields(pageBitmap, pageIndex)
        val acroHints = pdfManager.extractAcroFormHints(document)
        pageBitmap.recycle()
        val detected =
            FormFieldDetectionEngine.detectFields(
                FieldDetectionRequest(
                    pageIndex = pageIndex,
                    ocrObservation = ocr,
                    geometricCandidates = geometry,
                    acroFormHints = acroHints,
                    profile = profile,
                    todayDateFormatted = todayFormatted,
                    demoFormId = document.demoFormId,
                    confidenceThreshold = confidenceThreshold,
                ),
            )
        ocr.engineName to detected
    }

    suspend fun applyDetectedFields(
        document: FormDocument,
        fields: List<DetectedFormField>,
        defaultInkHex: Long,
        activeSignatureId: String?,
        replacePriorAutoFilled: Boolean = true,
    ): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val newAnnotations =
            fields
                .filter { it.selectedForApply }
                .mapNotNull { field ->
                    DetectedFieldAnnotationMapper.buildAnnotation(
                        documentId = document.id,
                        field = field,
                        defaultInkHex = defaultInkHex,
                        activeSignatureId = activeSignatureId,
                        nowMs = now,
                    )
                }
        database.withTransaction {
            if (replacePriorAutoFilled) {
                annotationDao.deleteAutoDetectedForDocument(document.id)
            }
            annotationDao.upsertAll(newAnnotations.map { it.toEntity() })
            val hasSig = newAnnotations.any { it.type == FieldAnnotationType.SIGNATURE }
            val nextStatus =
                when {
                    hasSig -> FormStatus.SIGNED
                    newAnnotations.isNotEmpty() -> FormStatus.FILLED
                    else -> document.status
                }
            documentDao.upsert(
                document.copy(
                    status = nextStatus,
                    signedAtMs = if (hasSig) now else document.signedAtMs,
                    updatedAtMs = now,
                ).toEntity(),
            )
        }
        newAnnotations.size
    }

    suspend fun upsertAnnotation(annotation: FormAnnotation) {
        withContext(Dispatchers.IO) {
            database.withTransaction {
                annotationDao.upsert(annotation.toEntity())
                val doc = documentDao.getById(annotation.documentId)?.toDomain() ?: return@withTransaction
                val isSig =
                    annotation.type == FieldAnnotationType.SIGNATURE ||
                        annotation.type == FieldAnnotationType.STAMP
                val now = System.currentTimeMillis()
                val nextStatus = if (isSig || doc.status == FormStatus.SIGNED) FormStatus.SIGNED else FormStatus.FILLED
                documentDao.upsert(
                    doc.copy(
                        status = nextStatus,
                        signedAtMs = if (isSig) now else doc.signedAtMs,
                        updatedAtMs = now,
                    ).toEntity(),
                )
            }
        }
    }

    suspend fun deleteAnnotation(
        docId: String,
        annotationId: String,
    ) {
        withContext(Dispatchers.IO) {
            database.withTransaction {
                annotationDao.deleteById(annotationId)
                val doc = documentDao.getById(docId)?.toDomain() ?: return@withTransaction
                val remaining = annotationDao.getForDocument(docId).map { it.toDomain() }
                val nextStatus =
                    when {
                        remaining.any {
                            it.type == FieldAnnotationType.SIGNATURE || it.type == FieldAnnotationType.STAMP
                        } -> FormStatus.SIGNED
                        remaining.isNotEmpty() -> FormStatus.FILLED
                        else -> FormStatus.DRAFT
                    }
                documentDao.upsert(doc.copy(status = nextStatus, updatedAtMs = System.currentTimeMillis()).toEntity())
            }
        }
    }
}
