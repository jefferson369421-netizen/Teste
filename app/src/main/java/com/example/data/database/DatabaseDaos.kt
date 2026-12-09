package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TransferDao {
    @Query("SELECT * FROM transfer_sessions WHERE isActive = 1 ORDER BY startedAtMillis DESC LIMIT 1")
    fun observeActiveSession(): Flow<TransferSessionEntity?>

    @Query("SELECT * FROM transfer_sessions ORDER BY startedAtMillis DESC")
    fun observeAllSessions(): Flow<List<TransferSessionEntity>>

    @Query("SELECT * FROM transfer_sessions WHERE id = :transferId LIMIT 1")
    suspend fun getSessionById(transferId: String): TransferSessionEntity?

    @Query("SELECT * FROM transfer_sessions WHERE isActive = 1 ORDER BY startedAtMillis DESC LIMIT 1")
    suspend fun getActiveSessionOnce(): TransferSessionEntity?

    @Query("SELECT * FROM transfer_items WHERE transferId = :transferId ORDER BY displayOrder ASC, updatedAtMillis ASC, rowid ASC")
    fun observeItemsForTransfer(transferId: String): Flow<List<TransferItemEntity>>

    @Query("SELECT * FROM transfer_items WHERE transferId = :transferId ORDER BY displayOrder ASC, updatedAtMillis ASC, rowid ASC")
    suspend fun getItemsForTransferOnce(transferId: String): List<TransferItemEntity>

    @Query("SELECT * FROM transfer_items ORDER BY updatedAtMillis DESC")
    fun observeAllItems(): Flow<List<TransferItemEntity>>

    @Query("UPDATE transfer_sessions SET isActive = 0 WHERE isActive = 1")
    suspend fun clearActiveFlags()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: TransferSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: TransferItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(items: List<TransferItemEntity>)

    @Query("DELETE FROM transfer_items WHERE transferId = :transferId")
    suspend fun deleteItemsForTransfer(transferId: String)

    @Query("DELETE FROM transfer_sessions WHERE id = :transferId")
    suspend fun deleteSessionById(transferId: String)

    @Query(
        "DELETE FROM transfer_sessions WHERE isActive = 0 AND id NOT IN " +
            "(SELECT id FROM transfer_sessions WHERE isActive = 0 ORDER BY startedAtMillis DESC LIMIT :limit)",
    )
    suspend fun trimHistoryExcess(limit: Int)

    @Transaction
    suspend fun activateSession(session: TransferSessionEntity) {
        clearActiveFlags()
        upsertSession(session.copy(isActive = true))
    }

    @Transaction
    suspend fun replaceItemsForTransfer(transferId: String, items: List<TransferItemEntity>) {
        deleteItemsForTransfer(transferId)
        if (items.isNotEmpty()) {
            upsertItems(items)
        }
    }
}

@Dao
interface CatalogDao {
    @Query("SELECT * FROM ean_catalog ORDER BY updatedAtMillis DESC")
    fun observeCatalog(): Flow<List<EanCatalogEntity>>

    @Query("SELECT * FROM ean_catalog WHERE barcode = :barcode LIMIT 1")
    suspend fun findByBarcode(barcode: String): EanCatalogEntity?

    @Query("SELECT * FROM ean_catalog WHERE itemCode = :itemCode")
    suspend fun findByItemCode(itemCode: String): List<EanCatalogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: EanCatalogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntries(entries: List<EanCatalogEntity>)
}

@Dao
interface BackupAndAuditDao {
    @Query("SELECT * FROM snapshot_backups WHERE transferId = :transferId ORDER BY createdAtMillis DESC")
    fun observeBackupsForTransfer(transferId: String): Flow<List<SnapshotBackupEntity>>

    @Query("SELECT * FROM snapshot_backups ORDER BY createdAtMillis DESC")
    fun observeAllBackups(): Flow<List<SnapshotBackupEntity>>

    @Query("SELECT * FROM snapshot_backups WHERE transferId = :transferId ORDER BY createdAtMillis DESC LIMIT 1")
    suspend fun getLatestBackup(transferId: String): SnapshotBackupEntity?

    @Query("SELECT * FROM snapshot_backups WHERE id = :backupId LIMIT 1")
    suspend fun getBackupById(backupId: String): SnapshotBackupEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackup(backup: SnapshotBackupEntity)

    @Query("DELETE FROM snapshot_backups WHERE id = :backupId")
    suspend fun deleteBackupById(backupId: String)

    @Query(
        "DELETE FROM snapshot_backups WHERE transferId = :transferId AND id NOT IN " +
            "(SELECT id FROM snapshot_backups WHERE transferId = :transferId ORDER BY createdAtMillis DESC LIMIT :limit)",
    )
    suspend fun trimBackups(transferId: String, limit: Int)

    @Query("SELECT * FROM audit_logs ORDER BY createdAtMillis DESC")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Query(
        "DELETE FROM audit_logs WHERE id NOT IN " +
            "(SELECT id FROM audit_logs ORDER BY createdAtMillis DESC LIMIT :limit)",
    )
    suspend fun trimAuditLogs(limit: Int)

    @Query("DELETE FROM audit_logs")
    suspend fun clearAuditLogs()

    @Query("SELECT * FROM variation_alerts ORDER BY createdAtMillis DESC")
    fun observeVariationAlerts(): Flow<List<VariationAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVariationAlert(alert: VariationAlertEntity)

    @Query(
        "DELETE FROM variation_alerts WHERE id NOT IN " +
            "(SELECT id FROM variation_alerts ORDER BY createdAtMillis DESC LIMIT :limit)",
    )
    suspend fun trimVariationAlerts(limit: Int)

    @Query("DELETE FROM variation_alerts")
    suspend fun clearVariationAlerts()
}
