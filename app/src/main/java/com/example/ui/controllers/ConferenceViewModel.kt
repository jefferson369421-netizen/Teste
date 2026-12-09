package com.example.ui.controllers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.config.AppConfig
import com.example.core.utils.FuzzySearchEngine
import com.example.core.utils.TextNormalizer
import com.example.data.repositories.AuditRepository
import com.example.data.repositories.CatalogRepository
import com.example.data.repositories.HistoryRepository
import com.example.data.repositories.SettingsRepository
import com.example.data.repositories.TransferRepository
import com.example.data.services.FeedbackService
import com.example.data.services.FeedbackSource
import com.example.data.services.FeedbackTone
import com.example.data.services.VariationDetectorServiceImpl
import com.example.data.services.VariationPromptSpec
import com.example.domain.entities.AppSettings
import com.example.domain.entities.AuditLogEntry
import com.example.domain.entities.ConferenceState
import com.example.domain.entities.EanCatalogEntry
import com.example.domain.entities.FilterMode
import com.example.domain.entities.ItemStatus
import com.example.domain.entities.SortMode
import com.example.domain.entities.TransferItem
import com.example.domain.entities.TransferSession
import com.example.domain.entities.TransferStatus
import com.example.domain.entities.VariationAlert
import com.example.ui.widgets.BarcodeLookupState
import com.example.ui.widgets.KpiMetrics
import com.example.ui.widgets.KpiTarget
import com.example.ui.widgets.NewTransferFormResult
import com.example.ui.widgets.ScannerLastFeedback
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface PendingDialogState {
    data object None : PendingDialogState
    data class VariationPrompt(val item: TransferItem, val spec: VariationPromptSpec) : PendingDialogState
    data class SaveConfirm(val item: TransferItem) : PendingDialogState
    data class GuardMoveBack(val item: TransferItem) : PendingDialogState
    data object GuardUnlockSession : PendingDialogState
}

sealed interface ConferenceEvent {
    data class ShowMessage(val message: String, val allowUndo: Boolean = false) : ConferenceEvent
}

data class ConferenceUiState(
    val activeSession: TransferSession? = null,
    val allItems: List<TransferItem> = emptyList(),
    val visibleItems: List<TransferItem> = emptyList(),
    val suggestions: List<TransferItem> = emptyList(),
    val kpiMetrics: KpiMetrics = KpiMetrics(0, 0, 0, 0),
    val showingDoneTab: Boolean = false,
    val searchQuery: String = "",
    val filterMode: FilterMode = FilterMode.ALL,
    val sortMode: SortMode = SortMode.DEFAULT,
    val unlockedDoneItemId: String? = null,
    val highlightedItemId: String? = null,
    val settings: AppSettings = AppSettings(),
    val backupCount: Int = 0,
    val variationAlertCount: Int = 0,
    val topAlertSummary: String = "",
    val topAlertBannerDismissed: Boolean = false,
    val dialogState: PendingDialogState = PendingDialogState.None,
    val barcodeLookupState: BarcodeLookupState = BarcodeLookupState.Idle,
    val remainingSessionMinutes: Long? = null,
    val isSessionExpired: Boolean = false,
    val showNewTransferDialog: Boolean = false,
    val editingCurrentSession: Boolean = false,
    val showManualItemDialog: Boolean = false,
    val initialManualBarcode: String = "",
    val showScannerDialog: Boolean = false,
    val lastScanFeedback: ScannerLastFeedback? = null,
)

class ConferenceViewModel(
    private val transferRepository: TransferRepository,
    private val catalogRepository: CatalogRepository,
    private val historyRepository: HistoryRepository,
    private val auditRepository: AuditRepository,
    private val settingsRepository: SettingsRepository,
    private val feedbackService: FeedbackService,
    private val variationDetector: VariationDetectorServiceImpl,
) : ViewModel() {

    private val showingDoneTab = MutableStateFlow(false)
    private val searchQuery = MutableStateFlow("")
    private val filterMode = MutableStateFlow(FilterMode.ALL)
    private val sortMode = MutableStateFlow(SortMode.DEFAULT)
    private val unlockedDoneItemId = MutableStateFlow<String?>(null)
    private val unlockedOriginalDesc = MutableStateFlow<String?>(null)
    private val highlightedItemId = MutableStateFlow<String?>(null)
    private val topAlertBannerDismissed = MutableStateFlow(false)
    private val dialogState = MutableStateFlow<PendingDialogState>(PendingDialogState.None)
    private val barcodeLookupState = MutableStateFlow<BarcodeLookupState>(BarcodeLookupState.Idle)
    private val showNewTransferDialog = MutableStateFlow(false)
    private val editingCurrentSession = MutableStateFlow(false)
    private val showManualItemDialog = MutableStateFlow(false)
    private val initialManualBarcode = MutableStateFlow("")
    private val showScannerDialog = MutableStateFlow(false)
    private val lastScanFeedback = MutableStateFlow<ScannerLastFeedback?>(null)

    private val tickerMillis = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(15_000L)
        }
    }

    private val _events = MutableSharedFlow<ConferenceEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<ConferenceEvent> = _events.asSharedFlow()

    val uiState: StateFlow<ConferenceUiState> = combine(
        transferRepository.activeSession,
        transferRepository.activeItems,
        settingsRepository.settings,
        historyRepository.backupsForActive,
        auditRepository.variationAlerts,
        showingDoneTab,
        searchQuery,
        filterMode,
        sortMode,
        unlockedDoneItemId,
        highlightedItemId,
        topAlertBannerDismissed,
        dialogState,
        barcodeLookupState,
        tickerMillis,
        showNewTransferDialog,
        editingCurrentSession,
        showManualItemDialog,
        initialManualBarcode,
        showScannerDialog,
        lastScanFeedback,
    ) { values ->
        val session = values[0] as TransferSession?
        @Suppress("UNCHECKED_CAST")
        val items = values[1] as List<TransferItem>
        val settings = values[2] as AppSettings
        @Suppress("UNCHECKED_CAST")
        val backups = values[3] as List<*>
        @Suppress("UNCHECKED_CAST")
        val alerts = values[4] as List<VariationAlert>
        val doneTab = values[5] as Boolean
        val query = values[6] as String
        val filter = values[7] as FilterMode
        val sort = values[8] as SortMode
        val unlockedId = values[9] as String?
        val highlightId = values[10] as String?
        val bannerDismissed = values[11] as Boolean
        val pendingDialog = values[12] as PendingDialogState
        val lookup = values[13] as BarcodeLookupState
        val nowMillis = values[14] as Long
        val showNewTransfer = values[15] as Boolean
        val editingSession = values[16] as Boolean
        val showManualItem = values[17] as Boolean
        val initialBarcode = values[18] as String
        val showScanner = values[19] as Boolean
        val scanFeedback = values[20] as ScannerLastFeedback?

        val pendingCount = items.count { it.conferenceState == ConferenceState.PENDENTE }
        val doneCount = items.count { it.conferenceState == ConferenceState.CONFERIDO }
        val critCount = items.count { it.status == ItemStatus.CRITICO }
        val diffCount = items.count { it.hasDivergence }

        val tabState = if (doneTab) ConferenceState.CONFERIDO else ConferenceState.PENDENTE
        val filtered = items
            .filter { it.conferenceState == tabState }
            .filter { FuzzySearchEngine.matches(it, query) }
            .filter { item ->
                when (filter) {
                    FilterMode.ALL -> true
                    FilterMode.CRITICO -> item.status == ItemStatus.CRITICO
                    FilterMode.NORMAL -> item.status == ItemStatus.NORMAL
                    FilterMode.DIFF -> item.difference != 0
                }
            }
        val sorted = applySort(filtered, sort).distinctBy { it.id }

        val suggestions = if (query.isBlank()) {
            emptyList()
        } else {
            items.filter { FuzzySearchEngine.matches(it, query) }.distinctBy { it.id }.take(5)
        }

        val latestAlert = alerts.firstOrNull()
        val summary = if (latestAlert != null) {
            "${latestAlert.description} (${latestAlert.detectedCategory})"
        } else {
            ""
        }

        val expiry = session?.expiresAtMillis
        val remainingMin = expiry?.let { ((it - nowMillis) / 60_000L).coerceAtLeast(0L) }
        val expired = expiry != null && nowMillis >= expiry

        ConferenceUiState(
            activeSession = session,
            allItems = items,
            visibleItems = sorted,
            suggestions = suggestions,
            kpiMetrics = KpiMetrics(
                pendingCount = pendingCount,
                doneCount = doneCount,
                criticalCount = critCount,
                divergentCount = diffCount,
            ),
            showingDoneTab = doneTab,
            searchQuery = query,
            filterMode = filter,
            sortMode = sort,
            unlockedDoneItemId = unlockedId,
            highlightedItemId = highlightId,
            settings = settings,
            backupCount = backups.size,
            variationAlertCount = alerts.size,
            topAlertSummary = summary,
            topAlertBannerDismissed = bannerDismissed,
            dialogState = pendingDialog,
            barcodeLookupState = lookup,
            remainingSessionMinutes = remainingMin,
            isSessionExpired = expired,
            showNewTransferDialog = showNewTransfer,
            editingCurrentSession = editingSession,
            showManualItemDialog = showManualItem,
            initialManualBarcode = initialBarcode,
            showScannerDialog = showScanner,
            lastScanFeedback = scanFeedback,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ConferenceUiState(),
    )

    private fun applySort(items: List<TransferItem>, mode: SortMode): List<TransferItem> {
        return when (mode) {
            SortMode.DEFAULT -> items
            SortMode.LAST_DONE_TOP -> items.sortedByDescending { it.sequenceOrder ?: 0 }
            SortMode.CRIT_FIRST -> items.sortedWith(
                compareBy<TransferItem> { if (it.status == ItemStatus.CRITICO) 0 else 1 }
                    .thenBy { it.description },
            )
            SortMode.NAME_ASC -> items.sortedBy { TextNormalizer.normalizeForSearch(it.description) }
            SortMode.CODE_ASC -> items.sortedBy { it.code }
            SortMode.DIFF_FIRST -> items.sortedByDescending { kotlin.math.abs(it.difference) }
        }
    }

    fun openNewTransferModal(editCurrent: Boolean = false) {
        editingCurrentSession.value = editCurrent
        showNewTransferDialog.value = true
    }

    fun closeNewTransferModal() {
        showNewTransferDialog.value = false
        editingCurrentSession.value = false
    }

    fun openManualItemModal() {
        barcodeLookupState.value = BarcodeLookupState.Idle
        initialManualBarcode.value = ""
        showManualItemDialog.value = true
    }

    fun openManualItemWithBarcode(barcode: String) {
        showScannerDialog.value = false
        lastScanFeedback.value = null
        barcodeLookupState.value = BarcodeLookupState.Idle
        initialManualBarcode.value = barcode.trim()
        showManualItemDialog.value = true
    }

    fun closeManualItemModal() {
        showManualItemDialog.value = false
        initialManualBarcode.value = ""
        barcodeLookupState.value = BarcodeLookupState.Idle
    }

    fun openCameraScanner() {
        lastScanFeedback.value = null
        showScannerDialog.value = true
    }

    fun closeCameraScanner() {
        showScannerDialog.value = false
        lastScanFeedback.value = null
    }

    fun onCameraBarcodeDetected(code: String, formatLabel: String, continuousMode: Boolean) {
        val clean = code.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val activeItems = transferRepository.getActiveItemsOnce()
            val directMatch = activeItems.firstOrNull { item ->
                item.code.equals(clean, ignoreCase = true) ||
                    item.barcodes.any { it.equals(clean, ignoreCase = true) }
            }

            // Fallback via catálogo EAN salvo tentando achar item de mesmo código ou descrição na sessão
            val matched = if (directMatch != null) {
                directMatch
            } else {
                val catalogHit = catalogRepository.findByBarcode(clean)
                if (catalogHit != null) {
                    activeItems.firstOrNull {
                        it.code.equals(catalogHit.itemCode, ignoreCase = true)
                    }
                } else {
                    null
                }
            }

            if (matched != null) {
                val alreadyDone = matched.conferenceState == ConferenceState.CONFERIDO
                showingDoneTab.value = alreadyDone
                filterMode.value = FilterMode.ALL
                searchQuery.value = clean
                highlightedItemId.value = matched.id

                val tone = if (alreadyDone) FeedbackTone.DUPLICATE else FeedbackTone.OK
                feedbackService.trigger(tone, source = FeedbackSource.CAMERA)

                val statusMsg = if (alreadyDone) {
                    "Item já conferido. (${matched.description})"
                } else {
                    "Localizado: ${matched.description} (Enviar: ${matched.expectedQty})"
                }
                lastScanFeedback.value = ScannerLastFeedback(
                    code = clean,
                    formatLabel = formatLabel,
                    statusText = statusMsg,
                    foundInSession = true,
                    alreadyDone = alreadyDone,
                )
                if (!continuousMode) {
                    showScannerDialog.value = false
                    emitMessage(if (alreadyDone) "Item já conferido." else statusMsg)
                }
            } else {
                val catalogHit = catalogRepository.findByBarcode(clean)
                feedbackService.trigger(FeedbackTone.NOT_FOUND, source = FeedbackSource.CAMERA)
                val msg = if (catalogHit != null) {
                    "Não está nesta lista. No catálogo: ${catalogHit.description}"
                } else {
                    "Código \"$clean\" não encontrado nesta transferência."
                }
                lastScanFeedback.value = ScannerLastFeedback(
                    code = clean,
                    formatLabel = formatLabel,
                    statusText = msg,
                    foundInSession = false,
                )
                if (!continuousMode) {
                    searchQuery.value = clean
                }
            }
        }
    }

    fun saveTransferForm(form: NewTransferFormResult) {
        val isEditing = editingCurrentSession.value
        closeNewTransferModal()
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val expiry = form.durationMinutes?.let { now + it * 60_000L }

            if (isEditing) {
                transferRepository.updateActiveSession { current ->
                    current.copy(
                        origin = form.origin.ifBlank { AppConfig.DEFAULT_ORIGIN },
                        destination = form.destination,
                        number = form.number,
                        responsible = form.responsible,
                        roomName = form.roomName.ifBlank { AppConfig.DEFAULT_ROOM_NAME },
                        expiresAtMillis = expiry ?: current.expiresAtMillis,
                    )
                }
                emitMessage("Dados da transferência atualizados.")
            } else {
                val previous = transferRepository.getActiveSessionOnce()
                if (previous != null) {
                    historyRepository.saveSessionSnapshot(
                        previous.copy(status = TransferStatus.FINALIZADA),
                    )
                }
                val session = TransferSession(
                    id = UUID.randomUUID().toString(),
                    number = form.number,
                    origin = form.origin.ifBlank { AppConfig.DEFAULT_ORIGIN },
                    destination = form.destination,
                    responsible = form.responsible,
                    roomName = form.roomName.ifBlank { AppConfig.DEFAULT_ROOM_NAME },
                    createdDate = TextNormalizer.formatDateBr(now),
                    createdTime = TextNormalizer.formatTimeBr(now),
                    startedAtMillis = now,
                    expiresAtMillis = expiry,
                    status = TransferStatus.ATIVA,
                )
                transferRepository.setActiveSession(session)
                auditRepository.recordLog(
                    AuditLogEntry(
                        id = UUID.randomUUID().toString(),
                        transferId = session.id,
                        action = "Nova Transferência",
                        details = "${session.origin} → ${session.destination} (${session.responsible})",
                        source = "cadastro",
                    ),
                )
                emitMessage("Transferência iniciada na sala ${session.roomName}.")
            }
        }
    }

    fun requestUnlockExpiredSession() {
        dialogState.value = PendingDialogState.GuardUnlockSession
    }

    fun confirmUnlockExpiredSession() {
        dialogState.value = PendingDialogState.None
        viewModelScope.launch {
            transferRepository.updateActiveSession { it.copy(expiresAtMillis = null) }
            feedbackService.trigger(FeedbackTone.OK)
            emitMessage("Sala desbloqueada permanentemente.")
        }
    }

    fun lookupBarcodeForManualItem(barcode: String) {
        val clean = barcode.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val activeItems = transferRepository.getActiveItemsOnce()
            val matchInSession = activeItems.firstOrNull { item ->
                item.code.equals(clean, ignoreCase = true) ||
                    item.barcodes.any { it.equals(clean, ignoreCase = true) }
            }
            if (matchInSession != null) {
                barcodeLookupState.value = BarcodeLookupState.MatchedInSession(matchInSession)
                feedbackService.trigger(FeedbackTone.OK)
                return@launch
            }

            val catalogEntry = catalogRepository.findByBarcode(clean)
            if (catalogEntry != null) {
                barcodeLookupState.value = BarcodeLookupState.MatchedInCatalog(catalogEntry)
                feedbackService.trigger(FeedbackTone.OK)
                return@launch
            }

            barcodeLookupState.value = BarcodeLookupState.UnknownCanAssociate(clean)
            feedbackService.trigger(FeedbackTone.NOT_FOUND)
        }
    }

    fun associateBarcodeToExistingItem(item: TransferItem, barcode: String) {
        val cleanBarcode = barcode.trim()
        if (cleanBarcode.isBlank()) return
        closeManualItemModal()
        viewModelScope.launch {
            val updatedBarcodes = (item.barcodes + cleanBarcode).distinct()
            val updatedItem = item.copy(
                barcodes = updatedBarcodes,
                updatedAtMillis = System.currentTimeMillis(),
            )
            transferRepository.upsertItem(updatedItem)
            catalogRepository.upsertEntry(
                EanCatalogEntry(
                    barcode = cleanBarcode,
                    itemCode = item.code,
                    description = item.description,
                ),
            )
            auditRepository.recordLog(
                AuditLogEntry(
                    id = UUID.randomUUID().toString(),
                    transferId = item.transferId,
                    action = "EAN Associado",
                    details = "EAN $cleanBarcode vinculado a ${item.code} - ${item.description}",
                    source = "catalogo",
                ),
            )
            highlightedItemId.value = item.id
            showingDoneTab.value = item.conferenceState == ConferenceState.CONFERIDO
            feedbackService.trigger(FeedbackTone.OK)
            emitMessage("EAN $cleanBarcode vinculado a ${item.description}!")
        }
    }

    fun addManualItem(
        code: String,
        barcode: String,
        description: String,
        expectedQty: Int,
        status: ItemStatus,
        isOutOfList: Boolean,
    ) {
        closeManualItemModal()
        viewModelScope.launch {
            val session = transferRepository.getActiveSessionOnce() ?: return@launch
            val currentItems = transferRepository.getActiveItemsOnce()
            historyRepository.pushBackup(
                transferId = session.id,
                label = "Antes de adicionar ${description.take(24)}",
                items = currentItems,
            )

            val cleanDesc = TextNormalizer.normalizeUpperDescription(description)
            val resolvedCode = code.trim().ifBlank { (currentItems.size + 1001).toString() }
            val cleanBarcode = barcode.trim()

            val nextDisplayOrder = (currentItems.maxOfOrNull { it.displayOrder } ?: -1) + 1
            val newItem = TransferItem(
                id = UUID.randomUUID().toString(),
                transferId = session.id,
                code = resolvedCode,
                barcodes = if (cleanBarcode.isNotBlank()) listOf(cleanBarcode) else emptyList(),
                description = cleanDesc,
                expectedQty = expectedQty.coerceAtLeast(0),
                countedQty = expectedQty.coerceAtLeast(0),
                status = status,
                conferenceState = ConferenceState.PENDENTE,
                isOutOfList = isOutOfList,
                displayOrder = nextDisplayOrder,
            )
            transferRepository.upsertItem(newItem)

            if (cleanBarcode.isNotBlank()) {
                catalogRepository.upsertEntry(
                    EanCatalogEntry(
                        barcode = cleanBarcode,
                        itemCode = resolvedCode,
                        description = cleanDesc,
                    ),
                )
            }

            if (isOutOfList) {
                auditRepository.recordVariationAlert(
                    VariationAlert(
                        id = UUID.randomUUID().toString(),
                        transferId = session.id,
                        itemCode = resolvedCode,
                        description = cleanDesc,
                        detectedCategory = "Item Avulso / Fora da Lista",
                        confirmedVariation = null,
                        isOutOfList = true,
                    ),
                )
            }

            auditRepository.recordLog(
                AuditLogEntry(
                    id = UUID.randomUUID().toString(),
                    transferId = session.id,
                    action = if (isOutOfList) "Item Avulso Adicionado" else "Item Adicionado",
                    details = "$resolvedCode - $cleanDesc (Qtd: ${newItem.expectedQty})",
                    source = "manual",
                ),
            )
            showingDoneTab.value = false
            highlightedItemId.value = newItem.id
            feedbackService.trigger(FeedbackTone.OK)
            emitMessage("Item adicionado à lista.", allowUndo = true)
        }
    }

    fun selectTab(showDone: Boolean) {
        showingDoneTab.value = showDone
    }

    fun onKpiClicked(target: KpiTarget) {
        when (target) {
            KpiTarget.PENDING -> {
                showingDoneTab.value = false
                filterMode.value = FilterMode.ALL
            }
            KpiTarget.DONE -> {
                showingDoneTab.value = true
                filterMode.value = FilterMode.ALL
            }
            KpiTarget.CRITICAL -> {
                filterMode.value = if (filterMode.value == FilterMode.CRITICO) {
                    FilterMode.ALL
                } else {
                    FilterMode.CRITICO
                }
            }
            KpiTarget.DIVERGENT -> {
                showingDoneTab.value = true
                filterMode.value = if (filterMode.value == FilterMode.DIFF) {
                    FilterMode.ALL
                } else {
                    FilterMode.DIFF
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
        if (query.isBlank()) {
            highlightedItemId.value = null
        }
    }

    fun focusItemFromSuggestion(item: TransferItem) {
        showingDoneTab.value = item.conferenceState == ConferenceState.CONFERIDO
        highlightedItemId.value = item.id
        searchQuery.value = item.code.ifBlank { item.description }
        feedbackService.trigger(FeedbackTone.OK)
    }

    fun handleScannerSearchSubmit() {
        val raw = searchQuery.value.trim()
        if (raw.isBlank()) return
        val items = uiState.value.allItems
        val exact = items.firstOrNull { item ->
            item.code.equals(raw, ignoreCase = true) ||
                item.barcodes.any { it.equals(raw, ignoreCase = true) }
        }
        val matched = exact ?: uiState.value.suggestions.firstOrNull()
        if (matched != null) {
            showingDoneTab.value = matched.conferenceState == ConferenceState.CONFERIDO
            highlightedItemId.value = matched.id
            if (matched.conferenceState == ConferenceState.CONFERIDO) {
                feedbackService.trigger(FeedbackTone.DUPLICATE, source = FeedbackSource.PHYSICAL_READER)
                emitMessage("Item já conferido.")
            } else {
                feedbackService.trigger(FeedbackTone.OK, source = FeedbackSource.PHYSICAL_READER)
                emitMessage("Localizado: ${matched.description}")
            }
        } else {
            feedbackService.trigger(FeedbackTone.NOT_FOUND, source = FeedbackSource.PHYSICAL_READER)
            emitMessage("Código \"$raw\" não encontrado na transferência.")
        }
    }

    fun setFilterMode(mode: FilterMode) {
        filterMode.value = mode
    }

    fun setSortMode(mode: SortMode) {
        sortMode.value = mode
    }

    fun dismissTopAlertBanner() {
        topAlertBannerDismissed.value = true
    }

    fun updateRoomName(newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            transferRepository.updateActiveSession { it.copy(roomName = clean) }
            emitMessage("Nome da sala atualizado para \"$clean\".")
        }
    }

    fun adjustItemQty(itemId: String, delta: Int) {
        viewModelScope.launch {
            val item = uiState.value.allItems.firstOrNull { it.id == itemId } ?: return@launch
            val nextQty = (item.countedQty + delta).coerceAtLeast(0)
            if (nextQty == item.countedQty) return@launch
            transferRepository.upsertItem(
                item.copy(countedQty = nextQty, updatedAtMillis = System.currentTimeMillis()),
            )
        }
    }

    fun setItemQty(itemId: String, qty: Int) {
        viewModelScope.launch {
            val item = uiState.value.allItems.firstOrNull { it.id == itemId } ?: return@launch
            val nextQty = qty.coerceAtLeast(0)
            if (nextQty == item.countedQty) return@launch
            transferRepository.upsertItem(
                item.copy(countedQty = nextQty, updatedAtMillis = System.currentTimeMillis()),
            )
        }
    }

    fun updateUnlockedDescription(itemId: String, newDesc: String) {
        viewModelScope.launch {
            val item = uiState.value.allItems.firstOrNull { it.id == itemId } ?: return@launch
            transferRepository.upsertItem(
                item.copy(description = newDesc, updatedAtMillis = System.currentTimeMillis()),
            )
        }
    }

    fun unlockDoneItem(item: TransferItem) {
        unlockedDoneItemId.value = item.id
        unlockedOriginalDesc.value = item.description
    }

    fun cancelUnlockDoneItem(itemId: String) {
        val origDesc = unlockedOriginalDesc.value
        unlockedDoneItemId.value = null
        unlockedOriginalDesc.value = null
        if (origDesc != null) {
            viewModelScope.launch {
                val item = uiState.value.allItems.firstOrNull { it.id == itemId } ?: return@launch
                if (item.description != origDesc) {
                    transferRepository.upsertItem(item.copy(description = origDesc))
                }
            }
        }
    }

    fun requestSaveItem(item: TransferItem) {
        val variationPrompt = if (item.variationNote.isNullOrBlank()) {
            variationDetector.analyzeForPrompt(item.description)
        } else {
            null
        }
        dialogState.value = if (variationPrompt != null) {
            PendingDialogState.VariationPrompt(item = item, spec = variationPrompt)
        } else {
            PendingDialogState.SaveConfirm(item = item)
        }
    }

    fun confirmVariationAndProceed(item: TransferItem, category: String, variationText: String) {
        viewModelScope.launch {
            val updated = item.copy(
                variationNote = variationText,
                updatedAtMillis = System.currentTimeMillis(),
            )
            transferRepository.upsertItem(updated)
            auditRepository.recordVariationAlert(
                VariationAlert(
                    id = UUID.randomUUID().toString(),
                    transferId = item.transferId,
                    itemCode = item.code,
                    description = item.description,
                    detectedCategory = category,
                    confirmedVariation = variationText,
                    isOutOfList = item.isOutOfList,
                ),
            )
            topAlertBannerDismissed.value = false
            dialogState.value = PendingDialogState.SaveConfirm(updated)
        }
    }

    fun confirmSaveItem(item: TransferItem) {
        dialogState.value = PendingDialogState.None
        viewModelScope.launch {
            val session = transferRepository.getActiveSessionOnce() ?: return@launch
            val all = transferRepository.getActiveItemsOnce()
            val wasAlreadyDone = item.conferenceState == ConferenceState.CONFERIDO
            historyRepository.pushBackup(
                transferId = session.id,
                label = "Conferência de ${item.description.take(24)}",
                items = all,
            )

            val maxSeq = all.mapNotNull { it.sequenceOrder }.maxOrNull() ?: 0
            val nextSeq = item.sequenceOrder ?: (maxSeq + 1)

            val savedItem = item.copy(
                description = TextNormalizer.normalizeUpperDescription(item.description),
                conferenceState = ConferenceState.CONFERIDO,
                sequenceOrder = nextSeq,
                updatedAtMillis = System.currentTimeMillis(),
            )
            transferRepository.upsertItem(savedItem)
            unlockedDoneItemId.value = null
            unlockedOriginalDesc.value = null
            highlightedItemId.value = null

            auditRepository.recordLog(
                AuditLogEntry(
                    id = UUID.randomUUID().toString(),
                    transferId = session.id,
                    action = if (wasAlreadyDone) "Item Editado" else "Item Conferido",
                    details = "${savedItem.code} - ${savedItem.description}: ${savedItem.countedQty}/${savedItem.expectedQty}",
                    source = "manual",
                ),
            )

            feedbackService.trigger(if (wasAlreadyDone) FeedbackTone.DUPLICATE else FeedbackTone.OK)
            emitMessage("Conferência salva: ${savedItem.description}", allowUndo = true)
        }
    }

    fun requestMoveBackToPending(item: TransferItem) {
        dialogState.value = PendingDialogState.GuardMoveBack(item)
    }

    fun verifyGuardPasswordSync(password: String): Boolean {
        return settingsRepository.verifyGuardPasswordInstant(password)
    }

    fun changeGuardPasswordSync(newPassword: String): Boolean {
        val clean = newPassword.trim()
        if (clean.length < AppConfig.MIN_GUARD_PASSWORD_LENGTH) return false
        viewModelScope.launch {
            settingsRepository.setGuardPassword(clean)
        }
        return true
    }

    fun confirmMoveBackToPending(item: TransferItem) {
        dialogState.value = PendingDialogState.None
        viewModelScope.launch {
            val session = transferRepository.getActiveSessionOnce() ?: return@launch
            val all = transferRepository.getActiveItemsOnce()
            historyRepository.pushBackup(
                transferId = session.id,
                label = "Antes de retornar ${item.description.take(22)}",
                items = all,
            )
            transferRepository.upsertItem(
                item.copy(
                    conferenceState = ConferenceState.PENDENTE,
                    sequenceOrder = null,
                    updatedAtMillis = System.currentTimeMillis(),
                ),
            )
            unlockedDoneItemId.value = null
            unlockedOriginalDesc.value = null
            auditRepository.recordLog(
                AuditLogEntry(
                    id = UUID.randomUUID().toString(),
                    transferId = session.id,
                    action = "Retornado p/ Pendentes",
                    details = "${item.code} - ${item.description}",
                    source = "guard",
                ),
            )
            feedbackService.trigger(FeedbackTone.DUPLICATE)
            emitMessage("Item retornado para Pendentes.", allowUndo = true)
        }
    }

    fun undoLastAction() {
        viewModelScope.launch {
            val session = transferRepository.getActiveSessionOnce() ?: return@launch
            val restored = historyRepository.undoLastBackup(session.id)
            if (restored != null) {
                auditRepository.recordLog(
                    AuditLogEntry(
                        id = UUID.randomUUID().toString(),
                        transferId = session.id,
                        action = "Ação Desfeita",
                        details = restored.label,
                        source = "undo",
                    ),
                )
                feedbackService.trigger(FeedbackTone.OK)
                emitMessage("Desfeito: ${restored.label}")
            } else {
                emitMessage("Não há ações anteriores para desfazer.")
            }
        }
    }

    fun dismissDialog() {
        dialogState.value = PendingDialogState.None
    }

    private fun emitMessage(message: String, allowUndo: Boolean = false) {
        _events.tryEmit(ConferenceEvent.ShowMessage(message = message, allowUndo = allowUndo))
    }

    class Factory(
        private val transferRepository: TransferRepository,
        private val catalogRepository: CatalogRepository,
        private val historyRepository: HistoryRepository,
        private val auditRepository: AuditRepository,
        private val settingsRepository: SettingsRepository,
        private val feedbackService: FeedbackService,
        private val variationDetector: VariationDetectorServiceImpl,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ConferenceViewModel(
                transferRepository = transferRepository,
                catalogRepository = catalogRepository,
                historyRepository = historyRepository,
                auditRepository = auditRepository,
                settingsRepository = settingsRepository,
                feedbackService = feedbackService,
                variationDetector = variationDetector,
            ) as T
        }
    }
}
