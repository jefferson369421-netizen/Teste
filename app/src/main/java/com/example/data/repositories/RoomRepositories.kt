package com.example.data.repositories

import com.example.core.config.AppConfig
import com.example.data.database.BackupAndAuditDao
import com.example.data.database.CatalogDao
import com.example.data.database.SnapshotBackupEntity
import com.example.data.database.TransferDao
import com.example.data.database.toDomain
import com.example.data.database.toEntity
import com.example.domain.entities.AuditLogEntry
import com.example.domain.entities.EanCatalogEntry
import com.example.domain.entities.SnapshotBackup
import com.example.domain.entities.TransferItem
import com.example.domain.entities.TransferSession
import com.example.domain.entities.VariationAlert
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class RoomTransferRepository(
    private val transferDao: TransferDao,
) : TransferRepository {

    override val activeSession: Flow<TransferSession?> =
        transferDao.observeActiveSession().map { it?.toDomain() }

    override val activeItems: Flow<List<TransferItem>> =
        transferDao.observeActiveSession().flatMapLatest { session ->
            if (session == null) {
                flowOf(emptyList())
            } else {
                transferDao.observeItemsForTransfer(session.id).map { list ->
                    list.map { it.toDomain() }
                }
            }
        }

    override suspend fun getActiveSessionOnce(): TransferSession? =
        transferDao.getActiveSessionOnce()?.toDomain()

    override suspend fun getActiveItemsOnce(): List<TransferItem> {
        val active = transferDao.getActiveSessionOnce() ?: return emptyList()
        return transferDao.getItemsForTransferOnce(active.id).map { it.toDomain() }
    }

    override suspend fun setActiveSession(session: TransferSession) {
        transferDao.activateSession(session.toEntity(isActive = true))
        transferDao.trimHistoryExcess(AppConfig.MAX_HISTORY_ENTRIES)
    }

    override suspend fun updateActiveSession(transform: (TransferSession) -> TransferSession) {
        val current = transferDao.getActiveSessionOnce()?.toDomain() ?: return
        val updated = transform(current)
        transferDao.upsertSession(updated.toEntity(isActive = true))
    }

    override suspend fun upsertItem(item: TransferItem) {
        transferDao.upsertItem(item.toEntity())
    }

    override suspend fun upsertItems(items: List<TransferItem>) {
        if (items.isNotEmpty()) {
            transferDao.upsertItems(items.map { it.toEntity() })
        }
    }

    override suspend fun replaceActiveItems(transferId: String, items: List<TransferItem>) {
        transferDao.replaceItemsForTransfer(transferId, items.map { it.toEntity() })
    }

    override suspend fun clearActiveItems(transferId: String) {
        transferDao.deleteItemsForTransfer(transferId)
    }
}

class RoomCatalogRepository(
    private val catalogDao: CatalogDao,
) : CatalogRepository {
    override val catalog: Flow<List<EanCatalogEntry>> =
        catalogDao.observeCatalog().map { list -> list.map { it.toDomain() } }

    override suspend fun findByBarcode(barcode: String): EanCatalogEntry? =
        catalogDao.findByBarcode(barcode.trim())?.toDomain()

    override suspend fun findByItemCode(itemCode: String): List<EanCatalogEntry> =
        catalogDao.findByItemCode(itemCode.trim()).map { it.toDomain() }

    override suspend fun upsertEntry(entry: EanCatalogEntry) {
        catalogDao.upsertEntry(entry.toEntity())
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class RoomHistoryRepository(
    private val transferDao: TransferDao,
    private val backupDao: BackupAndAuditDao,
) : HistoryRepository {

    private val snapshotJson = Json { ignoreUnknownKeys = true }

    override val sessions: Flow<List<TransferSession>> =
        transferDao.observeAllSessions().map { list -> list.map { it.toDomain() } }

    override val allItemsAcrossHistory: Flow<List<TransferItem>> =
        transferDao.observeAllItems().map { list -> list.map { it.toDomain() } }

    override val backupsForActive: Flow<List<SnapshotBackup>> =
        transferDao.observeActiveSession().flatMapLatest { session ->
            if (session == null) {
                flowOf(emptyList())
            } else {
                backupDao.observeBackupsForTransfer(session.id).map { list ->
                    list.map { it.toDomain() }
                }
            }
        }

    override suspend fun getSessionById(transferId: String): TransferSession? =
        transferDao.getSessionById(transferId)?.toDomain()

    override suspend fun getItemsForSession(transferId: String): List<TransferItem> =
        transferDao.getItemsForTransferOnce(transferId).map { it.toDomain() }

    override suspend fun saveSessionSnapshot(session: TransferSession) {
        val currentActiveId = transferDao.getActiveSessionOnce()?.id
        transferDao.upsertSession(session.toEntity(isActive = currentActiveId == session.id))
        transferDao.trimHistoryExcess(AppConfig.MAX_HISTORY_ENTRIES)
    }

    override suspend fun deleteSession(transferId: String) {
        transferDao.deleteItemsForTransfer(transferId)
        transferDao.deleteSessionById(transferId)
    }

    override suspend fun pushBackup(transferId: String, label: String, items: List<TransferItem>) {
        val payload = snapshotJson.encodeToString(items)
        val backup = SnapshotBackupEntity(
            id = UUID.randomUUID().toString(),
            transferId = transferId,
            label = label,
            createdAtMillis = System.currentTimeMillis(),
            payloadJson = payload,
        )
        backupDao.insertBackup(backup)
        backupDao.trimBackups(transferId = transferId, limit = AppConfig.MAX_UNDO_BACKUPS)
    }

    override suspend fun undoLastBackup(transferId: String): SnapshotBackup? {
        val latest = backupDao.getLatestBackup(transferId) ?: return null
        val restoredItems = runCatching {
            snapshotJson.decodeFromString<List<TransferItem>>(latest.payloadJson)
        }.getOrNull() ?: return null

        transferDao.replaceItemsForTransfer(
            transferId = transferId,
            items = restoredItems.map { it.toEntity() },
        )
        backupDao.deleteBackupById(latest.id)
        return latest.toDomain()
    }

    override suspend fun restoreBackupById(backupId: String): SnapshotBackup? {
        val target = backupDao.getBackupById(backupId) ?: return null
        val restoredItems = runCatching {
            snapshotJson.decodeFromString<List<TransferItem>>(target.payloadJson)
        }.getOrNull() ?: return null

        transferDao.replaceItemsForTransfer(
            transferId = target.transferId,
            items = restoredItems.map { it.toEntity() },
        )
        return target.toDomain()
    }
}

class RoomAuditRepository(
    private val auditDao: BackupAndAuditDao,
) : AuditRepository {
    override val logs: Flow<List<AuditLogEntry>> =
        auditDao.observeAuditLogs().map { list -> list.map { it.toDomain() } }

    override val variationAlerts: Flow<List<VariationAlert>> =
        auditDao.observeVariationAlerts().map { list -> list.map { it.toDomain() } }

    override suspend fun recordLog(entry: AuditLogEntry) {
        auditDao.insertAuditLog(entry.toEntity())
        auditDao.trimAuditLogs(AppConfig.MAX_AUDIT_LOGS)
    }

    override suspend fun clearLogs() {
        auditDao.clearAuditLogs()
    }

    override suspend fun recordVariationAlert(alert: VariationAlert) {
        auditDao.insertVariationAlert(alert.toEntity())
        auditDao.trimVariationAlerts(AppConfig.MAX_VARIATION_ALERTS)
    }

    override suspend fun clearVariationAlerts() {
        auditDao.clearVariationAlerts()
    }
}
