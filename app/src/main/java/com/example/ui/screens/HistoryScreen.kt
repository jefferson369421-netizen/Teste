package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.AppConfig
import com.example.core.utils.WhatsAppFormatter
import com.example.core.utils.WhatsAppReportScope
import com.example.ui.controllers.HistoryPeriodFilter
import com.example.ui.controllers.HistorySessionRow
import com.example.ui.controllers.HistoryUiState
import com.example.ui.theme.LocalAppSemanticColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    uiState: HistoryUiState,
    contentPadding: PaddingValues,
    onSearchQueryChange: (String) -> Unit,
    onSelectPeriod: (HistoryPeriodFilter) -> Unit,
    onSelectDestination: (String) -> Unit,
    onSelectResponsible: (String) -> Unit,
    onClearFilters: () -> Unit,
    onArchiveActiveSnapshot: () -> Unit,
    onOpenReadOnly: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showDestMenu by remember { mutableStateOf(false) }
    var showRespMenu by remember { mutableStateOf(false) }
    var pendingDeleteRow by remember { mutableStateOf<HistorySessionRow?>(null) }

    pendingDeleteRow?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteRow = null },
            title = { Text("Remover do Histórico") },
            text = {
                Text("Deseja excluir o registro \"${target.session.roomName}\" (${target.session.origin} → ${target.session.destination})?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteRow = null
                        onDeleteSession(target.session.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("history_confirm_delete_btn"),
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRow = null }) { Text("Cancelar") }
            },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .testTag("screen_history"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Histórico de Transferências",
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = "${uiState.rows.size} de ${uiState.totalSessionsCount} registro(s) • limite ${AppConfig.MAX_HISTORY_ENTRIES}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (uiState.hasActiveSession) {
                        FilledTonalButton(
                            onClick = onArchiveActiveSnapshot,
                            modifier = Modifier.testTag("history_archive_active_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Archive,
                                contentDescription = "Salvar cópia da transferência atual",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Arquivar Atual")
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Buscar por sala, filial, nº, data ou conferente...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Pesquisar histórico") },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("history_clear_search_btn"),
                            ) {
                                Icon(Icons.Filled.Clear, contentDescription = "Limpar pesquisa")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input"),
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HistoryPeriodFilter.entries.forEach { period ->
                        FilterChip(
                            selected = uiState.periodFilter == period,
                            onClick = { onSelectPeriod(period) },
                            label = { Text(period.label) },
                            modifier = Modifier.testTag("history_period_${period.name.lowercase()}"),
                        )
                    }

                    if (uiState.availableDestinations.isNotEmpty()) {
                        Box {
                            FilterChip(
                                selected = uiState.destinationFilter.isNotBlank(),
                                onClick = { showDestMenu = true },
                                leadingIcon = {
                                    Icon(Icons.Filled.Store, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = {
                                    Text(uiState.destinationFilter.ifBlank { "Destino: Todos" })
                                },
                                modifier = Modifier.testTag("history_dest_filter_btn"),
                            )
                            DropdownMenu(
                                expanded = showDestMenu,
                                onDismissRequest = { showDestMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Todos os destinos") },
                                    onClick = {
                                        onSelectDestination("")
                                        showDestMenu = false
                                    },
                                )
                                uiState.availableDestinations.forEach { dest ->
                                    DropdownMenuItem(
                                        text = { Text(dest) },
                                        onClick = {
                                            onSelectDestination(dest)
                                            showDestMenu = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.availableResponsibles.isNotEmpty()) {
                        Box {
                            FilterChip(
                                selected = uiState.responsibleFilter.isNotBlank(),
                                onClick = { showRespMenu = true },
                                leadingIcon = {
                                    Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = {
                                    Text(uiState.responsibleFilter.ifBlank { "Conferente: Todos" })
                                },
                                modifier = Modifier.testTag("history_resp_filter_btn"),
                            )
                            DropdownMenu(
                                expanded = showRespMenu,
                                onDismissRequest = { showRespMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Todos os conferentes") },
                                    onClick = {
                                        onSelectResponsible("")
                                        showRespMenu = false
                                    },
                                )
                                uiState.availableResponsibles.forEach { resp ->
                                    DropdownMenuItem(
                                        text = { Text(resp) },
                                        onClick = {
                                            onSelectResponsible(resp)
                                            showRespMenu = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    val hasFilters = uiState.searchQuery.isNotBlank() ||
                        uiState.periodFilter != HistoryPeriodFilter.ALL ||
                        uiState.destinationFilter.isNotBlank() ||
                        uiState.responsibleFilter.isNotBlank()
                    if (hasFilters) {
                        TextButton(
                            onClick = onClearFilters,
                            modifier = Modifier.testTag("history_reset_filters_btn"),
                        ) {
                            Icon(Icons.Filled.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Limpar filtros")
                        }
                    }
                }
            }

            if (uiState.rows.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp)
                        .testTag("history_empty_state"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        modifier = Modifier.size(56.dp),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Nenhuma transferência encontrada",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Inicie ou arquive transferências para acompanhar o histórico completo aqui.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("history_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(uiState.rows, key = { it.session.id }) { row ->
                        HistorySessionCard(
                            row = row,
                            onOpenReadOnly = { onOpenReadOnly(row.session.id) },
                            onShareWhatsApp = {
                                val text = WhatsAppFormatter.buildSummaryText(
                                    session = row.session,
                                    items = row.items,
                                    scope = WhatsAppReportScope.ALL,
                                )
                                WhatsAppFormatter.launchShareIntent(context, text)
                            },
                            onDelete = { pendingDeleteRow = row },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySessionCard(
    row: HistorySessionRow,
    onOpenReadOnly: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onDelete: () -> Unit,
) {
    val semantic = LocalAppSemanticColors.current
    val progress = if (row.totalItems > 0) {
        row.checkedItems.toFloat() / row.totalItems.toFloat()
    } else {
        0f
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_card_${row.session.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (row.isActiveSession) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        },
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = row.session.roomName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (row.isActiveSession) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        semantic.successContainer
                    },
                ) {
                    Text(
                        text = if (row.isActiveSession) "ATIVA" else "CONCLUÍDA",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (row.isActiveSession) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            semantic.onSuccessContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = "${row.session.origin} → ${row.session.destination.ifBlank { "Sem destino" }}" +
                    if (row.session.number.isNotBlank()) " • Nº ${row.session.number}" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            Text(
                text = "Conferente: ${row.session.responsible.ifBlank { "Não informado" }} • ${row.session.createdDate} ${row.session.createdTime}".trim(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${row.checkedItems}/${row.totalItems} conferidos",
                    style = MaterialTheme.typography.labelMedium,
                    color = semantic.success,
                )
                if (row.divergentItems > 0) {
                    Text(
                        text = "• ${row.divergentItems} diverg.",
                        style = MaterialTheme.typography.labelMedium,
                        color = semantic.warning,
                    )
                }
                if (row.criticalItems > 0) {
                    Text(
                        text = "• ${row.criticalItems} crít.",
                        style = MaterialTheme.typography.labelMedium,
                        color = semantic.critical,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onOpenReadOnly,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("history_open_readonly_${row.session.id}"),
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Somente Leitura", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onShareWhatsApp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("history_whatsapp_${row.session.id}"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Compartilhar no WhatsApp", modifier = Modifier.size(18.dp))
                }
                if (!row.isActiveSession) {
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("history_delete_${row.session.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Remover histórico",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
