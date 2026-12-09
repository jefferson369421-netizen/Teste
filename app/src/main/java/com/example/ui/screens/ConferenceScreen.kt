package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.domain.entities.FilterMode
import com.example.domain.entities.ItemStatus
import com.example.domain.entities.SortMode
import com.example.domain.entities.TransferItem
import com.example.domain.entities.TransferSession
import com.example.ui.controllers.ConferenceUiState
import com.example.ui.controllers.PendingDialogState
import com.example.ui.theme.LocalAppSemanticColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.widgets.BarcodeScannerDialog
import com.example.ui.widgets.KpiSummaryStrip
import com.example.ui.widgets.KpiTarget
import com.example.ui.widgets.ManualItemDialog
import com.example.ui.widgets.NewTransferDialog
import com.example.ui.widgets.NewTransferFormResult
import com.example.ui.widgets.SaveItemConfirmDialog
import com.example.ui.widgets.TransferItemCard
import com.example.ui.widgets.TwoStepGuardDialog
import com.example.ui.widgets.VariationAlertDialog

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConferenceScreen(
    uiState: ConferenceUiState,
    contentPadding: PaddingValues,
    onSelectTab: (Boolean) -> Unit,
    onKpiClick: (KpiTarget) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onSelectSuggestion: (TransferItem) -> Unit,
    onSelectFilter: (FilterMode) -> Unit,
    onSelectSort: (SortMode) -> Unit,
    onAdjustQty: (String, Int) -> Unit,
    onSetQty: (String, Int) -> Unit,
    onUpdateUnlockedDesc: (String, String) -> Unit,
    onRequestSaveItem: (TransferItem) -> Unit,
    onUnlockDoneItem: (TransferItem) -> Unit,
    onCancelUnlockItem: (String) -> Unit,
    onRequestMoveBackPending: (TransferItem) -> Unit,
    onConfirmVariation: (TransferItem, String, String) -> Unit,
    onConfirmSaveItem: (TransferItem) -> Unit,
    onConfirmMoveBackPending: (TransferItem) -> Unit,
    onConfirmUnlockExpiredSession: () -> Unit,
    onRequestUnlockExpiredSession: () -> Unit,
    verifyGuardPassword: (String) -> Boolean,
    changeGuardPassword: (String) -> Boolean,
    onDismissDialog: () -> Unit,
    onUndoLastAction: () -> Unit,
    onDismissTopAlertBanner: () -> Unit,
    onOpenVariationAlerts: () -> Unit,
    onOpenHistoryScreen: () -> Unit,
    onOpenImportScreen: () -> Unit,
    onUpdateRoomName: (String) -> Unit,
    onOpenNewTransferModal: (Boolean) -> Unit,
    onCloseNewTransferModal: () -> Unit,
    onSaveTransferForm: (NewTransferFormResult) -> Unit,
    onOpenManualItemModal: () -> Unit,
    onCloseManualItemModal: () -> Unit,
    onLookupBarcode: (String) -> Unit,
    onAssociateBarcodeToItem: (TransferItem, String) -> Unit,
    onAddManualItem: (String, String, String, Int, ItemStatus, Boolean) -> Unit,
    onOpenCameraScanner: () -> Unit,
    onCloseCameraScanner: () -> Unit,
    onCameraBarcodeDetected: (String, String, Boolean) -> Unit,
    onRegisterUnknownScannedBarcode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalAppSemanticColors.current
    val listState = rememberLazyListState()
    var showSortMenu by remember { mutableStateOf(false) }
    var showEditRoomDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.highlightedItemId, uiState.visibleItems) {
        val targetId = uiState.highlightedItemId ?: return@LaunchedEffect
        val idx = uiState.visibleItems.indexOfFirst { it.id == targetId }
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
        }
    }

    when (val dlg = uiState.dialogState) {
        is PendingDialogState.VariationPrompt -> {
            VariationAlertDialog(
                itemDescription = dlg.item.description,
                spec = dlg.spec,
                onConfirmVariation = { variation ->
                    onConfirmVariation(dlg.item, dlg.spec.category, variation)
                },
                onDismiss = onDismissDialog,
            )
        }
        is PendingDialogState.SaveConfirm -> {
            SaveItemConfirmDialog(
                description = dlg.item.description,
                expectedQty = dlg.item.expectedQty,
                countedQty = dlg.item.countedQty,
                onConfirm = { onConfirmSaveItem(dlg.item) },
                onDismiss = onDismissDialog,
            )
        }
        is PendingDialogState.GuardMoveBack -> {
            TwoStepGuardDialog(
                title = "Retornar para Pendentes",
                warningMessage = "Deseja mover \"${dlg.item.description}\" de volta para a fila de pendentes?",
                confirmActionLabel = "Confirmar Retorno",
                validatePassword = verifyGuardPassword,
                onChangePassword = changeGuardPassword,
                onConfirmed = { onConfirmMoveBackPending(dlg.item) },
                onDismiss = onDismissDialog,
            )
        }
        PendingDialogState.GuardUnlockSession -> {
            TwoStepGuardDialog(
                title = "Desbloquear Sala Expirada",
                warningMessage = "O tempo limite desta sala expirou. Deseja liberar a edição permanentemente?",
                confirmActionLabel = "Desbloquear Sala",
                validatePassword = verifyGuardPassword,
                onChangePassword = changeGuardPassword,
                onConfirmed = onConfirmUnlockExpiredSession,
                onDismiss = onDismissDialog,
            )
        }
        PendingDialogState.None -> Unit
    }

    if (uiState.showNewTransferDialog) {
        NewTransferDialog(
            existingSessionToEdit = if (uiState.editingCurrentSession) uiState.activeSession else null,
            onConfirm = onSaveTransferForm,
            onDismiss = onCloseNewTransferModal,
        )
    }

    if (uiState.showManualItemDialog) {
        ManualItemDialog(
            activeItems = uiState.allItems,
            lookupState = uiState.barcodeLookupState,
            initialBarcode = uiState.initialManualBarcode,
            onLookupBarcode = onLookupBarcode,
            onAssociateBarcodeToItem = onAssociateBarcodeToItem,
            onAddManualItem = onAddManualItem,
            onDismiss = onCloseManualItemModal,
        )
    }

    if (uiState.showScannerDialog) {
        BarcodeScannerDialog(
            title = "Scanner da Conferência",
            allowContinuousMode = true,
            lastFeedback = uiState.lastScanFeedback,
            onBarcodeDetected = onCameraBarcodeDetected,
            onRegisterUnknownBarcode = onRegisterUnknownScannedBarcode,
            onDismiss = onCloseCameraScanner,
        )
    }

    if (showEditRoomDialog && uiState.activeSession != null) {
        EditRoomNameDialog(
            currentName = uiState.activeSession.roomName,
            onConfirm = { newName ->
                showEditRoomDialog = false
                onUpdateRoomName(newName)
            },
            onDismiss = { showEditRoomDialog = false },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .testTag("screen_conference"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
        ) {
            val session = uiState.activeSession
            if (session != null) {
                ConferenceSessionHeader(
                    session = session,
                    totalItems = uiState.allItems.size,
                    backupCount = uiState.backupCount,
                    remainingMinutes = uiState.remainingSessionMinutes,
                    isExpired = uiState.isSessionExpired,
                    onEditRoomClick = { showEditRoomDialog = true },
                    onEditTransferClick = { onOpenNewTransferModal(true) },
                    onNewTransferClick = { onOpenNewTransferModal(false) },
                    onUndoClick = onUndoLastAction,
                    onAddItemClick = onOpenManualItemModal,
                )
            }

            if (uiState.isSessionExpired) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("expired_session_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = semantic.criticalContainer,
                    border = BorderStroke(1.dp, semantic.critical),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LockClock,
                                contentDescription = "Tempo esgotado",
                                tint = semantic.onCriticalContainer,
                            )
                            Text(
                                text = "Tempo desta sala expirou.",
                                style = MaterialTheme.typography.titleMedium,
                                color = semantic.onCriticalContainer,
                            )
                        }
                        Button(
                            onClick = onRequestUnlockExpiredSession,
                            modifier = Modifier.testTag("unlock_expired_session_btn"),
                        ) {
                            Text("Desbloquear")
                        }
                    }
                }
            }

            AnimatedVisibility(visible = uiState.variationAlertCount > 0 && !uiState.topAlertBannerDismissed) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("top_variation_alert_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = semantic.warningContainer,
                    border = BorderStroke(1.dp, semantic.warning.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Alerta de variação",
                            tint = semantic.onWarningContainer,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${uiState.variationAlertCount} alerta(s) de variação",
                                style = MaterialTheme.typography.labelLarge,
                                color = semantic.onWarningContainer,
                            )
                            if (uiState.topAlertSummary.isNotBlank()) {
                                Text(
                                    text = uiState.topAlertSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = semantic.onWarningContainer,
                                    maxLines = 1,
                                )
                            }
                        }
                        TextButton(
                            onClick = onOpenVariationAlerts,
                            modifier = Modifier.testTag("btn_open_variation_history"),
                        ) {
                            Text("Ver")
                        }
                        IconButton(
                            onClick = onDismissTopAlertBanner,
                            modifier = Modifier.testTag("btn_dismiss_top_alert"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Fechar aviso",
                                tint = semantic.onWarningContainer,
                            )
                        }
                    }
                }
            }

            if (session == null) {
                ConferenceEmptyState(
                    title = "Nenhuma transferência ativa",
                    subtitle = "Cadastre Origem, Destino e Conferente para começar uma nova conferência.",
                    primaryActionLabel = "Nova Transferência",
                    onPrimaryAction = { onOpenNewTransferModal(false) },
                    secondaryActionLabel = null,
                    onSecondaryAction = null,
                    testTag = "empty_no_session",
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiSummaryStrip(
                        metrics = uiState.kpiMetrics,
                        activeFilter = uiState.filterMode,
                        showingDoneTab = uiState.showingDoneTab,
                        onKpiClick = onKpiClick,
                    )

                    PrimaryTabRow(
                        selectedTabIndex = if (uiState.showingDoneTab) 1 else 0,
                    ) {
                        Tab(
                            selected = !uiState.showingDoneTab,
                            onClick = { onSelectTab(false) },
                            text = { Text("Pendentes (${uiState.kpiMetrics.pendingCount})") },
                            modifier = Modifier.testTag("tab_pending"),
                        )
                        Tab(
                            selected = uiState.showingDoneTab,
                            onClick = { onSelectTab(true) },
                            text = { Text("Conferidos (${uiState.kpiMetrics.doneCount})") },
                            modifier = Modifier.testTag("tab_done"),
                        )
                    }

                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Buscar por código, EAN ou produto...") },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = "Pesquisar")
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onSearchQueryChange("") },
                                        modifier = Modifier.testTag("clear_search_btn"),
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = "Limpar busca")
                                    }
                                }
                                IconButton(
                                    onClick = onSearchSubmit,
                                    modifier = Modifier.testTag("submit_search_barcode_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.QrCodeScanner,
                                        contentDescription = "Localizar código digitado ou leitor físico",
                                    )
                                }
                                IconButton(
                                    onClick = onOpenCameraScanner,
                                    modifier = Modifier.testTag("open_camera_scanner_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = "Abrir scanner pela câmera",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onPreviewKeyEvent { keyEvent ->
                                if (keyEvent.type == KeyEventType.KeyUp &&
                                    (
                                        keyEvent.key == Key.Enter ||
                                            keyEvent.key == Key.NumPadEnter ||
                                            keyEvent.key == Key.Tab
                                        ) &&
                                    uiState.searchQuery.isNotBlank()
                                ) {
                                    onSearchSubmit()
                                    true
                                } else {
                                    false
                                }
                            }
                            .testTag("conference_search_input"),
                    )

                    if (uiState.suggestions.isNotEmpty() && uiState.searchQuery.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            tonalElevation = 2.dp,
                            modifier = Modifier.testTag("search_suggestions_box"),
                        ) {
                            Column {
                                uiState.suggestions.forEachIndexed { idx, sug ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectSuggestion(sug) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = sug.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = sug.code,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    if (idx < uiState.suggestions.lastIndex) {
                                        HorizontalDivider()
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FlowRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val chips = listOf(
                                FilterMode.ALL to "Todos",
                                FilterMode.CRITICO to "Crítico",
                                FilterMode.NORMAL to "Normal",
                                FilterMode.DIFF to "Diverg.",
                            )
                            chips.forEach { (mode, label) ->
                                FilterChip(
                                    selected = uiState.filterMode == mode,
                                    onClick = { onSelectFilter(mode) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("filter_chip_${mode.name.lowercase()}"),
                                )
                            }
                        }

                        Box {
                            OutlinedButton(
                                onClick = { showSortMenu = true },
                                modifier = Modifier.testTag("sort_menu_btn"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = "Ordenar lista",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Ordenar")
                            }

                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                            ) {
                                val sortOptions = listOf(
                                    SortMode.DEFAULT to "Padrão",
                                    SortMode.LAST_DONE_TOP to "Último conferido no topo",
                                    SortMode.CRIT_FIRST to "Críticos primeiro",
                                    SortMode.NAME_ASC to "Nome (A-Z)",
                                    SortMode.CODE_ASC to "Código (A-Z)",
                                    SortMode.DIFF_FIRST to "Divergências primeiro",
                                )
                                sortOptions.forEach { (mode, label) ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (uiState.sortMode == mode) "✓ $label" else label,
                                                fontWeight = if (uiState.sortMode == mode) FontWeight.Bold else FontWeight.Normal,
                                            )
                                        },
                                        onClick = {
                                            onSelectSort(mode)
                                            showSortMenu = false
                                        },
                                        modifier = Modifier.testTag("sort_opt_${mode.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.allItems.isEmpty()) {
                    ConferenceEmptyState(
                        title = "Lista da transferência vazia",
                        subtitle = "Importe uma lista de PDF/CSV/Texto ou adicione um item avulso por EAN.",
                        primaryActionLabel = "Importar Lista",
                        onPrimaryAction = onOpenImportScreen,
                        secondaryActionLabel = "Adicionar Item Avulso",
                        onSecondaryAction = onOpenManualItemModal,
                        testTag = "empty_no_items",
                    )
                } else if (uiState.visibleItems.isEmpty()) {
                    ConferenceEmptyState(
                        title = "Nenhum item encontrado",
                        subtitle = "Tente limpar os filtros ou alterar a aba Pendentes / Conferidos.",
                        primaryActionLabel = "Limpar Filtros",
                        onPrimaryAction = {
                            onSearchQueryChange("")
                            onSelectFilter(FilterMode.ALL)
                        },
                        secondaryActionLabel = null,
                        onSecondaryAction = null,
                        testTag = "empty_filtered_items",
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("conference_item_list"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(uiState.visibleItems, key = { it.id }) { item ->
                            val canMutate = !uiState.isSessionExpired
                            TransferItemCard(
                                item = item,
                                isUnlockedForEdit = uiState.unlockedDoneItemId == item.id && canMutate,
                                isHighlighted = uiState.highlightedItemId == item.id,
                                saveButtonSize = uiState.settings.saveButtonSize,
                                saveButtonPosition = uiState.settings.saveButtonPosition,
                                saveButtonInlineWithStepper = uiState.settings.saveButtonInlineWithStepper,
                                saveButtonVerticalPosition = uiState.settings.saveButtonVerticalPosition,
                                actionButtonColor = uiState.settings.actionButtonColor,
                                applyButtonColorToStepper = uiState.settings.applyButtonColorToStepper,
                                onQuantityDelta = { delta -> if (canMutate) onAdjustQty(item.id, delta) },
                                onQuantitySet = { qty -> if (canMutate) onSetQty(item.id, qty) },
                                onDescriptionChange = { newDesc -> if (canMutate) onUpdateUnlockedDesc(item.id, newDesc) },
                                onSaveClick = { if (canMutate) onRequestSaveItem(item) },
                                onUnlockEditClick = { if (canMutate) onUnlockDoneItem(item) },
                                onCancelEditClick = { onCancelUnlockItem(item.id) },
                                onMoveBackPendingClick = { if (canMutate) onRequestMoveBackPending(item) },
                                onHistoryClick = onOpenHistoryScreen,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConferenceSessionHeader(
    session: TransferSession,
    totalItems: Int,
    backupCount: Int,
    remainingMinutes: Long?,
    isExpired: Boolean,
    onEditRoomClick: () -> Unit,
    onEditTransferClick: () -> Unit,
    onNewTransferClick: () -> Unit,
    onUndoClick: () -> Unit,
    onAddItemClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("conference_header"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onEditRoomClick)
                        .testTag("edit_room_name_trigger"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = session.roomName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Editar nome da sala",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(
                        onClick = onUndoClick,
                        enabled = backupCount > 0,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("header_undo_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Desfazer última ação",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("$backupCount")
                    }
                    FilledTonalButton(
                        onClick = onAddItemClick,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("header_add_item_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Adicionar Item Avulso",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Avulso")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${session.origin} → ${session.destination}" +
                        if (session.number.isNotBlank()) " • Nº ${session.number}" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onEditTransferClick),
                )
                TextButton(
                    onClick = onNewTransferClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("header_new_transfer_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddBox,
                        contentDescription = "Nova transferência",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Nova")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Conferente: ${session.responsible} • ${session.createdDate} ${session.createdTime}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val timerText = when {
                    isExpired -> "Expirada"
                    remainingMinutes != null -> "${remainingMinutes}m • $totalItems itens"
                    else -> "$totalItems itens"
                }
                Text(
                    text = timerText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ConferenceEmptyState(
    title: String,
    subtitle: String,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    secondaryActionLabel: String?,
    onSecondaryAction: (() -> Unit)?,
    testTag: String,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Inventory2,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
            modifier = Modifier.size(56.dp),
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(18.dp))
        Button(
            onClick = onPrimaryAction,
            modifier = Modifier
                .height(48.dp)
                .testTag("${testTag}_cta"),
            shape = RoundedCornerShape(14.dp),
        ) {
            if (primaryActionLabel.contains("Importar")) {
                Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
            }
            Text(primaryActionLabel)
        }
        if (secondaryActionLabel != null && onSecondaryAction != null) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onSecondaryAction,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("${testTag}_secondary_cta"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(secondaryActionLabel)
            }
        }
    }
}

@Composable
private fun EditRoomNameDialog(
    currentName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var roomName by remember { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Renomear Sala") },
        text = {
            OutlinedTextField(
                value = roomName,
                onValueChange = { roomName = it },
                label = { Text("Nome da Sala") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("edit_room_name_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(roomName) },
                enabled = roomName.isNotBlank(),
                modifier = Modifier.testTag("edit_room_name_confirm"),
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}
