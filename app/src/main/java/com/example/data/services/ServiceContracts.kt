package com.example.data.services

import com.example.domain.entities.BeepSoundProfile
import com.example.domain.entities.TransferItem
import com.example.domain.entities.TransferSession

enum class FeedbackTone {
    OK,
    DUPLICATE,
    NOT_FOUND,
}

enum class FeedbackSource {
    CAMERA,
    PHYSICAL_READER,
    APP_UI,
}

enum class ExportFormat {
    PDF,
    XLSX,
    CSV,
    JSON,
    HTML_COPY,
}

enum class WhatsAppFilterMode {
    ALL,
    DIFF,
    PEND,
}

interface FeedbackService {
    fun trigger(tone: FeedbackTone, source: FeedbackSource = FeedbackSource.APP_UI)
    fun previewProfile(profile: BeepSoundProfile, tone: FeedbackTone = FeedbackTone.OK)
}

interface VariationDetectorService {
    fun normalizeAbbreviation(description: String): String
    fun detectMissingCategory(description: String): String?
}

interface ImportParserService {
    suspend fun parseTextLines(rawText: String, transferId: String): List<TransferItem>
}

interface ExportService {
    fun buildWhatsAppSummary(
        session: TransferSession,
        items: List<TransferItem>,
        mode: WhatsAppFilterMode,
    ): String
}

interface SyncService {
    suspend fun syncSession(session: TransferSession, items: List<TransferItem>)
}
