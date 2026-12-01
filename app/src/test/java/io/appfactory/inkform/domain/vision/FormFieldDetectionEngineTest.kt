package io.appfactory.inkform.domain.vision

import io.appfactory.inkform.domain.demo.DemoFormCatalog
import io.appfactory.inkform.domain.model.AcroFormFieldHint
import io.appfactory.inkform.domain.model.GeometricBlankCandidate
import io.appfactory.inkform.domain.model.GeometryKind
import io.appfactory.inkform.domain.model.IdentityProfile
import io.appfactory.inkform.domain.model.OcrPageObservation
import io.appfactory.inkform.domain.model.OcrTextBox
import io.appfactory.inkform.domain.model.ProfileCategory
import io.appfactory.inkform.domain.model.ProfileFieldKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormFieldDetectionEngineTest {
    private val sampleProfile =
        IdentityProfile(
            id = "test_profile",
            label = "Personal",
            category = ProfileCategory.PERSONAL,
            fullName = "Elena Vance",
            email = "elena.vance@example.org",
            phone = "(503) 555-0148",
            dateOfBirth = "04/18/1991",
            streetAddress = "742 Cedar Ridge Ln, Apt 4B",
            city = "Portland",
            stateRegion = "OR",
            postalCode = "97205",
            country = "United States",
            company = "Vance Architecture Studio",
            jobTitle = "Senior Architect",
            taxOrIdRef = "EIN 93-0482910",
            isDefault = true,
        )

    @Test
    fun matchLabel_recognizesExpectedFieldLabels_andRejectsNoise() {
        assertEquals(ProfileFieldKey.FULL_NAME, FieldLabelCatalog.matchLabel("Applicant Full Name")?.first)
        assertEquals(ProfileFieldKey.DATE_OF_BIRTH, FieldLabelCatalog.matchLabel("D.O.B.")?.first)
        assertEquals(ProfileFieldKey.STREET_ADDRESS, FieldLabelCatalog.matchLabel("Street Address")?.first)
        assertEquals(ProfileFieldKey.POSTAL_CODE, FieldLabelCatalog.matchLabel("ZIP Code")?.first)
        assertEquals(ProfileFieldKey.SIGNATURE, FieldLabelCatalog.matchLabel("Authorized Signature")?.first)
        assertEquals(ProfileFieldKey.CHECK_YES, FieldLabelCatalog.matchLabel("[ ] Agree Yes")?.first)
        assertEquals(ProfileFieldKey.COMPANY, FieldLabelCatalog.matchLabel("Employer")?.first)
        assertEquals(ProfileFieldKey.TAX_OR_ID_REF, FieldLabelCatalog.matchLabel("EIN / TIN")?.first)

        assertNull(FieldLabelCatalog.matchLabel(""))
        assertNull(FieldLabelCatalog.matchLabel("   "))
        assertNull(FieldLabelCatalog.matchLabel("12345"))
    }

    @Test
    fun resolveProfileValue_derivesCompositeAndCheckFields() {
        val today = "11/29/2026"
        assertEquals(
            "Elena",
            FieldLabelCatalog.resolveProfileValue(ProfileFieldKey.FIRST_NAME, sampleProfile, today),
        )
        assertEquals(
            "Vance",
            FieldLabelCatalog.resolveProfileValue(ProfileFieldKey.LAST_NAME, sampleProfile, today),
        )
        assertEquals(
            "Portland, OR 97205",
            FieldLabelCatalog.resolveProfileValue(ProfileFieldKey.CITY_STATE_ZIP, sampleProfile, today),
        )
        assertEquals(
            "EV",
            FieldLabelCatalog.resolveProfileValue(ProfileFieldKey.INITIALS, sampleProfile, today),
        )
        assertEquals(
            "✓",
            FieldLabelCatalog.resolveProfileValue(ProfileFieldKey.CHECK_YES, sampleProfile, today),
        )
        assertEquals(
            "",
            FieldLabelCatalog.resolveProfileValue(ProfileFieldKey.CHECK_NO, sampleProfile, today),
        )
        assertEquals(
            today,
            FieldLabelCatalog.resolveProfileValue(ProfileFieldKey.TODAY_DATE, sampleProfile, today),
        )
    }

    @Test
    fun detectFields_fusesAcroFormOcrGeometryAndDemoWithoutDuplicates() {
        val template = DemoFormCatalog.findById("lease_addendum")
        assertNotNull(template)
        val demoPage = template!!.pages.first()
        val demoOcr = DemoFormCatalog.toOcrObservation(demoPage)
        val demoGeom = DemoFormCatalog.toGeometricCandidates(demoPage)

        val fields =
            FormFieldDetectionEngine.detectFields(
                FieldDetectionRequest(
                    pageIndex = 0,
                    ocrObservation =
                    OcrPageObservation(
                        pageIndex = 0,
                        engineName = "TestFusion",
                        rawText = demoOcr.rawText,
                        boxes = demoOcr.boxes + extraOcrBoxes(),
                        confidence = 0.95f,
                    ),
                    geometricCandidates = demoGeom + extraGeometricCandidates(),
                    acroFormHints = extraAcroHints(),
                    profile = sampleProfile,
                    todayDateFormatted = "11/29/2026",
                    demoFormId = template.id,
                ),
            )

        assertTrue(fields.any { it.semanticKey == ProfileFieldKey.FULL_NAME })
        assertTrue(
            fields.any {
                it.semanticKey == ProfileFieldKey.COMPANY &&
                    it.suggestedValue == sampleProfile.company
            },
        )
        assertTrue(
            fields.any {
                it.semanticKey == ProfileFieldKey.TAX_OR_ID_REF &&
                    it.geometryKind == GeometryKind.ACROFORM_WIDGET &&
                    it.suggestedValue == sampleProfile.taxOrIdRef
            },
        )
        assertEquals(1, fields.count { it.semanticKey == ProfileFieldKey.FULL_NAME })
        assertEquals(1, fields.count { it.semanticKey == ProfileFieldKey.COMPANY })
        assertEquals(1, fields.count { it.semanticKey == ProfileFieldKey.SIGNATURE })
    }

    @Test
    fun detectFields_selectsHorizontallyCloserLabelAboveUnderline() {
        val underline =
            GeometricBlankCandidate(
                pageIndex = 0,
                leftNorm = 0.45f,
                topNorm = 0.45f,
                rightNorm = 0.85f,
                bottomNorm = 0.49f,
                kind = GeometryKind.UNDERLINE,
                confidence = 0.96f,
            )
        val fartherLabel =
            OcrTextBox(
                text = "Email Address",
                leftNorm = 0.65f,
                topNorm = 0.40f,
                rightNorm = 0.84f,
                bottomNorm = 0.425f,
                confidence = 0.95f,
            )
        val closerLabel =
            OcrTextBox(
                text = "Phone Number",
                leftNorm = 0.46f,
                topNorm = 0.40f,
                rightNorm = 0.62f,
                bottomNorm = 0.425f,
                confidence = 0.95f,
            )

        val fields =
            FormFieldDetectionEngine.detectFields(
                FieldDetectionRequest(
                    pageIndex = 0,
                    ocrObservation =
                    OcrPageObservation(
                        pageIndex = 0,
                        engineName = "TestVision",
                        rawText = "Email Address Phone Number",
                        boxes = listOf(fartherLabel, closerLabel),
                        confidence = 0.95f,
                    ),
                    geometricCandidates = listOf(underline),
                    acroFormHints = emptyList(),
                    profile = sampleProfile,
                    todayDateFormatted = "11/29/2026",
                ),
            )

        val matchedUnderline = fields.first { it.id == "geom_0_0" }
        assertEquals(ProfileFieldKey.PHONE, matchedUnderline.semanticKey)
        assertEquals("Phone Number", matchedUnderline.labelText)
        assertEquals(sampleProfile.phone, matchedUnderline.suggestedValue)
    }

    @Test
    fun detectFields_preservesSideBySideSameTypeFieldsSeparatedHorizontally() {
        val leftSig =
            AcroFormFieldHint(
                pageIndex = 0,
                fieldName = "Applicant Signature",
                fieldType = "Sig",
                leftNorm = 0.08f,
                topNorm = 0.72f,
                rightNorm = 0.42f,
                bottomNorm = 0.78f,
            )
        val rightSig =
            AcroFormFieldHint(
                pageIndex = 0,
                fieldName = "Authorized Signature",
                fieldType = "Sig",
                leftNorm = 0.54f,
                topNorm = 0.72f,
                rightNorm = 0.88f,
                bottomNorm = 0.78f,
            )

        val fields =
            FormFieldDetectionEngine.detectFields(
                FieldDetectionRequest(
                    pageIndex = 0,
                    ocrObservation =
                    OcrPageObservation(
                        pageIndex = 0,
                        engineName = "TestVision",
                        rawText = "",
                        boxes = emptyList(),
                        confidence = 0.95f,
                    ),
                    geometricCandidates = emptyList(),
                    acroFormHints = listOf(leftSig, rightSig),
                    profile = sampleProfile,
                    todayDateFormatted = "11/29/2026",
                ),
            )

        assertEquals(2, fields.size)
        assertEquals(2, fields.count { it.semanticKey == ProfileFieldKey.SIGNATURE })
        assertEquals("Applicant Signature", fields[0].labelText)
        assertEquals("Authorized Signature", fields[1].labelText)
        assertTrue(fields[1].leftNorm - fields[0].leftNorm >= 0.15f)
    }

    private fun extraOcrBoxes(): List<OcrTextBox> = listOf(
        OcrTextBox(
            text = "Employer",
            leftNorm = 0.08f,
            topNorm = 0.80f,
            rightNorm = 0.28f,
            bottomNorm = 0.83f,
            confidence = 0.94f,
        ),
        OcrTextBox(
            text = "12345",
            leftNorm = 0.10f,
            topNorm = 0.90f,
            rightNorm = 0.20f,
            bottomNorm = 0.93f,
            confidence = 0.99f,
        ),
    )

    private fun extraGeometricCandidates(): List<GeometricBlankCandidate> = listOf(
        GeometricBlankCandidate(
            pageIndex = 0,
            leftNorm = 0.30f,
            topNorm = 0.798f,
            rightNorm = 0.88f,
            bottomNorm = 0.835f,
            kind = GeometryKind.UNDERLINE,
            confidence = 0.91f,
        ),
    )

    private fun extraAcroHints(): List<AcroFormFieldHint> = listOf(
        AcroFormFieldHint(
            pageIndex = 0,
            fieldName = "Tenant Name",
            fieldType = "Tx",
            leftNorm = 0.08f,
            topNorm = 0.200f,
            rightNorm = 0.92f,
            bottomNorm = 0.245f,
        ),
        AcroFormFieldHint(
            pageIndex = 0,
            fieldName = "EIN / TIN",
            fieldType = "Tx",
            leftNorm = 0.08f,
            topNorm = 0.860f,
            rightNorm = 0.50f,
            bottomNorm = 0.895f,
        ),
    )
}
