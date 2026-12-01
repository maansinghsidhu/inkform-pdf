package io.appfactory.inkform.domain.pdf

import io.appfactory.inkform.domain.model.SignatureStroke
import io.appfactory.inkform.domain.model.StrokePoint
import io.appfactory.inkform.domain.security.AuditDigest
import io.appfactory.inkform.domain.signature.BezierSignatureSmoother
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class AcroFormAndSignatureTest {
    @Test
    fun parseWidgets_handlesEmptyAndMalformedBytes() {
        assertTrue(AcroFormParser.parseWidgets(ByteArray(0)).isEmpty())
        val malformed = "not a pdf %garbage /Widget /Rect [bad]".toByteArray(StandardCharsets.ISO_8859_1)
        assertTrue(AcroFormParser.parseWidgets(malformed).isEmpty())
    }

    @Test
    fun parseWidgets_extractsTextSigAndButtonWithTopLeftNormalizedCoords() {
        val pdfText =
            """
            %PDF-1.4
            1 0 obj
            << /Type /Page /MediaBox [0 0 612 792] >>
            endobj
            2 0 obj
            << /Type /Annot /Subtype /Widget /FT /Tx /T (Full Name) /Rect [72 680 320 704] >>
            endobj
            3 0 obj
            << /Type /Annot /Subtype /Widget /FT /Sig /T (Applicant Signature) /Rect [72 120 340 168] >>
            endobj
            4 0 obj
            << /Type /Annot /Subtype /Widget /FT /Btn /T (Agree Yes) /Rect [72 300 96 324] >>
            endobj
            """.trimIndent()

        val widgets = AcroFormParser.parseWidgets(pdfText.toByteArray(StandardCharsets.ISO_8859_1))
        assertEquals(3, widgets.size)

        val textField = widgets[0]
        assertEquals("Full Name", textField.fieldName)
        assertEquals("Tx", textField.fieldType)
        assertEquals(72f / 612f, textField.leftNorm, 0.0001f)
        assertEquals(320f / 612f, textField.rightNorm, 0.0001f)
        assertEquals(1f - (704f / 792f), textField.topNorm, 0.0001f)
        assertEquals(1f - (680f / 792f), textField.bottomNorm, 0.0001f)

        val sigField = widgets[1]
        assertEquals("Applicant Signature", sigField.fieldName)
        assertEquals("Sig", sigField.fieldType)
        assertTrue(sigField.topNorm > textField.bottomNorm)

        val btnField = widgets[2]
        assertEquals("Agree Yes", btnField.fieldName)
        assertEquals("Btn", btnField.fieldType)
    }

    @Test
    fun parseWidgets_resolvesMultiPageWidgetsViaAnnotsAndParentRefs_preservingSameNamedFields() {
        val pdfText =
            """
            %PDF-1.4
            1 0 obj
            << /Type /Pages /Kids [10 0 R 20 0 R] /Count 2 >>
            endobj
            10 0 obj
            << /Type /Page /Parent 1 0 R /MediaBox [0 0 612 792] /Annots [30 0 R] >>
            endobj
            20 0 obj
            << /Type /Page /Parent 1 0 R /MediaBox [0 0 595 842] /Annots [40 0 R] >>
            endobj
            30 0 obj
            << /Type /Annot /Subtype /Widget /FT /Sig /T (Signature) /Rect [72 100 300 150] >>
            endobj
            40 0 obj
            << /Type /Annot /Subtype /Widget /FT /Sig /T (Signature) /Rect [72 100 300 150] >>
            endobj
            41 0 obj
            << /Type /Annot /Subtype /Widget /FT /Tx /T (Secondary Notes) /P 20 0 R /Rect [50 400 295 430] >>
            endobj
            42 0 obj
            << /Type /Annot /Subtype /Widget /FT /Tx /T (Page Zero Header) /P 10 0 R /Rect [72 700 280 724] >>
            endobj
            """.trimIndent()

        val widgets = AcroFormParser.parseWidgets(pdfText.toByteArray(StandardCharsets.ISO_8859_1))
        assertEquals(4, widgets.size)

        val signatures = widgets.filter { it.fieldName == "Signature" }
        assertEquals(2, signatures.size)
        assertEquals(0, signatures[0].pageIndex)
        assertEquals(1, signatures[1].pageIndex)
        assertEquals(72f / 612f, signatures[0].leftNorm, 0.0001f)
        assertEquals(72f / 595f, signatures[1].leftNorm, 0.0001f)
        assertEquals(1f - (150f / 842f), signatures[1].topNorm, 0.0001f)

        val secondaryNotes = widgets.first { it.fieldName == "Secondary Notes" }
        assertEquals(1, secondaryNotes.pageIndex)

        val pageZeroHeader = widgets.first { it.fieldName == "Page Zero Header" }
        assertEquals(0, pageZeroHeader.pageIndex)
    }

    @Test
    fun parseWidgets_fallsBackToSequentialPageOrder_whenAnnotsAndParentRefsOmitted() {
        val pdfText =
            """
            %PDF-1.4
            1 0 obj
            << /Type /Page /MediaBox [0 0 612 792] >>
            endobj
            2 0 obj
            << /Type /Annot /Subtype /Widget /FT /Sig /T (Signature) /Rect [72 120 340 168] >>
            endobj
            3 0 obj
            << /Type /Page /MediaBox [0 0 612 792] >>
            endobj
            4 0 obj
            << /Type /Annot /Subtype /Widget /FT /Sig /T (Signature) /Rect [72 120 340 168] >>
            endobj
            """.trimIndent()

        val widgets = AcroFormParser.parseWidgets(pdfText.toByteArray(StandardCharsets.ISO_8859_1))
        assertEquals(2, widgets.size)
        assertEquals(0, widgets[0].pageIndex)
        assertEquals(1, widgets[1].pageIndex)
        assertEquals("Signature", widgets[0].fieldName)
        assertEquals("Signature", widgets[1].fieldName)
    }

    @Test
    fun parseWidgets_inheritsParentNameAndType_andOffsetsNonZeroMediaBoxOrigin() {
        val pdfText =
            """
            %PDF-1.4
            1 0 obj
            << /Type /Page /MediaBox [20 30 612 792] /Annots [6 0 R] >>
            endobj
            5 0 obj
            << /FT /Tx /T (Tenant Email) /Kids [6 0 R] >>
            endobj
            6 0 obj
            << /Type /Annot /Subtype /Widget /Parent 5 0 R /Rect [79.2 106.2 316 182.4] >>
            endobj
            """.trimIndent()

        val widgets = AcroFormParser.parseWidgets(pdfText.toByteArray(StandardCharsets.ISO_8859_1))
        assertEquals(1, widgets.size)

        val inherited = widgets.first()
        assertEquals(0, inherited.pageIndex)
        assertEquals("Tenant Email", inherited.fieldName)
        assertEquals("Tx", inherited.fieldType)
        assertEquals(0.1f, inherited.leftNorm, 0.0001f)
        assertEquals(0.5f, inherited.rightNorm, 0.0001f)
        assertEquals(0.8f, inherited.topNorm, 0.0001f)
        assertEquals(0.9f, inherited.bottomNorm, 0.0001f)
    }

    @Test
    fun bezierSignatureSmoother_handlesEmptySingleAndMultiPointStrokesWithVelocityTaper() {
        val emptySegments =
            BezierSignatureSmoother.buildSegments(
                stroke = SignatureStroke(emptyList()),
                widthPx = 400f,
                heightPx = 120f,
                baseStrokePx = 4f,
            )
        assertTrue(emptySegments.isEmpty())

        val singleSegments =
            BezierSignatureSmoother.buildSegments(
                stroke = SignatureStroke(listOf(StrokePoint(0.25f, 0.5f, 0.6f))),
                widthPx = 400f,
                heightPx = 120f,
                baseStrokePx = 4f,
            )
        assertEquals(1, singleSegments.size)
        assertEquals(100f, singleSegments[0].startX, 0.01f)
        assertEquals(4.4f, singleSegments[0].strokeWidthPx, 0.01f)

        val multiStroke =
            SignatureStroke(
                points =
                listOf(
                    StrokePoint(0.10f, 0.50f, 0.5f),
                    StrokePoint(0.11f, 0.50f, 0.5f), // slow segment (4 px)
                    StrokePoint(0.55f, 0.50f, 0.5f), // fast flick (176 px)
                    StrokePoint(0.60f, 0.55f, 0.5f),
                ),
            )
        val multiSegments =
            BezierSignatureSmoother.buildSegments(
                stroke = multiStroke,
                widthPx = 400f,
                heightPx = 120f,
                baseStrokePx = 4f,
            )
        assertEquals(4, multiSegments.size)
        assertTrue(multiSegments[0].strokeWidthPx > multiSegments[1].strokeWidthPx)

        val densePoints =
            listOf(
                StrokePoint(0.0f, 0.0f),
                StrokePoint(0.001f, 0.001f),
                StrokePoint(0.002f, 0.001f),
                StrokePoint(0.050f, 0.020f),
                StrokePoint(0.051f, 0.021f),
                StrokePoint(0.100f, 0.040f),
            )
        val thinned = BezierSignatureSmoother.normalizeStroke(densePoints, minSamplesDist = 0.004f)
        assertEquals(3, thinned.size)
        assertEquals(densePoints.first(), thinned.first())
        assertEquals(densePoints.last(), thinned.last())
    }

    @Test
    fun auditDigest_computesExpectedSha256AndShortFingerprint() {
        val digest = AuditDigest.sha256Hex("inkform".toByteArray(StandardCharsets.UTF_8))
        assertEquals(64, digest.length)
        assertEquals("1582f95be1170a85ccb5bcba4d15487926cf07862e57423b7d7426be767339ea", digest)
        assertEquals("1582F95B…7339EA", AuditDigest.shortFingerprint(digest))
        assertEquals("ABC123", AuditDigest.shortFingerprint(" abc123 "))
    }
}
