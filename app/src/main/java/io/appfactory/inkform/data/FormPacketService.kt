package io.appfactory.inkform.data

import androidx.room.withTransaction
import io.appfactory.inkform.data.InkFormMappers.toDomain
import io.appfactory.inkform.data.InkFormMappers.toEntity
import io.appfactory.inkform.data.db.InkFormDatabase
import io.appfactory.inkform.data.pdf.ExportedPdfResult
import io.appfactory.inkform.data.pdf.PdfDocumentManager
import io.appfactory.inkform.domain.model.BatchPacketResult
import io.appfactory.inkform.domain.model.FormDocument
import io.appfactory.inkform.domain.model.FormStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Handles PDF flattening/export with SHA-256 sealing, multi-document Pro Batch Packet Auto-Fill,
 * and document lifecycle cleanup.
 */
class FormPacketService(
    private val database: InkFormDatabase,
    private val repository: InkFormRepository,
    private val pdfManager: PdfDocumentManager,
) {
    private val documentDao = database.formDocumentDao()
    private val annotationDao = database.formAnnotationDao()
    private val signatureDao = database.savedSignatureDao()
    private val stampDao = database.companyStampDao()

    suspend fun exportFlattenedPdf(
        document: FormDocument,
        includeAuditFooter: Boolean,
    ): ExportedPdfResult = withContext(Dispatchers.IO) {
        val annotations = annotationDao.getForDocument(document.id).map { it.toDomain() }
        val signatures = signatureDao.getAll().map { it.toDomain() }
        val stamps = stampDao.getAll().map { it.toDomain() }
        val result =
            pdfManager.exportFlattenedPdf(
                document = document,
                annotations = annotations,
                signatures = signatures,
                stamps = stamps,
                includeAuditFooter = includeAuditFooter,
            )
        val now = System.currentTimeMillis()
        documentDao.upsert(
            document.copy(
                status = FormStatus.SIGNED,
                auditSha256 = result.sha256Hex,
                lastExportPath = result.file.absolutePath,
                signedAtMs = document.signedAtMs ?: now,
                updatedAtMs = now,
            ).toEntity(),
        )
        result
    }

    suspend fun runBatchPacketAutoFill(request: BatchPacketRequest): BatchPacketResult = withContext(Dispatchers.IO) {
        val packetId = "packet_${UUID.randomUUID()}"
        var totalApplied = 0
        val digests = mutableListOf<String>()
        val sigs = signatureDao.getAll().map { it.toDomain() }
        val stamps = stampDao.getAll().map { it.toDomain() }
        val resolvedSigId = request.activeSignatureId ?: sigs.firstOrNull()?.id

        for (template in request.templates) {
            val doc = repository.openOrCreateDemoForm(template, packetId = packetId)
            for (page in template.pages) {
                val (_, detected) =
                    repository.detectFieldsOnPage(doc, page.pageIndex, request.profile, request.todayFormatted)
                totalApplied +=
                    repository.applyDetectedFields(
                        document = doc,
                        fields = detected,
                        defaultInkHex = request.defaultInkHex,
                        activeSignatureId = resolvedSigId,
                        replacePriorAutoFilled = false,
                    )
            }
            val latestDoc = documentDao.getById(doc.id)?.toDomain() ?: doc
            val docAnnotations = annotationDao.getForDocument(doc.id).map { it.toDomain() }
            val exported =
                pdfManager.exportFlattenedPdf(
                    document = latestDoc,
                    annotations = docAnnotations,
                    signatures = sigs,
                    stamps = stamps,
                    includeAuditFooter = true,
                )
            digests += exported.sha256Hex
            documentDao.upsert(
                latestDoc.copy(
                    status = FormStatus.SIGNED,
                    auditSha256 = exported.sha256Hex,
                    lastExportPath = exported.file.absolutePath,
                    signedAtMs = System.currentTimeMillis(),
                    updatedAtMs = System.currentTimeMillis(),
                ).toEntity(),
            )
        }
        BatchPacketResult(
            packetName = request.packetTitle,
            documentsUpdated = request.templates.size,
            totalFieldsApplied = totalApplied,
            auditDigests = digests,
        )
    }

    suspend fun deleteDocument(docId: String) {
        withContext(Dispatchers.IO) {
            val doc =
                database.withTransaction {
                    val found = documentDao.getById(docId)
                    annotationDao.deleteForDocument(docId)
                    documentDao.deleteById(docId)
                    found
                }
            if (doc != null) {
                val localFile = File(doc.localPath)
                runCatching { localFile.delete() }
                localFile.parentFile?.let { dir -> runCatching { File(dir, "${doc.id}.png").delete() } }
                doc.lastExportPath?.let { path -> runCatching { File(path).delete() } }
            }
        }
    }

    suspend fun getMostRecentDocumentId(): String? = withContext(Dispatchers.IO) {
        documentDao.getMostRecent()?.id
    }
}
