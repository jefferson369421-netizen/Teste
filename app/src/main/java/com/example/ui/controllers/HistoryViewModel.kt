package com.example.ui.controllers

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
import com.example.domain.entities.AuditLogEntry
import com.example.domain.entities.ConferenceState
import com.example.domain.entities.ItemStatus
import com.example.domain.entities.TransferItem
import com.example.domain.entities.TransferSession
import com.example.domain.entities.TransferStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class HistoryPeriodFilter(val label: String) {
    ALL("Todas"),
    TODAY("Hoje"),
    LAST_7_DAYS("7 dias"),
    LAST_30_DAYS("30 dias"),
}

data class HistorySessionRow(
    val session: TransferSession,
    val isActiveSession: Boolean,
    val totalItems: Int,
    val checkedItems: Int,
    val criticalItems: Int,
    val divergentItems: Int,
    val items: List<TransferItem>,
)

data class HistoryUiState(
    val rows: List<HistorySessionRow> = emptyList(),
    val totalSessionsCount: Int = 0,
    val searchQuery: String = "",
    val periodFilter: HistoryPeriodFilter = HistoryPeriodFilter.ALL,
    val destinationFilter: String = "",
    val responsibleFilter: String = "",
    val availableDestinations: List<String> = emptyList(),
    val availableResponsibles: List<String> = emptyList(),
    val hasActiveSession: Boolean = false,
)

data class ReadOnlyTransferState(
    val session: TransferSession? = null,
    val items: List<TransferItem> = emptyList(),
    val isLoading: Boolean = true,
)

class HistoryViewModel(
    private val transferRepository: TransferRepository,
    private val historyRepository: HistoryRepository,
    private val auditRepository: AuditRepository,
    private val feedbackService: FeedbackService,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val periodFilter = MutableStateFlow(HistoryPeriodFilter.ALL)
    private val destinationFilter = MutableStateFlow("")
    private val responsibleFilter = MutableStateFlow("")

    private val _readOnlyState = MutableStateFlow(ReadOnlyTransferState())
    val readOnlyState: StateFlow<ReadOnlyTransferState> = _readOnlyState.asStateFlow()

    val uiState: StateFlow<HistoryUiState> = combine(
        historyRepository.sessions,
        historyRepository.allItemsAcrossHistory,
        transferRepository.activeSession,
        searchQuery,
        periodFilter,
        destinationFilter,
        responsibleFilter,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val sessions = (values[0] as List<TransferSession>).take(AppConfig.MAX_HISTORY_ENTRIES)
        @Suppress("UNCHECKED_CAST")
        val allItems = values[1] as List<TransferItem>
        val activeSession = values[2] as TransferSession?
        val query = values[3] as String
        val period = values[4] as HistoryPeriodFilter
        val destFilter = values[5] as String
        val respFilter = values[6] as String

        val itemsByTransfer = allItems.groupBy { it.transferId }
        val now = System.currentTimeMillis()
        val dayMillis = 24L * 60L * 60L * 1000L

        val destinations = sessions.map { it.destination.trim() }.filter { it.isNotBlank() }.distinct().sorted()
        val responsibles = sessions.map { it.responsible.trim() }.filter { it.isNotBlank() }.distinct().sorted()

        val normQuery = TextNormalizer.normalizeForSearch(query)

        val filteredRows = sessions
            .filter { session ->
                when (period) {
                    HistoryPeriodFilter.ALL -> true
                    HistoryPeriodFilter.TODAY -> TextNormalizer.formatDateBr(now) == session.createdDate
                    HistoryPeriodFilter.LAST_7_DAYS -> (now - session.startedAtMillis) <= 7L * dayMillis
                    HistoryPeriodFilter.LAST_30_DAYS -> (now - session.startedAtMillis) <= 30L * dayMillis
                }
            }
            .filter { destFilter.isBlank() || it.destination.equals(destFilter, ignoreCase = true) }
            .filter { respFilter.isBlank() || it.responsible.equals(respFilter, ignoreCase = true) }
            .filter { session ->
                if (normQuery.isBlank()) {
                    true
                } else {
                    val haystack = TextNormalizer.normalizeForSearch(
                        "${session.roomName} ${session.origin} ${session.destination} ${session.number} ${session.responsible} ${session.createdDate}",
                    )
                    normQuery.split(" ").filter { it.isNotBlank() }.all { haystack.contains(it) }
                }
            }
            .map { session ->
                val sessionItems = itemsByTransfer[session.id].orEmpty()
                HistorySessionRow(
                    session = session,
                    isActiveSession = activeSession?.id == session.id,
                    totalItems = sessionItems.size,
                    checkedItems = sessionItems.count { it.conferenceState == ConferenceState.CONFERIDO },
                    criticalItems = sessionItems.count { it.status == ItemStatus.CRITICO },
                    divergentItems = sessionItems.count { it.hasDivergence },
                    items = sessionItems,
                )
            }

        HistoryUiState(
            rows = filteredRows,
            totalSessionsCount = sessions.size,
            searchQuery = query,
            periodFilter = period,
            destinationFilter = destFilter,
            responsibleFilter = respFilter,
            availableDestinations = destinations,
            availableResponsibles = responsibles,
            hasActiveSession = activeSession != null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HistoryUiState(),
    )

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setPeriodFilter(period: HistoryPeriodFilter) {
        periodFilter.value = period
    }

    fun setDestinationFilter(destination: String) {
        destinationFilter.value = destination
    }

    fun setResponsibleFilter(responsible: String) {
        responsibleFilter.value = responsible
    }

    fun clearFilters() {
        searchQuery.value = ""
        periodFilter.value = HistoryPeriodFilter.ALL
        destinationFilter.value = ""
        responsibleFilter.value = ""
    }

    fun loadSessionForReadOnly(transferId: String) {
        _readOnlyState.value = ReadOnlyTransferState(isLoading = true)
        viewModelScope.launch {
            val session = historyRepository.getSessionById(transferId)
            val items = historyRepository.getItemsForSession(transferId)
            _readOnlyState.value = ReadOnlyTransferState(
                session = session,
                items = items,
                isLoading = false,
            )
        }
    }

    fun cloneSessionToActiveEditable(transferId: String, onCloned: (String) -> Unit) {
        viewModelScope.launch {
            val sourceSession = historyRepository.getSessionById(transferId)
            if (sourceSession == null) {
                onCloned("Transferência não encontrada no histórico.")
                return@launch
            }
            val sourceItems = historyRepository.getItemsForSession(transferId)

            val previousActive = transferRepository.getActiveSessionOnce()
            if (previousActive != null) {
                historyRepository.saveSessionSnapshot(
                    previousActive.copy(status = TransferStatus.FINALIZADA),
                )
            }

            val now = System.currentTimeMillis()
            val newId = UUID.randomUUID().toString()
            val clonedSession = sourceSession.copy(
                id = newId,
                roomName = "${sourceSession.roomName} (Cópia)",
                createdDate = TextNormalizer.formatDateBr(now),
                createdTime = TextNormalizer.formatTimeBr(now),
                startedAtMillis = now,
                expiresAtMillis = null,
                status = TransferStatus.ATIVA,
            )
            transferRepository.setActiveSession(clonedSession)

            val clonedItems = sourceItems.map { item ->
                item.copy(
                    id = UUID.randomUUID().toString(),
                    transferId = newId,
                    updatedAtMillis = now,
                )
            }
            transferRepository.replaceActiveItems(newId, clonedItems)

            auditRepository.recordLog(
                AuditLogEntry(
                    id = UUID.randomUUID().toString(),
                    transferId = newId,
                    action = "Cópia Editável Criada",
                    details = "Origem do histórico: ${sourceSession.origin} → ${sourceSession.destination} (${clonedItems.size} itens)",
                    source = "historico",
                ),
            )
            feedbackService.trigger(FeedbackTone.OK)
            onCloned("Cópia editável carregada com ${clonedItems.size} itens!")
        }
    }

    fun archiveActiveSnapshotNow(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val active = transferRepository.getActiveSessionOnce()
            if (active == null) {
                onResult("Nenhuma transferência ativa para arquivar.")
                return@launch
            }
            val items = transferRepository.getActiveItemsOnce()
            val now = System.currentTimeMillis()
            val archiveId = UUID.randomUUID().toString()
            historyRepository.saveSessionSnapshot(
                active.copy(
                    id = archiveId,
                    status = TransferStatus.FINALIZADA,
                    startedAtMillis = now,
                ),
            )
            if (items.isNotEmpty()) {
                transferRepository.upsertItems(
                    items.map { it.copy(id = UUID.randomUUID().toString(), transferId = archiveId) },
                )
            }
            auditRepository.recordLog(
                AuditLogEntry(
                    id = UUID.randomUUID().toString(),
                    transferId = archiveId,
                    action = "Transferência Arquivada no Histórico",
                    details = "${active.origin} → ${active.destination} (${items.size} itens)",
                    source = "historico",
                ),
            )
            feedbackService.trigger(FeedbackTone.OK)
            onResult("Cópia da transferência atual salva no Histórico!")
        }
    }

    fun deleteHistorySession(transferId: String, onDeleted: (String) -> Unit) {
        viewModelScope.launch {
            val active = transferRepository.getActiveSessionOnce()
            if (active?.id == transferId) {
                onDeleted("Não é possível remover a transferência ativa por aqui.")
                return@launch
            }
            val target = historyRepository.getSessionById(transferId)
            historyRepository.deleteSession(transferId)
            if (target != null) {
                auditRepository.recordLog(
                    AuditLogEntry(
                        id = UUID.randomUUID().toString(),
                        transferId = transferId,
                        action = "Histórico Removido",
                        details = "${target.roomName} (${target.origin} → ${target.destination})",
                        source = "historico",
                    ),
                )
            }
            feedbackService.trigger(FeedbackTone.DUPLICATE)
            onDeleted("Registro removido do histórico.")
        }
    }

    class Factory(
        private val transferRepository: TransferRepository,
        private val historyRepository: HistoryRepository,
        private val auditRepository: AuditRepository,
        private val feedbackService: FeedbackService,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(
                transferRepository = transferRepository,
                historyRepository = historyRepository,
                auditRepository = auditRepository,
                feedbackService = feedbackService,
            ) as T
        }
    }
}
