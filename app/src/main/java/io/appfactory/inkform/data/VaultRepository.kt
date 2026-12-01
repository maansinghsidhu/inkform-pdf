package io.appfactory.inkform.data

import androidx.room.withTransaction
import io.appfactory.inkform.data.InkFormMappers.toDomain
import io.appfactory.inkform.data.InkFormMappers.toEntity
import io.appfactory.inkform.data.crypto.ProfileCryptoEngine
import io.appfactory.inkform.data.db.InkFormDatabase
import io.appfactory.inkform.domain.model.CompanyStamp
import io.appfactory.inkform.domain.model.IdentityProfile
import io.appfactory.inkform.domain.model.SavedSignature
import io.appfactory.inkform.domain.profile.StarterProfileCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString

/**
 * Manages AES-256-GCM encrypted Identity Profiles, saved Bézier vector signatures,
 * official Pro stamps, and portable JSON backups.
 */
class VaultRepository(
    private val database: InkFormDatabase,
    private val crypto: ProfileCryptoEngine,
) {
    private val profileDao = database.identityProfileDao()
    private val signatureDao = database.savedSignatureDao()
    private val stampDao = database.companyStampDao()
    private val documentDao = database.formDocumentDao()

    val profilesFlow: Flow<List<IdentityProfile>> =
        profileDao.observeAll().map { list -> list.map { it.toDomain(crypto) } }

    val signaturesFlow: Flow<List<SavedSignature>> =
        signatureDao.observeAll().map { list -> list.map { it.toDomain() } }

    val stampsFlow: Flow<List<CompanyStamp>> =
        stampDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun ensureStarterVaultSeeded() = withContext(Dispatchers.IO) {
        database.withTransaction {
            val now = System.currentTimeMillis()
            if (profileDao.getAll().isEmpty()) {
                StarterProfileCatalog.defaultProfiles(now).forEach { profile ->
                    profileDao.upsert(profile.toEntity(crypto))
                }
            }
            if (stampDao.getAll().isEmpty()) {
                StarterProfileCatalog.defaultStamps(now).forEach { stamp ->
                    stampDao.upsert(stamp.toEntity())
                }
            }
            if (signatureDao.getAll().isEmpty()) {
                signatureDao.upsert(StarterProfileCatalog.starterSignature(now).toEntity())
            }
        }
    }

    suspend fun saveProfile(profile: IdentityProfile) {
        withContext(Dispatchers.IO) {
            database.withTransaction {
                if (profile.isDefault) {
                    profileDao.clearDefaultFlags()
                }
                profileDao.upsert(profile.copy(updatedAtMs = System.currentTimeMillis()).toEntity(crypto))
            }
        }
    }

    suspend fun setDefaultProfile(profileId: String) {
        withContext(Dispatchers.IO) {
            database.withTransaction {
                profileDao.clearDefaultFlags()
                profileDao.setDefault(profileId)
            }
        }
    }

    suspend fun deleteProfile(profileId: String) {
        withContext(Dispatchers.IO) {
            profileDao.deleteById(profileId)
        }
    }

    suspend fun saveSignature(signature: SavedSignature) {
        withContext(Dispatchers.IO) {
            signatureDao.upsert(signature.toEntity())
        }
    }

    suspend fun deleteSignature(signatureId: String) {
        withContext(Dispatchers.IO) {
            signatureDao.deleteById(signatureId)
        }
    }

    suspend fun saveStamp(stamp: CompanyStamp) {
        withContext(Dispatchers.IO) {
            stampDao.upsert(stamp.toEntity())
        }
    }

    suspend fun deleteStamp(stampId: String) {
        withContext(Dispatchers.IO) {
            stampDao.deleteById(stampId)
        }
    }

    suspend fun buildBackupJson(): String = withContext(Dispatchers.IO) {
        InkFormMappers.json.encodeToString(createBackupPayload())
    }

    suspend fun buildCompactBackupJson(): String = withContext(Dispatchers.IO) {
        InkFormMappers.compactJson.encodeToString(createBackupPayload())
    }

    private suspend fun createBackupPayload(): InkFormBackupPayload = InkFormBackupPayload(
        exportedAtMs = System.currentTimeMillis(),
        profiles = profilesFlow.first(),
        signatures = signaturesFlow.first(),
        stamps = stampsFlow.first(),
        documents = documentDao.observeAll().first().map { it.toDomain() },
    )
}
