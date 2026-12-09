package com.example.ui.controllers

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.config.AppConfig
import com.example.core.utils.TextNormalizer
import com.example.data.repositories.AuditRepository
import com.example.data.repositories.HistoryRepository
import com.example.data.repositories.TransferRepository
import com.example.data.services.FeedbackService
import com.example.data.services.FeedbackTone
import com.example.data.services.ImportMode
import com.example.data.services.ImportParserServiceImpl
import com.example.domain.entities.AuditLogEntry
import com.example.domain.entities.ItemStatus
import com.example.domain.entities.TransferItem
import com.example.domain.entities.TransferSession
import com.example.domain.entities.TransferStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class ImportUiState(
    val pastedText: String = "",
    val sourceLabel: String = "",
    val previewItems: List<TransferItem> = emptyList(),
    val importMode: ImportMode = ImportMode.REPLACE,
    val isParsing: Boolean = false,
    val errorMessage: String? = null,
) {
    val criticalCount: Int get() = previewItems.count { it.status == ItemStatus.CRITICO }
    val totalUnits: Int get() = previewItems.sumOf { it.expectedQty }
}

class ImportItemsViewModel(
    private val transferRepository: TransferRepository,
    private val historyRepository: HistoryRepository,
    private val auditRepository: AuditRepository,
    private val importParser: ImportParserServiceImpl,
    private val feedbackService: FeedbackService,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ImportUiState())
    val uiState: StateFlow<ImportUiState> = _uiState.asStateFlow()

    fun updatePastedText(text: String) {
        _uiState.update { it.copy(pastedText = text, errorMessage = null) }
    }

    fun setImportMode(mode: ImportMode) {
        _uiState.update { it.copy(importMode = mode) }
    }

    fun clearPreview() {
        _uiState.update {
            it.copy(
                previewItems = emptyList(),
                sourceLabel = "",
                errorMessage = null,
            )
        }
    }

    fun analyzePastedText() {
        val raw = _uiState.value.pastedText
        if (raw.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Cole ou digite os itens antes de analisar.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isParsing = true, errorMessage = null) }
            val sessionId = transferRepository.getActiveSessionOnce()?.id ?: "pending_import"
            val parsed = withContext(Dispatchers.IO) {
                importParser.parseTextLines(raw, sessionId)
            }
            if (parsed.isEmpty()) {
                feedbackService.trigger(FeedbackTone.NOT_FOUND)
                _uiState.update {
                    it.copy(
                        isParsing = false,
                        previewItems = emptyList(),
                        errorMessage = "Não foi possível reconhecer itens válidos no texto informado.",
                    )
                }
            } else {
                feedbackService.trigger(FeedbackTone.OK)
                _uiState.update {
                    it.copy(
                        isParsing = false,
                        sourceLabel = "Texto colado (${parsed.size} itens)",
                        previewItems = parsed,
                        errorMessage = null,
                    )
                }
            }
        }
    }

    fun importFileFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isParsing = true, errorMessage = null) }
            val sessionId = transferRepository.getActiveSessionOnce()?.id ?: "pending_import"
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = context.contentResolver
                    val fileName = resolveDisplayName(context, uri) ?: "arquivo"
                    val bytes = resolver.openInputStream(uri)?.use { stream ->
                        readBytesCapped(stream, maxBytes = 24 * 1024 * 1024)
                    } ?: throw IllegalStateException("Não foi possível ler o arquivo selecionado.")

                    val lowerName = fileName.lowercase()
                    val isPdf = lowerName.endsWith(".pdf") ||
                        (bytes.size >= 4 && String(bytes, 0, 4) == "%PDF")

                    val items = if (isPdf) {
                        importParser.parsePdfBytes(bytes, sessionId)
                    } else {
                        val utf8 = bytes.toString(Charsets.UTF_8)
                        val content = if (!utf8.contains('\uFFFD')) {
                            utf8
                        } else {
                            String(bytes, java.nio.charset.Charset.forName("windows-1252"))
                        }
                        importParser.parseTextLines(content, sessionId)
                    }
                    fileName to items
                }
            }

            result.onSuccess { (fileName, items) ->
                if (items.isEmpty()) {
                    feedbackService.trigger(FeedbackTone.NOT_FOUND)
                    _uiState.update {
                        it.copy(
                            isParsing = false,
                            previewItems = emptyList(),
                            errorMessage = "Nenhum item reconhecido em \"$fileName\". Se o PDF for imagem digitalizada, copie o texto e use 'Colar Texto'.",
                        )
                    }
                } else {
                    feedbackService.trigger(FeedbackTone.OK)
                    _uiState.update {
                        it.copy(
                            isParsing = false,
                            sourceLabel = fileName,
                            previewItems = items,
                            errorMessage = null,
                        )
                    }
                }
            }.onFailure { err ->
                feedbackService.trigger(FeedbackTone.NOT_FOUND)
                _uiState.update {
                    it.copy(
                        isParsing = false,
                        errorMessage = err.message ?: "Falha ao abrir arquivo.",
                    )
                }
            }
        }
    }

    fun confirmImport(onCompleted: (String) -> Unit) {
        val snapshot = _uiState.value
        if (snapshot.previewItems.isEmpty()) return

        viewModelScope.launch {
            var active = transferRepository.getActiveSessionOnce()
            if (active == null) {
                val now = System.currentTimeMillis()
                active = TransferSession(
                    id = UUID.randomUUID().toString(),
                    origin = AppConfig.DEFAULT_ORIGIN,
                    destination = "Filial Destino",
                    responsible = "Conferente",
                    roomName = AppConfig.DEFAULT_ROOM_NAME,
                    createdDate = TextNormalizer.formatDateBr(now),
                    createdTime = TextNormalizer.formatTimeBr(now),
                    startedAtMillis = now,
                    status = TransferStatus.ATIVA,
                )
                transferRepository.setActiveSession(active)
            }

            val currentItems = transferRepository.getActiveItemsOnce()
            if (currentItems.isNotEmpty()) {
                historyRepository.pushBackup(
                    transferId = active.id,
                    label = "Antes de importar (${snapshot.previewItems.size} itens)",
                    items = currentItems,
                )
            }

            val finalItems = importParser.mergeItems(
                existing = currentItems,
                incoming = snapshot.previewItems,
                mode = snapshot.importMode,
                transferId = active.id,
            )
            transferRepository.replaceActiveItems(active.id, finalItems)

            val modeLabel = if (snapshot.importMode == ImportMode.MERGE) "Somar (Merge)" else "Substituir"
            auditRepository.recordLog(
                AuditLogEntry(
                    id = UUID.randomUUID().toString(),
                    transferId = active.id,
                    action = "Lista Importada ($modeLabel)",
                    details = "${snapshot.previewItems.size} itens importados de ${snapshot.sourceLabel.ifBlank { "lista" }}",
                    source = "importacao",
                ),
            )

            feedbackService.trigger(FeedbackTone.OK)
            _uiState.update { ImportUiState() }
            onCompleted("${finalItems.size} itens disponíveis na conferência.")
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    private fun readBytesCapped(stream: java.io.InputStream, maxBytes: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = stream.read(buf)
            if (n <= 0) break
            total += n
            if (total > maxBytes) {
                throw IllegalStateException("O arquivo excede o limite de 24 MB para leitura segura.")
            }
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    class Factory(
        private val transferRepository: TransferRepository,
        private val historyRepository: HistoryRepository,
        private val auditRepository: AuditRepository,
        private val importParser: ImportParserServiceImpl,
        private val feedbackService: FeedbackService,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ImportItemsViewModel(
                transferRepository = transferRepository,
                historyRepository = historyRepository,
                auditRepository = auditRepository,
                importParser = importParser,
                feedbackService = feedbackService,
            ) as T
        }
    }
}
