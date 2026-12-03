package io.appfactory.inkform.domain.model

import androidx.annotation.StringRes
import io.appfactory.inkform.R
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

enum class FormSourceType {
    PDF,
    CAMERA_SCAN,
    DEMO_FORM,
    ;

    @get:StringRes
    val displayLabelRes: Int
        get() =
            when (this) {
                PDF -> R.string.source_type_pdf
                CAMERA_SCAN -> R.string.source_type_camera
                DEMO_FORM -> R.string.source_type_demo
            }
}

enum class FormStatus {
    DRAFT,
    FILLED,
    SIGNED,
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                SIGNED -> R.string.status_signed
                FILLED -> R.string.status_filled
                DRAFT -> R.string.status_draft
            }
}

enum class FieldAnnotationType {
    TEXT,
    CHECKMARK,
    CROSS,
    DATE,
    SIGNATURE,
    INITIALS,
    STAMP,
    ;

    @get:StringRes
    val displayLabelRes: Int
        get() =
            when (this) {
                TEXT -> R.string.ann_type_text
                CHECKMARK -> R.string.ann_type_checkmark
                CROSS -> R.string.ann_type_cross
                DATE -> R.string.ann_type_date
                SIGNATURE -> R.string.ann_type_signature
                INITIALS -> R.string.ann_type_initials
                STAMP -> R.string.ann_type_stamp
            }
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
    ;

    @get:StringRes
    val displayNameRes: Int
        get() =
            when (this) {
                PRUSSIAN_BLUE -> R.string.ink_prussian_blue
                ARCHIVAL_BLACK -> R.string.ink_archival_black
                CRIMSON_SEAL -> R.string.ink_crimson_seal
                BRASS_NIB -> R.string.ink_brass_nib
                VERDIGRIS -> R.string.ink_verdigris
            }
}

enum class ProfileCategory(
    val displayLabel: String,
) {
    PERSONAL("Personal"),
    BUSINESS("Business"),
    FAMILY("Family Member"),
    ;

    @get:StringRes
    val displayLabelRes: Int
        get() =
            when (this) {
                PERSONAL -> R.string.profile_cat_personal
                BUSINESS -> R.string.profile_cat_business
                FAMILY -> R.string.profile_cat_family
            }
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
    ;

    @get:StringRes
    val displayLabelRes: Int
        get() =
            when (this) {
                FULL_NAME -> R.string.field_key_full_name
                FIRST_NAME -> R.string.field_key_first_name
                LAST_NAME -> R.string.field_key_last_name
                EMAIL -> R.string.field_key_email
                PHONE -> R.string.field_key_phone
                DATE_OF_BIRTH -> R.string.field_key_dob
                STREET_ADDRESS -> R.string.field_key_street_address
                CITY -> R.string.field_key_city
                STATE_REGION -> R.string.field_key_state_region
                POSTAL_CODE -> R.string.field_key_postal_code
                CITY_STATE_ZIP -> R.string.field_key_city_state_zip
                COUNTRY -> R.string.field_key_country
                COMPANY -> R.string.field_key_company
                JOB_TITLE -> R.string.field_key_job_title
                TAX_OR_ID_REF -> R.string.field_key_tax_id
                TODAY_DATE -> R.string.field_key_today_date
                SIGNATURE -> R.string.field_key_signature
                INITIALS -> R.string.field_key_initials
                CHECK_YES -> R.string.field_key_check_yes
                CHECK_NO -> R.string.field_key_check_no
                AGREE_CHECK -> R.string.field_key_agree_check
            }
}

enum class OfficialStampStyle(
    val displayName: String,
) {
    COMPANY_SEAL("Company Seal"),
    APPROVED_VERIFIED("Approved & Signed"),
    CONFIDENTIAL("Confidential"),
    AUDIT_CHECKSUM("Verified Checksum"),
    ;

    @get:StringRes
    val displayNameRes: Int
        get() =
            when (this) {
                COMPANY_SEAL -> R.string.stamp_style_company_seal
                APPROVED_VERIFIED -> R.string.stamp_style_approved
                CONFIDENTIAL -> R.string.stamp_style_confidential
                AUDIT_CHECKSUM -> R.string.stamp_style_audit
            }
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
    ;

    @get:StringRes
    val displayNameRes: Int
        get() =
            when (this) {
                VELLUM_CLEAN -> R.string.cleanup_vellum
                HIGH_CONTRAST_INK -> R.string.cleanup_high_contrast
                ORIGINAL_COLOR -> R.string.cleanup_original
            }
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
