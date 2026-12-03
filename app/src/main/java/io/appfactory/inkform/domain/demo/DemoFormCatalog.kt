package io.appfactory.inkform.domain.demo

import androidx.annotation.StringRes
import io.appfactory.inkform.R
import io.appfactory.inkform.domain.model.GeometricBlankCandidate
import io.appfactory.inkform.domain.model.GeometryKind
import io.appfactory.inkform.domain.model.OcrPageObservation
import io.appfactory.inkform.domain.model.OcrTextBox
import io.appfactory.inkform.domain.model.ProfileFieldKey
import kotlinx.serialization.Serializable

@Serializable
enum class DemoElementKind {
    HEADER,
    SUBHEADER,
    PARAGRAPH,
    TEXT_LINE,
    BOX_FIELD,
    CHECKBOX,
    SIGNATURE_LINE,
}

@Serializable
data class DemoFormElement(
    val kind: DemoElementKind,
    val label: String,
    val leftNorm: Float,
    val topNorm: Float,
    val rightNorm: Float,
    val bottomNorm: Float,
    val semanticKey: ProfileFieldKey? = null,
)

@Serializable
data class DemoFormPage(
    val pageIndex: Int,
    val elements: List<DemoFormElement>,
)

@Serializable
data class DemoFormTemplate(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val pages: List<DemoFormPage>,
) {
    @get:StringRes
    val titleRes: Int
        get() =
            when (id) {
                "lease_addendum" -> R.string.demo_lease_title
                "medical_consent" -> R.string.demo_medical_title
                "contractor_w9" -> R.string.demo_w9_title
                else -> R.string.demo_lease_title
            }

    @get:StringRes
    val categoryRes: Int
        get() =
            when (id) {
                "lease_addendum" -> R.string.demo_lease_category
                "medical_consent" -> R.string.demo_medical_category
                "contractor_w9" -> R.string.demo_w9_category
                else -> R.string.demo_lease_category
            }

    @get:StringRes
    val descriptionRes: Int
        get() =
            when (id) {
                "lease_addendum" -> R.string.demo_lease_desc
                "medical_consent" -> R.string.demo_medical_desc
                "contractor_w9" -> R.string.demo_w9_desc
                else -> R.string.demo_lease_desc
            }
}

object DemoFormCatalog {
    val allTemplates: List<DemoFormTemplate> =
        listOf(
            DemoFormTemplates.leaseAddendum(),
            DemoFormTemplates.medicalConsent(),
            DemoFormTemplates.contractorW9(),
        )

    fun findById(id: String): DemoFormTemplate? = allTemplates.firstOrNull { it.id == id }

    fun toOcrObservation(page: DemoFormPage): OcrPageObservation {
        val boxes =
            page.elements.map { element ->
                OcrTextBox(
                    text = element.label,
                    leftNorm = element.leftNorm,
                    topNorm = element.topNorm,
                    rightNorm = element.rightNorm,
                    bottomNorm = element.bottomNorm,
                    confidence = 0.96f,
                )
            }
        return OcrPageObservation(
            pageIndex = page.pageIndex,
            engineName = "DemoTemplateCatalog",
            rawText = page.elements.joinToString(separator = "\n") { it.label },
            boxes = boxes,
            confidence = 0.96f,
        )
    }

    fun toGeometricCandidates(page: DemoFormPage): List<GeometricBlankCandidate> = page.elements.mapNotNull { element ->
        val geometryKind =
            when (element.kind) {
                DemoElementKind.TEXT_LINE -> GeometryKind.UNDERLINE
                DemoElementKind.BOX_FIELD -> GeometryKind.BOX
                DemoElementKind.CHECKBOX -> GeometryKind.CHECKBOX
                DemoElementKind.SIGNATURE_LINE -> GeometryKind.SIGNATURE_LINE
                DemoElementKind.HEADER,
                DemoElementKind.SUBHEADER,
                DemoElementKind.PARAGRAPH,
                -> null
            }
        geometryKind?.let { kind ->
            GeometricBlankCandidate(
                pageIndex = page.pageIndex,
                leftNorm = element.leftNorm,
                topNorm = element.topNorm,
                rightNorm = element.rightNorm,
                bottomNorm = element.bottomNorm,
                kind = kind,
                confidence = 0.95f,
            )
        }
    }
}
