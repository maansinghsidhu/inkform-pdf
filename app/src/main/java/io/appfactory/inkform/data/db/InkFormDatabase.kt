package io.appfactory.inkform.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FormDocumentEntity::class,
        FormAnnotationEntity::class,
        IdentityProfileEntity::class,
        SavedSignatureEntity::class,
        CompanyStampEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class InkFormDatabase : RoomDatabase() {
    abstract fun formDocumentDao(): FormDocumentDao

    abstract fun formAnnotationDao(): FormAnnotationDao

    abstract fun identityProfileDao(): IdentityProfileDao

    abstract fun savedSignatureDao(): SavedSignatureDao

    abstract fun companyStampDao(): CompanyStampDao

    companion object {
        private const val DATABASE_NAME = "inkform.db"

        val MIGRATION_1_2 =
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `form_annotations_new` (
                            `id` TEXT NOT NULL, `documentId` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL,
                            `type` TEXT NOT NULL, `xNorm` REAL NOT NULL, `yNorm` REAL NOT NULL,
                            `widthNorm` REAL NOT NULL, `heightNorm` REAL NOT NULL, `text` TEXT NOT NULL,
                            `inkColorHex` INTEGER NOT NULL, `fontSizeSp` REAL NOT NULL,
                            `signatureId` TEXT, `stampId` TEXT, `isAutoDetected` INTEGER NOT NULL,
                            `semanticFieldKey` TEXT, `confidence` REAL NOT NULL, `createdAtMs` INTEGER NOT NULL,
                            PRIMARY KEY(`id`),
                            FOREIGN KEY(`documentId`) REFERENCES `form_documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        """
                        INSERT INTO `form_annotations_new`
                        SELECT a.* FROM `form_annotations` a
                        INNER JOIN `form_documents` d ON d.`id` = a.`documentId`
                        """.trimIndent(),
                    )
                    db.execSQL("DROP TABLE `form_annotations`")
                    db.execSQL("ALTER TABLE `form_annotations_new` RENAME TO `form_annotations`")
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_form_annotations_documentId` " +
                            "ON `form_annotations` (`documentId`)",
                    )
                }
            }

        fun create(
            context: Context,
            inMemory: Boolean = false,
        ): InkFormDatabase {
            val builder = if (inMemory) {
                Room.inMemoryDatabaseBuilder(
                    context.applicationContext,
                    InkFormDatabase::class.java,
                )
            } else {
                Room.databaseBuilder(
                    context.applicationContext,
                    InkFormDatabase::class.java,
                    DATABASE_NAME,
                )
            }
            return builder.addMigrations(MIGRATION_1_2).build()
        }
    }
}
