package io.appfactory.inkform.ui

import io.appfactory.inkform.domain.model.FieldAnnotationType
import io.appfactory.inkform.domain.model.FormAnnotation
import java.util.UUID

internal data class TapAnnotationRequest(
    val docId: String,
    val page: Int,
    val tool: EditorTool,
    val xNorm: Float,
    val yNorm: Float,
    val vaultState: VaultUiState,
    val settingsState: SettingsUiState,
)

internal object EditorAnnotationBuilder {
    fun buildFromTap(request: TapAnnotationRequest): FormAnnotation? {
        val inkHex = request.settingsState.settings.defaultInkColorHex
        val vaultState = request.vaultState
        val spec =
            when (request.tool) {
                EditorTool.TEXT -> null
                EditorTool.CHECKMARK -> Spec(FieldAnnotationType.CHECKMARK, 0.042f, 0.034f, "✓", inkHex)
                EditorTool.CROSS -> Spec(FieldAnnotationType.CROSS, 0.042f, 0.034f, "✕", inkHex)
                EditorTool.DATE ->
                    Spec(
                        FieldAnnotationType.DATE,
                        0.24f,
                        0.04f,
                        request.settingsState.dateFormatPreset.formatToday(),
                        inkHex,
                    )
                EditorTool.SIGNATURE -> {
                    val sig = vaultState.activeSignature
                    Spec(
                        FieldAnnotationType.SIGNATURE,
                        0.34f,
                        0.075f,
                        vaultState.activeProfile?.fullName ?: "Signature",
                        sig?.inkColorHex ?: inkHex,
                        signatureId = sig?.id,
                    )
                }
                EditorTool.INITIALS -> {
                    val initSig = vaultState.activeInitials
                    Spec(
                        FieldAnnotationType.INITIALS,
                        0.14f,
                        0.055f,
                        deriveInitials(vaultState.activeProfile?.fullName),
                        initSig?.inkColorHex ?: inkHex,
                        signatureId = initSig?.id,
                    )
                }
                EditorTool.STAMP -> {
                    val stamp = vaultState.activeStamp
                    Spec(
                        FieldAnnotationType.STAMP,
                        0.32f,
                        0.085f,
                        stamp?.title ?: "VERIFIED",
                        stamp?.inkColorHex ?: inkHex,
                        stampId = stamp?.id,
                    )
                }
            }
        return spec?.let {
            FormAnnotation(
                id = "ann_${UUID.randomUUID()}",
                documentId = request.docId,
                pageIndex = request.page,
                type = it.type,
                xNorm = request.xNorm,
                yNorm = request.yNorm,
                widthNorm = it.widthNorm,
                heightNorm = it.heightNorm,
                text = it.text,
                inkColorHex = it.inkColorHex,
                signatureId = it.signatureId,
                stampId = it.stampId,
                createdAtMs = System.currentTimeMillis(),
            )
        }
    }

    fun buildTextAnnotation(
        docId: String,
        pending: PendingTextPlacement,
        text: String,
        inkColorHex: Long,
        fontSizeSp: Float,
    ): FormAnnotation = pending.existingAnnotation?.copy(
        text = text,
        inkColorHex = inkColorHex,
        fontSizeSp = fontSizeSp,
    ) ?: FormAnnotation(
        id = "ann_${UUID.randomUUID()}",
        documentId = docId,
        pageIndex = pending.pageIndex,
        type = FieldAnnotationType.TEXT,
        xNorm = pending.xNorm,
        yNorm = pending.yNorm,
        widthNorm = 0.38f,
        heightNorm = 0.044f,
        text = text,
        inkColorHex = inkColorHex,
        fontSizeSp = fontSizeSp,
        createdAtMs = System.currentTimeMillis(),
    )

    private fun deriveInitials(fullName: String?): String = fullName
        ?.split(" ")
        ?.filter { it.isNotBlank() }
        ?.take(2)
        ?.joinToString("") { it.first().uppercase() }
        ?.ifBlank { "EV" } ?: "EV"

    private data class Spec(
        val type: FieldAnnotationType,
        val widthNorm: Float,
        val heightNorm: Float,
        val text: String,
        val inkColorHex: Long,
        val signatureId: String? = null,
        val stampId: String? = null,
    )
}
