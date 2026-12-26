package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CalculationHistoryEntity::class,
        VaultFileEntity::class,
        CurrencyRateEntity::class,
        AdminAuditLogEntity::class,
        FeedbackQueueEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): CalculationHistoryDao
    abstract fun vaultFileDao(): VaultFileDao
    abstract fun currencyRateDao(): CurrencyRateDao
    abstract fun adminAuditLogDao(): AdminAuditLogDao
    abstract fun feedbackQueueDao(): FeedbackQueueDao

    companion object {
        /** Non-destructive v1 -> v2 migration adding admin_audit_logs while preserving all user data. */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `admin_audit_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `action` TEXT NOT NULL,
                        `detail` TEXT NOT NULL,
                        `actor` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        /** Non-destructive v2 -> v3 migration adding feedback_queue for offline question/bug submissions. */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `feedback_queue` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `type` TEXT NOT NULL,
                        `subject` TEXT NOT NULL,
                        `message` TEXT NOT NULL,
                        `stepsToReproduce` TEXT NOT NULL DEFAULT '',
                        `contactEmail` TEXT NOT NULL DEFAULT '',
                        `isAnonymous` INTEGER NOT NULL DEFAULT 0,
                        `includeDeviceInfo` INTEGER NOT NULL DEFAULT 0,
                        `appVersion` TEXT NOT NULL DEFAULT '',
                        `androidVersion` TEXT NOT NULL DEFAULT '',
                        `deviceModel` TEXT NOT NULL DEFAULT '',
                        `screenshotNote` TEXT NOT NULL DEFAULT '',
                        `syncStatus` TEXT NOT NULL DEFAULT 'PENDING',
                        `remoteDocId` TEXT NOT NULL DEFAULT '',
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mr_calculator_db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
