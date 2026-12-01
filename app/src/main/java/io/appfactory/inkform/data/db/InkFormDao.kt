// Five Room DAO interfaces consolidated into one file per database layer convention (30 methods total).
@file:Suppress("TooManyFunctions")

package io.appfactory.inkform.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface FormDocumentDao {
    @Query("SELECT * FROM form_documents ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<FormDocumentEntity>>

    @Query("SELECT * FROM form_documents WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<FormDocumentEntity?>

    @Query("SELECT * FROM form_documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FormDocumentEntity?

    @Query("SELECT * FROM form_documents ORDER BY updatedAtMs DESC LIMIT 1")
    suspend fun getMostRecent(): FormDocumentEntity?

    @Upsert
    suspend fun upsert(doc: FormDocumentEntity)

    @Upsert
    suspend fun upsertAll(docs: List<FormDocumentEntity>)

    @Query("DELETE FROM form_documents WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface FormAnnotationDao {
    @Query("SELECT * FROM form_annotations WHERE documentId = :documentId ORDER BY pageIndex ASC, createdAtMs ASC")
    fun observeForDocument(documentId: String): Flow<List<FormAnnotationEntity>>

    @Query("SELECT * FROM form_annotations WHERE documentId = :documentId ORDER BY pageIndex ASC, createdAtMs ASC")
    suspend fun getForDocument(documentId: String): List<FormAnnotationEntity>

    @Upsert
    suspend fun upsert(annotation: FormAnnotationEntity)

    @Upsert
    suspend fun upsertAll(annotations: List<FormAnnotationEntity>)

    @Query("DELETE FROM form_annotations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM form_annotations WHERE documentId = :documentId AND isAutoDetected = 1")
    suspend fun deleteAutoDetectedForDocument(documentId: String)

    @Query("DELETE FROM form_annotations WHERE documentId = :documentId")
    suspend fun deleteForDocument(documentId: String)
}

@Dao
interface IdentityProfileDao {
    @Query("SELECT * FROM identity_profiles ORDER BY isDefault DESC, updatedAtMs DESC")
    fun observeAll(): Flow<List<IdentityProfileEntity>>

    @Query("SELECT * FROM identity_profiles ORDER BY isDefault DESC, updatedAtMs DESC")
    suspend fun getAll(): List<IdentityProfileEntity>

    @Query("SELECT * FROM identity_profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): IdentityProfileEntity?

    @Upsert
    suspend fun upsert(profile: IdentityProfileEntity)

    @Query("UPDATE identity_profiles SET isDefault = 0")
    suspend fun clearDefaultFlags()

    @Query("UPDATE identity_profiles SET isDefault = 1 WHERE id = :id")
    suspend fun setDefault(id: String)

    @Query("DELETE FROM identity_profiles WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface SavedSignatureDao {
    @Query("SELECT * FROM saved_signatures ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<SavedSignatureEntity>>

    @Query("SELECT * FROM saved_signatures ORDER BY createdAtMs DESC")
    suspend fun getAll(): List<SavedSignatureEntity>

    @Query("SELECT * FROM saved_signatures WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SavedSignatureEntity?

    @Upsert
    suspend fun upsert(signature: SavedSignatureEntity)

    @Query("DELETE FROM saved_signatures WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CompanyStampDao {
    @Query("SELECT * FROM company_stamps ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<CompanyStampEntity>>

    @Query("SELECT * FROM company_stamps ORDER BY createdAtMs DESC")
    suspend fun getAll(): List<CompanyStampEntity>

    @Upsert
    suspend fun upsert(stamp: CompanyStampEntity)

    @Query("DELETE FROM company_stamps WHERE id = :id")
    suspend fun deleteById(id: String)
}
