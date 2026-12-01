package io.appfactory.inkform.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

enum class FormSourceType {
    PDF,
    CAMERA_SCAN,
    DEMO_FORM,
}

enum class FormStatus {
    DRAFT,
    FILLED,
    SIGNED,
}

enum class FieldAnnotationType {
    TEXT,
    CHECKMARK,
    CROSS,
    DATE,
    SIGNATURE,
    INITIALS,
    STAMP,
}

enum class InkColorPreset(
    val displayName: String,
    val argbHex: Long,
) {
    PRUSSIAN_BLUE("Prussian Ink", 0xFF1D3557),
    ARCHIVAL_BLACK("Archival Black", 0xFF161B22),
    CRIMSON_SEAL("Crimson Seal", 0xFF8B1E24),
    BRASS_NIB("Brass Nib", 0xFFB5832A),
    VERDIGRIS("Verdigris Green", 0xFF2B5B4E),
}

enum class ProfileCategory(
    val displayLabel: String,
) {
    PERSONAL("Personal"),
    BUSINESS("Business"),
    FAMILY("Family Member"),
}

enum class ProfileFieldKey(
    val displayLabel: String,
) {
    FULL_NAME("Full Name"),
    FIRST_NAME("First Name"),
    LAST_NAME("Last Name"),
    EMAIL("Email"),
    PHONE("Phone"),
    DATE_OF_BIRTH("Date of Birth"),
    STREET_ADDRESS("Street Address"),
    CITY("City"),
    STATE_REGION("State / Region"),
    POSTAL_CODE("ZIP / Postal"),
    CITY_STATE_ZIP("City, State ZIP"),
    COUNTRY("Country"),
    COMPANY("Company"),
    JOB_TITLE("Job Title"),
    TAX_OR_ID_REF("ID / Tax Ref"),
    TODAY_DATE("Today's Date"),
    SIGNATURE("Signature"),
    INITIALS("Initials"),
    CHECK_YES("Yes Checkbox"),
    CHECK_NO("No Checkbox"),
    AGREE_CHECK("Agreement Checkbox"),
}

enum class OfficialStampStyle(
    val displayName: String,
) {
    COMPANY_SEAL("Company Seal"),
    APPROVED_VERIFIED("Approved & Signed"),
    CONFIDENTIAL("Confidential"),
    AUDIT_CHECKSUM("Verified Checksum"),
}

enum class GeometryKind {
    UNDERLINE,
    BOX,
    CHECKBOX,
    SIGNATURE_LINE,
    ACROFORM_WIDGET,
}

enum class PaperCleanupMode(
    val displayName: String,
) {
    VELLUM_CLEAN("Vellum Clean"),
    HIGH_CONTRAST_INK("High-Contrast B&W"),
    ORIGINAL_COLOR("Original"),
}

@Serializable
data class StrokePoint(
    val xNorm: Float,
    val yNorm: Float,
    val pressure: Float = 0.5f,
)

@Serializable
data class SignatureStroke(
    val points: List<StrokePoint>,
)

@Serializable
data class IdentityProfile(
    val id: String,
    val label: String,
    val category: ProfileCategory,
    val fullName: String,
    val email: String = "",
    val phone: String = "",
    val dateOfBirth: String = "",
    val streetAddress: String = "",
    val city: String = "",
    val stateRegion: String = "",
    val postalCode: String = "",
    val country: String = "",
    val company: String = "",
    val jobTitle: String = "",
    val taxOrIdRef: String = "",
    val isDefault: Boolean = false,
    val updatedAtMs: Long = 0L,
    @Transient val decryptionError: Boolean = false,
    @Transient val preservedEncryptedPayload: String? = null,
)

@Serializable
data class SavedSignature(
    val id: String,
    val label: String,
    val isInitials: Boolean = false,
    val inkColorHex: Long = InkColorPreset.PRUSSIAN_BLUE.argbHex,
    val strokeWidthDp: Float = 2.8f,
    val strokes: List<SignatureStroke>,
    val createdAtMs: Long = 0L,
)

@Serializable
data class CompanyStamp(
    val id: String,
    val title: String,
    val subtitle: String,
    val style: OfficialStampStyle,
    val inkColorHex: Long = InkColorPreset.BRASS_NIB.argbHex,
    val createdAtMs: Long = 0L,
)

@Serializable
data class FormDocument(
    val id: String,
    val title: String,
    val sourceType: FormSourceType,
    val localPath: String,
    val pageCount: Int,
    val status: FormStatus = FormStatus.DRAFT,
    val demoFormId: String? = null,
    val packetId: String? = null,
    val auditSha256: String? = null,
    val lastExportPath: String? = null,
    val signedAtMs: Long? = null,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
)

@Serializable
data class FormAnnotation(
    val id: String,
    val documentId: String,
    val pageIndex: Int,
    val type: FieldAnnotationType,
    val xNorm: Float,
    val yNorm: Float,
    val widthNorm: Float = 0.28f,
    val heightNorm: Float = 0.055f,
    val text: String = "",
    val inkColorHex: Long = InkColorPreset.PRUSSIAN_BLUE.argbHex,
    val fontSizeSp: Float = 13f,
    val signatureId: String? = null,
    val stampId: String? = null,
    val isAutoDetected: Boolean = false,
    val semanticFieldKey: ProfileFieldKey? = null,
    val confidence: Float = 1f,
    val createdAtMs: Long = 0L,
)

@Serializable
data class DetectedFormField(
    val id: String,
    val pageIndex: Int,
    val leftNorm: Float,
    val topNorm: Float,
    val rightNorm: Float,
    val bottomNorm: Float,
    val labelText: String,
    val semanticKey: ProfileFieldKey,
    val geometryKind: GeometryKind,
    val suggestedValue: String,
    val confidence: Float,
    val selectedForApply: Boolean = true,
)

@Serializable
data class OcrTextBox(
    val text: String,
    val leftNorm: Float,
    val topNorm: Float,
    val rightNorm: Float,
    val bottomNorm: Float,
    val confidence: Float = 0.9f,
)

@Serializable
data class OcrPageObservation(
    val pageIndex: Int,
    val engineName: String,
    val rawText: String,
    val boxes: List<OcrTextBox>,
    val confidence: Float,
)

@Serializable
data class GeometricBlankCandidate(
    val pageIndex: Int,
    val leftNorm: Float,
    val topNorm: Float,
    val rightNorm: Float,
    val bottomNorm: Float,
    val kind: GeometryKind,
    val confidence: Float = 0.85f,
)

@Serializable
data class AcroFormFieldHint(
    val pageIndex: Int,
    val fieldName: String,
    val fieldType: String,
    val leftNorm: Float,
    val topNorm: Float,
    val rightNorm: Float,
    val bottomNorm: Float,
)

@Serializable
data class BatchPacketResult(
    val packetName: String,
    val documentsUpdated: Int,
    val totalFieldsApplied: Int,
    val auditDigests: List<String>,
)
