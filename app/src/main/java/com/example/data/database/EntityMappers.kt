package com.example.data.database

import com.example.domain.entities.AuditLogEntry
import com.example.domain.entities.ConferenceState
import com.example.domain.entities.EanCatalogEntry
import com.example.domain.entities.ItemStatus
import com.example.domain.entities.SnapshotBackup
import com.example.domain.entities.TransferItem
import com.example.domain.entities.TransferSession
import com.example.domain.entities.TransferStatus
import com.example.domain.entities.VariationAlert
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val mapperJson = Json { ignoreUnknownKeys = true }

fun TransferSessionEntity.toDomain(): TransferSession = TransferSession(
    id = id,
    number = number,
    origin = origin,
    destination = destination,
    responsible = responsible,
    roomName = roomName,
    createdDate = createdDate,
    createdTime = createdTime,
    startedAtMillis = startedAtMillis,
    expiresAtMillis = expiresAtMillis,
    status = runCatching { TransferStatus.valueOf(status) }.getOrDefault(TransferStatus.ATIVA),
)

fun TransferSession.toEntity(isActive: Boolean): TransferSessionEntity = TransferSessionEntity(
    id = id,
    number = number,
    origin = origin,
    destination = destination,
    responsible = responsible,
    roomName = roomName,
    createdDate = createdDate,
    createdTime = createdTime,
    startedAtMillis = startedAtMillis,
    expiresAtMillis = expiresAtMillis,
    status = status.name,
    isActive = isActive,
)

fun TransferItemEntity.toDomain(): TransferItem {
    val parsedBarcodes = runCatching {
        mapperJson.decodeFromString<List<String>>(barcodesJson)
    }.getOrDefault(emptyList())

    return TransferItem(
        id = id,
        transferId = transferId,
        code = code,
        barcodes = parsedBarcodes,
        description = description,
        stockOrigin = stockOrigin,
        stockDestination = stockDestination,
        expectedQty = expectedQty,
        countedQty = countedQty,
        status = runCatching { ItemStatus.valueOf(status) }.getOrDefault(ItemStatus.NORMAL),
        conferenceState = runCatching { ConferenceState.valueOf(conferenceState) }
            .getOrDefault(ConferenceState.PENDENTE),
        sequenceOrder = sequenceOrder,
        isOutOfList = isOutOfList,
        variationNote = variationNote,
        displayOrder = displayOrder,
        updatedAtMillis = updatedAtMillis,
    )
}

fun TransferItem.toEntity(): TransferItemEntity = TransferItemEntity(
    id = id,
    transferId = transferId,
    code = code,
    barcodesJson = mapperJson.encodeToString(barcodes),
    description = description,
    stockOrigin = stockOrigin,
    stockDestination = stockDestination,
    expectedQty = expectedQty,
    countedQty = countedQty,
    status = status.name,
    conferenceState = conferenceState.name,
    sequenceOrder = sequenceOrder,
    isOutOfList = isOutOfList,
    variationNote = variationNote,
    displayOrder = displayOrder,
    updatedAtMillis = updatedAtMillis,
)

fun EanCatalogEntity.toDomain(): EanCatalogEntry = EanCatalogEntry(
    barcode = barcode,
    itemCode = itemCode,
    description = description,
    updatedAtMillis = updatedAtMillis,
)

fun EanCatalogEntry.toEntity(): EanCatalogEntity = EanCatalogEntity(
    barcode = barcode,
    itemCode = itemCode,
    description = description,
    updatedAtMillis = updatedAtMillis,
)

fun SnapshotBackupEntity.toDomain(): SnapshotBackup = SnapshotBackup(
    id = id,
    transferId = transferId,
    label = label,
    createdAtMillis = createdAtMillis,
    payloadJson = payloadJson,
)

fun SnapshotBackup.toEntity(): SnapshotBackupEntity = SnapshotBackupEntity(
    id = id,
    transferId = transferId,
    label = label,
    createdAtMillis = createdAtMillis,
    payloadJson = payloadJson,
)

fun VariationAlertEntity.toDomain(): VariationAlert = VariationAlert(
    id = id,
    transferId = transferId,
    itemCode = itemCode,
    description = description,
    detectedCategory = detectedCategory,
    confirmedVariation = confirmedVariation,
    isOutOfList = isOutOfList,
    createdAtMillis = createdAtMillis,
)

fun VariationAlert.toEntity(): VariationAlertEntity = VariationAlertEntity(
    id = id,
    transferId = transferId,
    itemCode = itemCode,
    description = description,
    detectedCategory = detectedCategory,
    confirmedVariation = confirmedVariation,
    isOutOfList = isOutOfList,
    createdAtMillis = createdAtMillis,
)

fun AuditLogEntity.toDomain(): AuditLogEntry = AuditLogEntry(
    id = id,
    transferId = transferId,
    action = action,
    details = details,
    source = source,
    createdAtMillis = createdAtMillis,
)

fun AuditLogEntry.toEntity(): AuditLogEntity = AuditLogEntity(
    id = id,
    transferId = transferId,
    action = action,
    details = details,
    source = source,
    createdAtMillis = createdAtMillis,
)
