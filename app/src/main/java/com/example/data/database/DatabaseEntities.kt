package com.example.data.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "transfer_sessions")
data class TransferSessionEntity(
    @PrimaryKey val id: String,
    val number: String,
    val origin: String,
    val destination: String,
    val responsible: String,
    val roomName: String,
    val createdDate: String,
    val createdTime: String,
    val startedAtMillis: Long,
    val expiresAtMillis: Long?,
    val status: String,
    val isActive: Boolean,
)

@Entity(
    tableName = "transfer_items",
    indices = [
        Index(value = ["transferId"]),
        Index(value = ["code"]),
    ],
)
data class TransferItemEntity(
    @PrimaryKey val id: String,
    val transferId: String,
    val code: String,
    val barcodesJson: String,
    val description: String,
    val stockOrigin: Int,
    val stockDestination: Int,
    val expectedQty: Int,
    val countedQty: Int,
    val status: String,
    val conferenceState: String,
    val sequenceOrder: Int?,
    val isOutOfList: Boolean,
    val variationNote: String?,
    val displayOrder: Int,
    val updatedAtMillis: Long,
)

@Entity(tableName = "ean_catalog")
data class EanCatalogEntity(
    @PrimaryKey val barcode: String,
    val itemCode: String,
    val description: String,
    val updatedAtMillis: Long,
)

@Entity(
    tableName = "snapshot_backups",
    indices = [Index(value = ["transferId", "createdAtMillis"])],
)
data class SnapshotBackupEntity(
    @PrimaryKey val id: String,
    val transferId: String,
    val label: String,
    val createdAtMillis: Long,
    val payloadJson: String,
)

@Entity(
    tableName = "variation_alerts",
    indices = [Index(value = ["transferId", "createdAtMillis"])],
)
data class VariationAlertEntity(
    @PrimaryKey val id: String,
    val transferId: String,
    val itemCode: String,
    val description: String,
    val detectedCategory: String,
    val confirmedVariation: String?,
    val isOutOfList: Boolean,
    val createdAtMillis: Long,
)

@Entity(
    tableName = "audit_logs",
    indices = [Index(value = ["createdAtMillis"])],
)
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val transferId: String,
    val action: String,
    val details: String,
    val source: String,
    val createdAtMillis: Long,
)
