package com.example.ui.controllers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repositories.AuditRepository
import com.example.data.repositories.CatalogRepository
import com.example.data.repositories.HistoryRepository
import com.example.data.repositories.SettingsRepository
import com.example.data.repositories.TransferRepository
import com.example.data.services.FeedbackService
import com.example.data.services.FeedbackTone
import com.example.domain.entities.ActionButtonColor
import com.example.domain.entities.AppSettings
import com.example.domain.entities.AuditLogEntry
import com.example.domain.entities.BeepSoundProfile
import com.example.domain.entities.ConferenceState
import com.example.domain.entities.EanCatalogEntry
import com.example.domain.entities.HardwareScannerBeepMode
import com.example.domain.entities.ItemStatus
import com.example.domain.entities.SaveButtonPosition
import com.example.domain.entities.SaveButtonSize
import com.example.domain.entities.SaveButtonVerticalPosition
import com.example.domain.entities.SnapshotBackup
import com.example.domain.entities.ThemeMode
import com.example.domain.entities.ThemePalette
import com.example.domain.entities.TransferItem
import com.example.domain.entities.TransferSession
import com.example.domain.entities.VariationAlert
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class SessionChartPoint(
    val label: String,
    val okCount: Int,
    val divergentCount: Int,
    val pendingCount: Int,
)

data class DashboardAnalytics(
    val totalSessions: Int = 0,
    val totalItems: Int = 0,
    val checkedOkCount: Int = 0,
    val divergentCount: Int = 0,
    val pendingCount: Int = 0,
    val criticalCount: Int = 0,
    val catalogCount: Int = 0,
    val accuracyPercent: Int = 100,
    val recentSessions: List<SessionChartPoint> = emptyList(),
    val activeItems: List<TransferItem> = emptyList(),
)

data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val activeSession: TransferSession? = null,
    val activeItemCount: Int = 0,
    val checkedItemCount: Int = 0,
    val hasCompletedOnboarding: Boolean = false,
    val backupCount: Int = 0,
    val auditLogCount: Int = 0,
    val variationAlertCount: Int = 0,
    val analytics: DashboardAnalytics = DashboardAnalytics(),
)

class MainViewModel(
    private val settingsRepository: SettingsRepository,
    private val transferRepository: TransferRepository,
    private val historyRepository: HistoryRepository,
    private val catalogRepository: CatalogRepository,
    private val auditRepository: AuditRepository,
    private val feedbackService: FeedbackService,
) : ViewModel() {

    private val analyticsFlow = combine(
        historyRepository.sessions,
        historyRepository.allItemsAcrossHistory,
        catalogRepository.catalog,
        transferRepository.activeItems,
    ) { sessions, allItems, catalog, activeItems ->
        val byTransfer = allItems.groupBy { it.transferId }
        val checkedOk = allItems.count { it.conferenceState == ConferenceState.CONFERIDO && it.difference == 0 }
        val divergent = allItems.count { it.hasDivergence }
        val pending = allItems.count { it.conferenceState == ConferenceState.PENDENTE }
        val critical = allItems.count { it.status == ItemStatus.CRITICO }
        val totalChecked = checkedOk + divergent
        val accuracy = if (totalChecked > 0) ((checkedOk * 100f) / totalChecked).toInt() else 100

        val points = sessions.take(6).reversed().map { session ->
            val items = byTransfer[session.id].orEmpty()
            SessionChartPoint(
                label = session.destination.ifBlank { session.roomName }.take(9),
                okCount = items.count { it.conferenceState == ConferenceState.CONFERIDO && it.difference == 0 },
                divergentCount = items.count { it.hasDivergence },
                pendingCount = items.count { it.conferenceState == ConferenceState.PENDENTE },
            )
        }

        DashboardAnalytics(
            totalSessions = sessions.size,
            totalItems = allItems.size,
            checkedOkCount = checkedOk,
            divergentCount = divergent,
            pendingCount = pending,
            criticalCount = critical,
            catalogCount = catalog.size,
            accuracyPercent = accuracy,
            recentSessions = points,
            activeItems = activeItems,
        )
    }

    val uiState: StateFlow<MainUiState> = combine(
        settingsRepository.settings,
        settingsRepository.hasCompletedOnboarding,
        transferRepository.activeSession,
        transferRepository.activeItems,
        historyRepository.backupsForActive,
        auditRepository.logs,
        auditRepository.variationAlerts,
        analyticsFlow,
    ) { values ->
        val settings = values[0] as AppSettings
        val doneOnboarding = values[1] as Boolean
        val session = values[2] as TransferSession?
        @Suppress("UNCHECKED_CAST")
        val items = values[3] as List<TransferItem>
        @Suppress("UNCHECKED_CAST")
        val backups = values[4] as List<SnapshotBackup>
        @Suppress("UNCHECKED_CAST")
        val logs = values[5] as List<AuditLogEntry>
        @Suppress("UNCHECKED_CAST")
        val alerts = values[6] as List<VariationAlert>
        val analytics = values[7] as DashboardAnalytics

        MainUiState(
            settings = settings,
            activeSession = session,
            activeItemCount = items.size,
            checkedItemCount = items.count { it.conferenceState == ConferenceState.CONFERIDO },
            hasCompletedOnboarding = doneOnboarding,
            backupCount = backups.size,
            auditLogCount = logs.size,
            variationAlertCount = alerts.size,
            analytics = analytics,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MainUiState(),
    )

    val auditLogs: StateFlow<List<AuditLogEntry>> = auditRepository.logs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList(),
    )

    val variationAlerts: StateFlow<List<VariationAlert>> = auditRepository.variationAlerts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList(),
    )

    val activeBackups: StateFlow<List<SnapshotBackup>> = historyRepository.backupsForActive.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList(),
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(themeMode = mode) }
            recordSystemLog("Tema Alterado", "Modo visual ajustado para ${mode.name}")
        }
    }

    fun setPalette(palette: ThemePalette) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(palette = palette) }
            recordSystemLog("Paleta Alterada", "Paleta alterada para ${palette.displayName}")
        }
    }

    fun adjustFontScale(delta: Float) {
        viewModelScope.launch {
            settingsRepository.updateSettings { current ->
                val next = ((current.fontScale + delta) * 100f).toInt() / 100f
                current.copy(fontScale = next.coerceIn(0.85f, 1.35f))
            }
        }
    }

    fun resetFontScale() {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(fontScale = 1.0f) }
        }
    }

    fun setSaveButtonSize(size: SaveButtonSize) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(saveButtonSize = size) }
        }
    }

    fun setSaveButtonPosition(position: SaveButtonPosition) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(saveButtonPosition = position) }
        }
    }

    fun setSaveButtonInlineWithStepper(inline: Boolean) {
        setSaveButtonVerticalPosition(
            if (inline) SaveButtonVerticalPosition.INLINE else SaveButtonVerticalPosition.BOTTOM,
        )
    }

    fun setSaveButtonVerticalPosition(position: SaveButtonVerticalPosition) {
        viewModelScope.launch {
            settingsRepository.updateSettings {
                it.copy(
                    saveButtonVerticalPosition = position,
                    saveButtonInlineWithStepper = position == SaveButtonVerticalPosition.INLINE,
                )
            }
        }
    }

    fun setActionButtonColor(color: ActionButtonColor) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(actionButtonColor = color) }
        }
    }

    fun setApplyButtonColorToStepper(apply: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(applyButtonColorToStepper = apply) }
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(soundEnabled = enabled) }
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(vibrationEnabled = enabled) }
        }
    }

    fun setBeepSoundProfile(profile: BeepSoundProfile) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(beepSoundProfile = profile) }
            recordSystemLog("Bip Alterado", "Tipo de som ajustado para ${profile.displayName}")
        }
    }

    fun setHardwareScannerBeepMode(mode: HardwareScannerBeepMode) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(hardwareScannerBeepMode = mode) }
            recordSystemLog("Leitor Físico", "Modo de áudio HID definido: ${mode.displayName}")
        }
    }

    fun previewBeepProfile(profile: BeepSoundProfile, tone: FeedbackTone = FeedbackTone.OK) {
        feedbackService.previewProfile(profile = profile, tone = tone)
    }

    fun playFeedback(tone: FeedbackTone) {
        feedbackService.trigger(tone)
    }

    fun markOnboardingCompleted() {
        viewModelScope.launch {
            settingsRepository.setOnboardingCompleted(true)
            recordSystemLog("Boas-vindas Concluídas", "Usuário acessou o sistema principal.")
        }
    }

    fun verifyGuardPasswordSync(password: String): Boolean {
        return settingsRepository.verifyGuardPasswordInstant(password)
    }

    fun changeGuardPasswordSync(newPassword: String): Boolean {
        val clean = newPassword.trim()
        if (clean.length < com.example.core.config.AppConfig.MIN_GUARD_PASSWORD_LENGTH) return false
        viewModelScope.launch {
            settingsRepository.setGuardPassword(clean)
        }
        return true
    }

    fun clearActiveListWithBackup(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val active = transferRepository.getActiveSessionOnce()
            if (active == null) {
                onResult("Nenhuma transferência ativa para limpar.")
                return@launch
            }
            val currentItems = transferRepository.getActiveItemsOnce()
            if (currentItems.isEmpty()) {
                onResult("A lista já está vazia.")
                return@launch
            }
            historyRepository.pushBackup(
                transferId = active.id,
                label = "Antes de limpar lista (${currentItems.size} itens)",
                items = currentItems,
            )
            transferRepository.clearActiveItems(active.id)
            recordSystemLog(
                action = "Lista Limpa",
                details = "Removidos ${currentItems.size} itens da sala ${active.roomName}.",
                transferId = active.id,
            )
            feedbackService.trigger(FeedbackTone.DUPLICATE)
            onResult("Lista limpa com backup salvo para Desfazer.")
        }
    }

    fun clearAuditLogs() {
        viewModelScope.launch {
            auditRepository.clearLogs()
        }
    }

    fun clearVariationAlerts() {
        viewModelScope.launch {
            auditRepository.clearVariationAlerts()
        }
    }

    fun undoLastSnapshot(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val active = transferRepository.getActiveSessionOnce()
            if (active == null) {
                onResult("Nenhuma sessão ativa para desfazer.")
                return@launch
            }
            val restored = historyRepository.undoLastBackup(active.id)
            if (restored != null) {
                recordSystemLog(
                    action = "Desfazer Snapshot",
                    details = "Restaurado estado anterior: ${restored.label}",
                    transferId = active.id,
                )
                onResult("Ação desfeita: ${restored.label}")
            } else {
                onResult("Nenhum snapshot disponível para desfazer.")
            }
        }
    }

    fun restoreSnapshotById(backupId: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val restored = historyRepository.restoreBackupById(backupId)
            if (restored != null) {
                recordSystemLog(
                    action = "Snapshot Restaurado",
                    details = "Restaurado snapshot selecionado: ${restored.label}",
                    transferId = restored.transferId,
                )
                feedbackService.trigger(FeedbackTone.OK)
                onResult("Snapshot restaurado: ${restored.label}")
            } else {
                onResult("Snapshot não encontrado.")
            }
        }
    }

    private suspend fun recordSystemLog(
        action: String,
        details: String,
        transferId: String = "sistema",
    ) {
        auditRepository.recordLog(
            AuditLogEntry(
                id = UUID.randomUUID().toString(),
                transferId = transferId,
                action = action,
                details = details,
                source = "sistema",
            ),
        )
    }

    class Factory(
        private val settingsRepository: SettingsRepository,
        private val transferRepository: TransferRepository,
        private val historyRepository: HistoryRepository,
        private val catalogRepository: CatalogRepository,
        private val auditRepository: AuditRepository,
        private val feedbackService: FeedbackService,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                settingsRepository = settingsRepository,
                transferRepository = transferRepository,
                historyRepository = historyRepository,
                catalogRepository = catalogRepository,
                auditRepository = auditRepository,
                feedbackService = feedbackService,
            ) as T
        }
    }
}
