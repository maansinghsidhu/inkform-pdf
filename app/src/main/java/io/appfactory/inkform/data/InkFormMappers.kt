package io.appfactory.inkform.data

import io.appfactory.inkform.data.crypto.ProfileCryptoEngine
import io.appfactory.inkform.data.db.CompanyStampEntity
import io.appfactory.inkform.data.db.FormAnnotationEntity
import io.appfactory.inkform.data.db.FormDocumentEntity
import io.appfactory.inkform.data.db.IdentityProfileEntity
import io.appfactory.inkform.data.db.SavedSignatureEntity
import io.appfactory.inkform.domain.model.CompanyStamp
import io.appfactory.inkform.domain.model.DetectedFormField
import io.appfactory.inkform.domain.model.FieldAnnotationType
import io.appfactory.inkform.domain.model.FormAnnotation
import io.appfactory.inkform.domain.model.FormDocument
import io.appfactory.inkform.domain.model.FormSourceType
import io.appfactory.inkform.domain.model.FormStatus
import io.appfactory.inkform.domain.model.GeometryKind
import io.appfactory.inkform.domain.model.IdentityProfile
import io.appfactory.inkform.domain.model.InkColorPreset
import io.appfactory.inkform.domain.model.OfficialStampStyle
import io.appfactory.inkform.domain.model.ProfileCategory
import io.appfactory.inkform.domain.model.ProfileFieldKey
import io.appfactory.inkform.domain.model.SavedSignature
import io.appfactory.inkform.domain.model.SignatureStroke
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class EncryptedProfilePayload(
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
)

@Serializable
data class InkFormBackupPayload(
    val version: Int = 1,
    val exportedAtMs: Long,
    val profiles: List<IdentityProfile>,
    val signatures: List<SavedSignature>,
    val stamps: List<CompanyStamp>,
    val documents: List<FormDocument>,
)

object InkFormMappers {
    val compactJson: Json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = false
        }

    val json: Json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
        }

    fun FormDocumentEntity.toDomain(): FormDocument = FormDocument(
        id = id,
        title = title,
        sourceType = runCatching { FormSourceType.valueOf(sourceType) }.getOrDefault(FormSourceType.PDF),
        localPath = localPath,
        pageCount = pageCount,
        status = runCatching { FormStatus.valueOf(status) }.getOrDefault(FormStatus.DRAFT),
        demoFormId = demoFormId,
        packetId = packetId,
        auditSha256 = auditSha256,
        lastExportPath = lastExportPath,
        signedAtMs = signedAtMs,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs,
    )

    fun FormDocument.toEntity(): FormDocumentEntity = FormDocumentEntity(
        id = id,
        title = title,
        sourceType = sourceType.name,
        localPath = localPath,
        pageCount = pageCount,
        status = status.name,
        demoFormId = demoFormId,
        packetId = packetId,
        auditSha256 = auditSha256,
        lastExportPath = lastExportPath,
        signedAtMs = signedAtMs,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs,
    )

    fun FormAnnotationEntity.toDomain(): FormAnnotation = FormAnnotation(
        id = id,
        documentId = documentId,
        pageIndex = pageIndex,
        type = runCatching { FieldAnnotationType.valueOf(type) }.getOrDefault(FieldAnnotationType.TEXT),
        xNorm = xNorm,
        yNorm = yNorm,
        widthNorm = widthNorm,
        heightNorm = heightNorm,
        text = text,
        inkColorHex = inkColorHex,
        fontSizeSp = fontSizeSp,
        signatureId = signatureId,
        stampId = stampId,
        isAutoDetected = isAutoDetected,
        semanticFieldKey =
        semanticFieldKey?.let { key -> runCatching { ProfileFieldKey.valueOf(key) }.getOrNull() },
        confidence = confidence,
        createdAtMs = createdAtMs,
    )

    fun FormAnnotation.toEntity(): FormAnnotationEntity = FormAnnotationEntity(
        id = id,
        documentId = documentId,
        pageIndex = pageIndex,
        type = type.name,
        xNorm = xNorm,
        yNorm = yNorm,
        widthNorm = widthNorm,
        heightNorm = heightNorm,
        text = text,
        inkColorHex = inkColorHex,
        fontSizeSp = fontSizeSp,
        signatureId = signatureId,
        stampId = stampId,
        isAutoDetected = isAutoDetected,
        semanticFieldKey = semanticFieldKey?.name,
        confidence = confidence,
        createdAtMs = createdAtMs,
    )

    fun IdentityProfileEntity.toDomain(crypto: ProfileCryptoEngine): IdentityProfile {
        val decryptOutcome = crypto.decryptResult(encryptedPayload)
        val payloadOutcome = decryptOutcome.mapCatching { json.decodeFromString<EncryptedProfilePayload>(it) }
        val failed = payloadOutcome.isFailure
        val payload = payloadOutcome.getOrElse { EncryptedProfilePayload(fullName = label) }
        return IdentityProfile(
            id = id,
            label = label,
            category = runCatching { ProfileCategory.valueOf(category) }.getOrDefault(ProfileCategory.PERSONAL),
            fullName = payload.fullName,
            email = payload.email,
            phone = payload.phone,
            dateOfBirth = payload.dateOfBirth,
            streetAddress = payload.streetAddress,
            city = payload.city,
            stateRegion = payload.stateRegion,
            postalCode = payload.postalCode,
            country = payload.country,
            company = payload.company,
            jobTitle = payload.jobTitle,
            taxOrIdRef = payload.taxOrIdRef,
            isDefault = isDefault,
            updatedAtMs = updatedAtMs,
            decryptionError = failed,
            preservedEncryptedPayload = if (failed) encryptedPayload else null,
        )
    }

    fun IdentityProfile.toEntity(crypto: ProfileCryptoEngine): IdentityProfileEntity {
        val payload =
            EncryptedProfilePayload(
                fullName = fullName,
                email = email,
                phone = phone,
                dateOfBirth = dateOfBirth,
                streetAddress = streetAddress,
                city = city,
                stateRegion = stateRegion,
                postalCode = postalCode,
                country = country,
                company = company,
                jobTitle = jobTitle,
                taxOrIdRef = taxOrIdRef,
            )
        val encrypted =
            if (decryptionError && !preservedEncryptedPayload.isNullOrBlank()) {
                preservedEncryptedPayload
            } else {
                crypto.encrypt(json.encodeToString(payload))
            }
        return IdentityProfileEntity(
            id = id,
            label = label,
            category = category.name,
            encryptedPayload = encrypted,
            isDefault = isDefault,
            updatedAtMs = updatedAtMs,
        )
    }

    fun SavedSignatureEntity.toDomain(): SavedSignature {
        val strokes =
            runCatching {
                json.decodeFromString<List<SignatureStroke>>(strokesJson)
            }.getOrDefault(emptyList())
        return SavedSignature(
            id = id,
            label = label,
            isInitials = isInitials,
            inkColorHex = inkColorHex,
            strokeWidthDp = strokeWidthDp,
            strokes = strokes,
            createdAtMs = createdAtMs,
        )
    }

    fun SavedSignature.toEntity(): SavedSignatureEntity = SavedSignatureEntity(
        id = id,
        label = label,
        isInitials = isInitials,
        inkColorHex = inkColorHex,
        strokeWidthDp = strokeWidthDp,
        strokesJson = json.encodeToString(strokes),
        createdAtMs = createdAtMs,
    )

    fun CompanyStampEntity.toDomain(): CompanyStamp = CompanyStamp(
        id = id,
        title = title,
        subtitle = subtitle,
        style =
        runCatching { OfficialStampStyle.valueOf(style) }.getOrDefault(
            OfficialStampStyle.APPROVED_VERIFIED,
        ),
        inkColorHex = inkColorHex.takeIf { it != 0L } ?: InkColorPreset.BRASS_NIB.argbHex,
        createdAtMs = createdAtMs,
    )

    fun CompanyStamp.toEntity(): CompanyStampEntity = CompanyStampEntity(
        id = id,
        title = title,
        subtitle = subtitle,
        style = style.name,
        inkColorHex = inkColorHex,
        createdAtMs = createdAtMs,
    )
}

internal object DetectedFieldAnnotationMapper {
    fun buildAnnotation(
        documentId: String,
        field: DetectedFormField,
        defaultInkHex: Long,
        activeSignatureId: String?,
        nowMs: Long,
    ): FormAnnotation? {
        val type =
            when (field.semanticKey) {
                ProfileFieldKey.SIGNATURE -> FieldAnnotationType.SIGNATURE
                ProfileFieldKey.INITIALS -> FieldAnnotationType.INITIALS
                ProfileFieldKey.CHECK_YES,
                ProfileFieldKey.AGREE_CHECK,
                -> FieldAnnotationType.CHECKMARK
                ProfileFieldKey.CHECK_NO -> return null
                ProfileFieldKey.TODAY_DATE -> FieldAnnotationType.DATE
                else -> FieldAnnotationType.TEXT
            }
        val boxW = (field.rightNorm - field.leftNorm).coerceIn(0.03f, 0.85f)
        val boxH = (field.bottomNorm - field.topNorm).coerceIn(0.032f, 0.14f)
        return FormAnnotation(
            id = "auto_${UUID.randomUUID()}",
            documentId = documentId,
            pageIndex = field.pageIndex,
            type = type,
            xNorm = field.leftNorm,
            yNorm =
            if (field.geometryKind == GeometryKind.UNDERLINE) {
                (field.topNorm + 0.008f).coerceAtMost(0.94f)
            } else {
                field.topNorm
            },
            widthNorm = if (type == FieldAnnotationType.CHECKMARK) 0.038f else boxW,
            heightNorm = if (type == FieldAnnotationType.CHECKMARK) 0.032f else boxH,
            text = field.suggestedValue,
            inkColorHex = defaultInkHex.takeIf { it != 0L } ?: InkColorPreset.PRUSSIAN_BLUE.argbHex,
            fontSizeSp = 12.5f,
            signatureId = if (type == FieldAnnotationType.SIGNATURE) activeSignatureId else null,
            isAutoDetected = true,
            semanticFieldKey = field.semanticKey,
            confidence = field.confidence,
            createdAtMs = nowMs,
        )
    }
}
