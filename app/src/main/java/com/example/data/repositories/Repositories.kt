package com.example.data.repositories

import com.example.domain.entities.AppSettings
import com.example.domain.entities.AuditLogEntry
import com.example.domain.entities.EanCatalogEntry
import com.example.domain.entities.SnapshotBackup
import com.example.domain.entities.TransferItem
import com.example.domain.entities.TransferSession
import com.example.domain.entities.VariationAlert
import kotlinx.coroutines.flow.Flow

interface TransferRepository {
    val activeSession: Flow<TransferSession?>
    val activeItems: Flow<List<TransferItem>>
    suspend fun getActiveSessionOnce(): TransferSession?
    suspend fun getActiveItemsOnce(): List<TransferItem>
    suspend fun setActiveSession(session: TransferSession)
    suspend fun updateActiveSession(transform: (TransferSession) -> TransferSession)
    suspend fun upsertItem(item: TransferItem)
    suspend fun upsertItems(items: List<TransferItem>)
    suspend fun replaceActiveItems(transferId: String, items: List<TransferItem>)
    suspend fun clearActiveItems(transferId: String)
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    val hasCompletedOnboarding: Flow<Boolean>
    suspend fun updateSettings(transform: (AppSettings) -> AppSettings)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun verifyAppPin(pin: String): Boolean
    suspend fun setAppPin(pin: String?)
    suspend fun verifyGuardPassword(password: String): Boolean
    fun verifyGuardPasswordInstant(password: String): Boolean
    suspend fun setGuardPassword(password: String): Boolean
}

interface CatalogRepository {
    val catalog: Flow<List<EanCatalogEntry>>
    suspend fun findByBarcode(barcode: String): EanCatalogEntry?
    suspend fun findByItemCode(itemCode: String): List<EanCatalogEntry>
    suspend fun upsertEntry(entry: EanCatalogEntry)
}

interface HistoryRepository {
    val sessions: Flow<List<TransferSession>>
    val allItemsAcrossHistory: Flow<List<TransferItem>>
    val backupsForActive: Flow<List<SnapshotBackup>>
    suspend fun getSessionById(transferId: String): TransferSession?
    suspend fun getItemsForSession(transferId: String): List<TransferItem>
    suspend fun saveSessionSnapshot(session: TransferSession)
    suspend fun deleteSession(transferId: String)
    suspend fun pushBackup(transferId: String, label: String, items: List<TransferItem>)
    suspend fun undoLastBackup(transferId: String): SnapshotBackup?
    suspend fun restoreBackupById(backupId: String): SnapshotBackup?
}

interface AuditRepository {
    val logs: Flow<List<AuditLogEntry>>
    val variationAlerts: Flow<List<VariationAlert>>
    suspend fun recordLog(entry: AuditLogEntry)
    suspend fun clearLogs()
    suspend fun recordVariationAlert(alert: VariationAlert)
    suspend fun clearVariationAlerts()
}
