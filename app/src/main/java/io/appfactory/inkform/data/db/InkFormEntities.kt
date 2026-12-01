package io.appfactory.inkform.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "form_documents")
data class FormDocumentEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sourceType: String,
    val localPath: String,
    val pageCount: Int,
    val status: String,
    val demoFormId: String? = null,
    val packetId: String? = null,
    val auditSha256: String? = null,
    val lastExportPath: String? = null,
    val signedAtMs: Long? = null,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
)

@Entity(
    tableName = "form_annotations",
    indices = [Index("documentId")],
    foreignKeys = [
        ForeignKey(
            entity = FormDocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class FormAnnotationEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val pageIndex: Int,
    val type: String,
    val xNorm: Float,
    val yNorm: Float,
    val widthNorm: Float,
    val heightNorm: Float,
    val text: String,
    val inkColorHex: Long,
    val fontSizeSp: Float,
    val signatureId: String? = null,
    val stampId: String? = null,
    val isAutoDetected: Boolean = false,
    val semanticFieldKey: String? = null,
    val confidence: Float = 1f,
    val createdAtMs: Long = 0L,
)

@Entity(tableName = "identity_profiles")
data class IdentityProfileEntity(
    @PrimaryKey val id: String,
    val label: String,
    val category: String,
    val encryptedPayload: String,
    val isDefault: Boolean = false,
    val updatedAtMs: Long = 0L,
)

@Entity(tableName = "saved_signatures")
data class SavedSignatureEntity(
    @PrimaryKey val id: String,
    val label: String,
    val isInitials: Boolean = false,
    val inkColorHex: Long,
    val strokeWidthDp: Float,
    val strokesJson: String,
    val createdAtMs: Long = 0L,
)

@Entity(tableName = "company_stamps")
data class CompanyStampEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val style: String,
    val inkColorHex: Long,
    val createdAtMs: Long = 0L,
)
