package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TransferSessionEntity::class,
        TransferItemEntity::class,
        EanCatalogEntity::class,
        SnapshotBackupEntity::class,
        VariationAlertEntity::class,
        AuditLogEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transferDao(): TransferDao
    abstract fun catalogDao(): CatalogDao
    abstract fun backupAndAuditDao(): BackupAndAuditDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        @Volatile
        private var instanceContext: Context? = null

        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                var hasDisplayOrder = false
                db.query("PRAGMA table_info(`transfer_items`)").use { cursor ->
                    val nameIdx = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIdx >= 0 && cursor.getString(nameIdx) == "displayOrder") {
                            hasDisplayOrder = true
                            break
                        }
                    }
                }
                if (!hasDisplayOrder) {
                    db.execSQL(
                        "ALTER TABLE `transfer_items` ADD COLUMN `displayOrder` INTEGER NOT NULL DEFAULT 0",
                    )
                }
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_transfer_items_transferId` ON `transfer_items` (`transferId`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_transfer_items_code` ON `transfer_items` (`code`)",
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            val appCtx = context.applicationContext
            val existing = instance
            if (existing != null && instanceContext === appCtx) {
                return existing
            }
            return synchronized(this) {
                val current = instance
                if (current != null && instanceContext === appCtx) {
                    current
                } else {
                    if (current != null && instanceContext !== appCtx) {
                        runCatching { current.close() }
                    }
                    Room.databaseBuilder(
                        appCtx,
                        AppDatabase::class.java,
                        "controle_transferencias.db",
                    ).addMigrations(MIGRATION_1_2)
                        .build()
                        .also {
                            instance = it
                            instanceContext = appCtx
                        }
                }
            }
        }
    }
}
