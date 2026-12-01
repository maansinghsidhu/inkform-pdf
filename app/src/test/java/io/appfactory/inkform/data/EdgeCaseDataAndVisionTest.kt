package io.appfactory.inkform.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import io.appfactory.inkform.AppContainer
import io.appfactory.inkform.data.InkFormMappers.toDomain
import io.appfactory.inkform.data.InkFormMappers.toEntity
import io.appfactory.inkform.data.crypto.ProfileCryptoEngine
import io.appfactory.inkform.data.db.IdentityProfileEntity
import io.appfactory.inkform.data.db.InkFormDatabase
import io.appfactory.inkform.data.vision.FormGeometryDetector
import io.appfactory.inkform.data.vision.PaperFormImageProcessor
import io.appfactory.inkform.domain.demo.DemoFormCatalog
import io.appfactory.inkform.domain.model.FieldAnnotationType
import io.appfactory.inkform.domain.model.FormAnnotation
import io.appfactory.inkform.domain.model.FormStatus
import io.appfactory.inkform.domain.model.GeometryKind
import io.appfactory.inkform.domain.model.PaperCleanupMode
import io.appfactory.inkform.domain.model.ProfileCategory
import io.appfactory.inkform.domain.security.AuditDigest
import io.appfactory.inkform.platform.AppTier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import kotlin.math.max

@RunWith(RobolectricTestRunner::class)
class EdgeCaseDataAndVisionTest {
    private lateinit var context: Context
    private lateinit var container: AppContainer
    private val trackedBitmaps = mutableListOf<Bitmap>()
    private val tempFiles = mutableListOf<File>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        container = AppContainer(context, inMemoryDb = true)
        runBlocking {
            container.entitlementRepository.setPreviewTier(AppTier.FREE)
            container.accountAuthRepository.signOut()
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            container.entitlementRepository.setPreviewTier(AppTier.FREE)
            container.accountAuthRepository.signOut()
        }
        container.close()
        trackedBitmaps.forEach { bmp ->
            if (!bmp.isRecycled) bmp.recycle()
        }
        trackedBitmaps.clear()
        tempFiles.forEach { file ->
            runCatching { file.delete() }
        }
        tempFiles.clear()
    }

    private fun trackBitmap(bitmap: Bitmap): Bitmap {
        trackedBitmaps += bitmap
        return bitmap
    }

    private fun trackTempFile(
        prefix: String,
        suffix: String,
    ): File = File.createTempFile(prefix, suffix, context.cacheDir).also { tempFiles += it }

    @Test
    fun paperFormImageProcessor_cleanPaperScan_supportsAllThreeModes() = runBlocking {
        val source = trackBitmap(Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888))
        source.eraseColor(Color.rgb(210, 200, 185))
        for (x in 20 until 100) {
            source.setPixel(x, 60, Color.rgb(30, 35, 45))
        }

        val vellum = trackBitmap(PaperFormImageProcessor.cleanPaperScan(source, PaperCleanupMode.VELLUM_CLEAN))
        val highContrast =
            trackBitmap(PaperFormImageProcessor.cleanPaperScan(source, PaperCleanupMode.HIGH_CONTRAST_INK))
        val original = trackBitmap(PaperFormImageProcessor.cleanPaperScan(source, PaperCleanupMode.ORIGINAL_COLOR))

        assertEquals(120, vellum.width)
        assertEquals(120, vellum.height)
        val vellumBg = vellum.getPixel(10, 10)
        assertTrue(Color.red(vellumBg) >= 247)
        assertTrue(Color.green(vellumBg) >= 244)
        assertTrue(Color.blue(vellumBg) >= 236)

        val bwBg = highContrast.getPixel(10, 10)
        assertEquals(Color.red(bwBg), Color.green(bwBg))
        assertEquals(Color.green(bwBg), Color.blue(bwBg))
        val bwInk = highContrast.getPixel(60, 60)
        assertEquals(Color.red(bwInk), Color.green(bwInk))
        assertTrue(Color.red(bwInk) < Color.red(bwBg))

        val origBg = original.getPixel(10, 10)
        assertEquals(Color.rgb(210, 200, 185), origBg)
    }

    @Test
    fun paperFormImageProcessor_cleanPaperScan_downscalesOversizedAndPreservesTinyAndUniform() = runBlocking {
        val oversized = trackBitmap(Bitmap.createBitmap(2000, 1600, Bitmap.Config.ARGB_8888))
        oversized.eraseColor(Color.WHITE)
        val downscaled =
            trackBitmap(PaperFormImageProcessor.cleanPaperScan(oversized, PaperCleanupMode.ORIGINAL_COLOR))
        assertTrue(max(downscaled.width, downscaled.height) <= 1440)
        assertEquals(1440, downscaled.width)
        assertEquals(1152, downscaled.height)

        val tiny = trackBitmap(Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888))
        tiny.eraseColor(Color.rgb(240, 240, 240))
        val tinyCleaned = trackBitmap(PaperFormImageProcessor.cleanPaperScan(tiny, PaperCleanupMode.VELLUM_CLEAN))
        assertEquals(32, tinyCleaned.width)
        assertEquals(32, tinyCleaned.height)

        val uniformWhite = trackBitmap(Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888))
        uniformWhite.eraseColor(Color.WHITE)
        val uniformResult =
            trackBitmap(PaperFormImageProcessor.cleanPaperScan(uniformWhite, PaperCleanupMode.HIGH_CONTRAST_INK))
        assertEquals(160, uniformResult.width)
        assertEquals(160, uniformResult.height)
    }

    @Test
    fun formGeometryDetector_detectBlankFields_handlesTinyAndSyntheticCandidates() {
        val tiny = trackBitmap(Bitmap.createBitmap(15, 15, Bitmap.Config.ARGB_8888))
        tiny.eraseColor(Color.WHITE)
        assertTrue(FormGeometryDetector.detectBlankFields(tiny, pageIndex = 0).isEmpty())

        val page = trackBitmap(Bitmap.createBitmap(480, 640, Bitmap.Config.ARGB_8888))
        page.eraseColor(Color.WHITE)

        // Draw upper horizontal underline (width 180px) -> UNDERLINE
        for (x in 60 until 240) {
            page.setPixel(x, 180, Color.BLACK)
            page.setPixel(x, 181, Color.BLACK)
        }
        // Draw lower horizontal signature line (width 180px, bottomNorm >= 0.68) -> SIGNATURE_LINE
        for (x in 60 until 240) {
            page.setPixel(x, 500, Color.BLACK)
            page.setPixel(x, 501, Color.BLACK)
        }
        // Draw 18x18 hollow checkbox aligned with detector 3px grid (x = 58, y = 300)
        val boxLeft = 58
        val boxTop = 300
        val boxSize = 18
        for (dy in 0 until boxSize) {
            for (dx in 0 until boxSize) {
                val isBorder = dx < 3 || dx >= boxSize - 3 || dy < 3 || dy >= boxSize - 3
                if (isBorder) {
                    page.setPixel(boxLeft + dx, boxTop + dy, Color.BLACK)
                }
            }
        }

        val candidates = FormGeometryDetector.detectBlankFields(page, pageIndex = 2)
        assertTrue(candidates.all { it.pageIndex == 2 })
        assertTrue(candidates.any { it.kind == GeometryKind.UNDERLINE })
        assertTrue(candidates.any { it.kind == GeometryKind.SIGNATURE_LINE })
        assertTrue(candidates.any { it.kind == GeometryKind.CHECKBOX })
    }

    @Test
    fun profileCryptoEngine_andInkFormMappers_handleCorruptTruncatedAndLegacyPayloads() {
        val crypto = ProfileCryptoEngine(context)

        val corruptOutcome = crypto.decryptResult("KS1:!!!invalid")
        assertTrue(corruptOutcome.isFailure)

        val truncatedOutcome = crypto.decryptResult("SW1:AA==")
        assertTrue(truncatedOutcome.isFailure)

        val legacyPlaintext = "Legacy Plaintext Name"
        val legacyOutcome = crypto.decryptResult(legacyPlaintext)
        assertTrue(legacyOutcome.isSuccess)
        assertEquals(legacyPlaintext, legacyOutcome.getOrThrow())

        val corruptedEntity =
            IdentityProfileEntity(
                id = "profile_corrupt",
                label = "Fallback Label",
                category = ProfileCategory.PERSONAL.name,
                encryptedPayload = "KS1:!!!invalid",
                isDefault = false,
                updatedAtMs = 1234L,
            )
        val domain = corruptedEntity.toDomain(crypto)
        assertTrue(domain.decryptionError)
        assertEquals("Fallback Label", domain.fullName)
        assertEquals("KS1:!!!invalid", domain.preservedEncryptedPayload)

        val roundTrippedEntity = domain.toEntity(crypto)
        assertEquals("KS1:!!!invalid", roundTrippedEntity.encryptedPayload)
    }

    @Test
    fun pdfDocumentManager_importExternalPdf_validatesInputAndComputesSha256() = runBlocking {
        val pdfManager = container.pdfManager

        val emptyFile = trackTempFile("empty_", ".pdf")
        val emptyFailure =
            runCatching {
                pdfManager.importExternalPdf(Uri.fromFile(emptyFile), "empty_doc", "Empty")
            }
        assertTrue(emptyFailure.isFailure)

        val nonPdfFile = trackTempFile("not_pdf_", ".bin").apply {
            writeText("NOT A PDF DOCUMENT HEADER")
        }
        val magicFailure =
            runCatching {
                pdfManager.importExternalPdf(Uri.fromFile(nonPdfFile), "bad_magic", "Bad")
            }
        assertTrue(magicFailure.isFailure)

        val validPdfBytes =
            """
            %PDF-1.4
            1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj
            2 0 obj << /Type /Pages /Kids [3 0 R 4 0 R] /Count 2 >> endobj
            3 0 obj << /Type /Page /Parent 2 0 R >> endobj
            4 0 obj << /Type /Page /Parent 2 0 R >> endobj
            %%EOF
            """.trimIndent().toByteArray(Charsets.ISO_8859_1)
        val validFile = trackTempFile("valid_two_page_", ".pdf").apply {
            writeBytes(validPdfBytes)
        }

        val imported = pdfManager.importExternalPdf(Uri.fromFile(validFile), "valid_2p", "Two Page Form")
        val importedFile = File(imported.localPath).also { tempFiles += it }

        assertEquals(2, imported.pageCount)
        assertEquals("Two Page Form", imported.title)
        assertTrue(importedFile.exists())
        assertEquals(
            AuditDigest.sha256Hex(importedFile.readBytes()),
            AuditDigest.sha256File(importedFile),
        )
    }

    @Test
    fun inkFormRepository_statusMachine_andPacketServiceDeleteDocument() = runBlocking {
        val repo = container.repository
        val packetService = container.packetService
        val template = DemoFormCatalog.allTemplates.first()

        val doc = repo.openOrCreateDemoForm(template)
        tempFiles += File(doc.localPath)
        assertEquals(FormStatus.DRAFT, doc.status)

        val textAnnotation =
            FormAnnotation(
                id = "ann_text_1",
                documentId = doc.id,
                pageIndex = 0,
                type = FieldAnnotationType.TEXT,
                xNorm = 0.2f,
                yNorm = 0.3f,
                text = "Ada Lovelace",
            )
        repo.upsertAnnotation(textAnnotation)
        assertEquals(FormStatus.FILLED, repo.observeDocument(doc.id).first()?.status)

        val sigAnnotation =
            FormAnnotation(
                id = "ann_sig_1",
                documentId = doc.id,
                pageIndex = 0,
                type = FieldAnnotationType.SIGNATURE,
                xNorm = 0.2f,
                yNorm = 0.7f,
                signatureId = "sig_default",
            )
        repo.upsertAnnotation(sigAnnotation)
        assertEquals(FormStatus.SIGNED, repo.observeDocument(doc.id).first()?.status)

        repo.deleteAnnotation(doc.id, sigAnnotation.id)
        assertEquals(FormStatus.FILLED, repo.observeDocument(doc.id).first()?.status)

        repo.deleteAnnotation(doc.id, textAnnotation.id)
        assertEquals(FormStatus.DRAFT, repo.observeDocument(doc.id).first()?.status)

        val currentDoc = repo.observeDocument(doc.id).first()!!
        val exported = packetService.exportFlattenedPdf(currentDoc, includeAuditFooter = true)
        tempFiles += exported.file
        assertTrue(File(currentDoc.localPath).exists())
        assertTrue(exported.file.exists())

        packetService.deleteDocument(doc.id)
        assertFalse(File(currentDoc.localPath).exists())
        assertFalse(exported.file.exists())
        assertNull(repo.observeDocument(doc.id).first())
        assertTrue(repo.observeAnnotations(doc.id).first().isEmpty())
    }

    @Test
    fun inkFormDatabase_migration1To2_prunesOrphansAndEnforcesCascadeDelete() {
        val dbFile = trackTempFile("migration_1_2_", ".db")
        createV1MigrationHelper(dbFile).use { openHelper ->
            val db = openHelper.writableDatabase
            seedV1MigrationRows(db)

            InkFormDatabase.MIGRATION_1_2.migrate(db)

            val survivingIds = mutableListOf<String>()
            db.query("SELECT `id` FROM `form_annotations`").use { cursor ->
                while (cursor.moveToNext()) {
                    survivingIds += cursor.getString(0)
                }
            }
            assertEquals(listOf("ann_valid"), survivingIds)

            db.execSQL("PRAGMA foreign_keys=ON")
            db.execSQL("DELETE FROM `form_documents` WHERE `id` = 'doc_1'")

            db.query("SELECT COUNT(*) FROM `form_annotations`").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0, cursor.getInt(0))
            }
        }
    }

    private fun createV1MigrationHelper(dbFile: File): SupportSQLiteOpenHelper {
        val callback =
            object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `form_documents` (
                            `id` TEXT NOT NULL, `title` TEXT NOT NULL, `sourceType` TEXT NOT NULL,
                            `localPath` TEXT NOT NULL, `pageCount` INTEGER NOT NULL, `status` TEXT NOT NULL,
                            `demoFormId` TEXT, `packetId` TEXT, `auditSha256` TEXT,
                            `lastExportPath` TEXT, `signedAtMs` INTEGER,
                            `createdAtMs` INTEGER NOT NULL, `updatedAtMs` INTEGER NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `form_annotations` (
                            `id` TEXT NOT NULL, `documentId` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL,
                            `type` TEXT NOT NULL, `xNorm` REAL NOT NULL, `yNorm` REAL NOT NULL,
                            `widthNorm` REAL NOT NULL, `heightNorm` REAL NOT NULL, `text` TEXT NOT NULL,
                            `inkColorHex` INTEGER NOT NULL, `fontSizeSp` REAL NOT NULL,
                            `signatureId` TEXT, `stampId` TEXT, `isAutoDetected` INTEGER NOT NULL,
                            `semanticFieldKey` TEXT, `confidence` REAL NOT NULL, `createdAtMs` INTEGER NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_form_annotations_documentId` " +
                            "ON `form_annotations` (`documentId`)",
                    )
                }

                override fun onUpgrade(
                    db: SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int,
                ) = Unit
            }
        val config =
            SupportSQLiteOpenHelper.Configuration
                .builder(context)
                .name(dbFile.absolutePath)
                .callback(callback)
                .build()
        return FrameworkSQLiteOpenHelperFactory().create(config)
    }

    private fun seedV1MigrationRows(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            INSERT INTO `form_documents` (
                `id`, `title`, `sourceType`, `localPath`, `pageCount`, `status`,
                `demoFormId`, `packetId`, `auditSha256`, `lastExportPath`,
                `signedAtMs`, `createdAtMs`, `updatedAtMs`
            ) VALUES (
                'doc_1', 'Lease', 'DEMO_FORM', '/tmp/doc_1.pdf', 1, 'DRAFT',
                NULL, NULL, NULL, NULL, NULL, 100, 100
            )
            """.trimIndent(),
        )
        insertV1Annotation(db, id = "ann_valid", documentId = "doc_1", text = "Valid")
        insertV1Annotation(db, id = "ann_orphan", documentId = "missing_doc", text = "Orphan")
    }

    private fun insertV1Annotation(
        db: SupportSQLiteDatabase,
        id: String,
        documentId: String,
        text: String,
    ) {
        db.execSQL(
            """
            INSERT INTO `form_annotations` (
                `id`, `documentId`, `pageIndex`, `type`, `xNorm`, `yNorm`,
                `widthNorm`, `heightNorm`, `text`, `inkColorHex`, `fontSizeSp`,
                `signatureId`, `stampId`, `isAutoDetected`, `semanticFieldKey`,
                `confidence`, `createdAtMs`
            ) VALUES (
                '$id', '$documentId', 0, 'TEXT', 0.1, 0.2, 0.3, 0.05,
                '$text', 0, 12.0, NULL, NULL, 0, NULL, 1.0, 100
            )
            """.trimIndent(),
        )
    }
}
