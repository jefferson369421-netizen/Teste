package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.utils.TextNormalizer
import com.example.domain.entities.AuditLogEntry
import com.example.domain.entities.SnapshotBackup
import com.example.domain.entities.VariationAlert
import com.example.ui.theme.LocalAppSemanticColors
import com.example.ui.widgets.TwoStepGuardDialog

private sealed interface AuditGuardAction {
    data object ClearLogs : AuditGuardAction
    data object ClearAlerts : AuditGuardAction
    data object UndoLastSnapshot : AuditGuardAction
    data class RestoreSpecificSnapshot(val backupId: String, val label: String) : AuditGuardAction
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditLogsScreen(
    logs: List<AuditLogEntry>,
    variationAlerts: List<VariationAlert>,
    backups: List<SnapshotBackup>,
    validatePassword: (String) -> Boolean,
    onChangePassword: (String) -> Boolean,
    onUndoLastBackup: () -> Unit,
    onRestoreSnapshotById: (String) -> Unit,
    onClearLogs: () -> Unit,
    onClearAlerts: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var pendingGuardAction by remember { mutableStateOf<AuditGuardAction?>(null) }
    val semantic = LocalAppSemanticColors.current

    when (val action = pendingGuardAction) {
        AuditGuardAction.ClearLogs -> {
            TwoStepGuardDialog(
                title = "Limpar Logs de Auditoria",
                warningMessage = "Todos os ${logs.size} registros de auditoria serão apagados permanentemente.",
                confirmActionLabel = "Confirmar Limpeza",
                validatePassword = validatePassword,
                onChangePassword = onChangePassword,
                onConfirmed = {
                    pendingGuardAction = null
                    onClearLogs()
                },
                onDismiss = { pendingGuardAction = null },
            )
        }
        AuditGuardAction.ClearAlerts -> {
            TwoStepGuardDialog(
                title = "Limpar Alertas de Variação",
                warningMessage = "Todos os ${variationAlerts.size} alertas de variação registrados serão apagados.",
                confirmActionLabel = "Confirmar Limpeza",
                validatePassword = validatePassword,
                onChangePassword = onChangePassword,
                onConfirmed = {
                    pendingGuardAction = null
                    onClearAlerts()
                },
                onDismiss = { pendingGuardAction = null },
            )
        }
        AuditGuardAction.UndoLastSnapshot -> {
            TwoStepGuardDialog(
                title = "Desfazer Último Snapshot",
                warningMessage = "A lista atual da conferência será revertida para o snapshot mais recente.",
                confirmActionLabel = "Reverter Snapshot",
                validatePassword = validatePassword,
                onChangePassword = onChangePassword,
                onConfirmed = {
                    pendingGuardAction = null
                    onUndoLastBackup()
                },
                onDismiss = { pendingGuardAction = null },
            )
        }
        is AuditGuardAction.RestoreSpecificSnapshot -> {
            TwoStepGuardDialog(
                title = "Restaurar Snapshot Selecionado",
                warningMessage = "Deseja substituir os itens atuais pelo estado \"${action.label}\"?",
                confirmActionLabel = "Restaurar Agora",
                validatePassword = validatePassword,
                onChangePassword = onChangePassword,
                onConfirmed = {
                    pendingGuardAction = null
                    onRestoreSnapshotById(action.backupId)
                },
                onDismiss = { pendingGuardAction = null },
            )
        }
        null -> Unit
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Auditoria, Alertas e Snapshots") },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("audit_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                        )
                    }
                },
            )
        },
        modifier = modifier.testTag("screen_audit_logs"),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
            ) {
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Auditoria (${logs.size})") },
                        modifier = Modifier.testTag("audit_tab_logs"),
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Variações (${variationAlerts.size})") },
                        modifier = Modifier.testTag("audit_tab_variations"),
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Desfazer (${backups.size})") },
                        modifier = Modifier.testTag("audit_tab_backups"),
                    )
                }

                when (selectedTab) {
                    0 -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            OutlinedButton(
                                onClick = { pendingGuardAction = AuditGuardAction.ClearLogs },
                                enabled = logs.isNotEmpty(),
                                modifier = Modifier.testTag("clear_audit_logs_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = "Limpar logs",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Limpar Logs")
                            }
                        }
                        if (logs.isEmpty()) {
                            EmptyAuditState("Nenhum registro de auditoria ainda.")
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(logs, key = { it.id }) { log ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = log.action,
                                                    style = MaterialTheme.typography.titleMedium,
                                                )
                                                Text(
                                                    text = TextNormalizer.formatDateTimeBr(log.createdAtMillis),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Text(
                                                text = log.details,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                            ) {
                                                Text(
                                                    text = "Origem: ${log.source}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            OutlinedButton(
                                onClick = { pendingGuardAction = AuditGuardAction.ClearAlerts },
                                enabled = variationAlerts.isNotEmpty(),
                                modifier = Modifier.testTag("clear_variation_alerts_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = "Limpar alertas",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Limpar Alertas")
                            }
                        }
                        if (variationAlerts.isEmpty()) {
                            EmptyAuditState("Nenhum alerta de variação registrado.")
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(variationAlerts, key = { it.id }) { alert ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.Top,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Warning,
                                                contentDescription = "Alerta de variação",
                                                tint = semantic.warning,
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = alert.description,
                                                    style = MaterialTheme.typography.titleMedium,
                                                )
                                                Text(
                                                    text = "Categoria: ${alert.detectedCategory}" +
                                                        (alert.confirmedVariation?.let { " • Confirmada: $it" } ?: ""),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            FilledTonalButton(
                                onClick = { pendingGuardAction = AuditGuardAction.UndoLastSnapshot },
                                enabled = backups.isNotEmpty(),
                                modifier = Modifier.testTag("undo_last_snapshot_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = "Desfazer último snapshot",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Desfazer Último")
                            }
                        }
                        if (backups.isEmpty()) {
                            EmptyAuditState("Snapshots automáticos (até 15 por sessão) aparecerão aqui durante a conferência.")
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(backups, key = { it.id }) { backup ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    text = backup.label,
                                                    style = MaterialTheme.typography.titleMedium,
                                                )
                                                Text(
                                                    text = TextNormalizer.formatDateTimeBr(backup.createdAtMillis),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    pendingGuardAction = AuditGuardAction.RestoreSpecificSnapshot(
                                                        backupId = backup.id,
                                                        label = backup.label,
                                                    )
                                                },
                                                modifier = Modifier.testTag("restore_snapshot_${backup.id}"),
                                            ) {
                                                Text("Restaurar")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyAuditState(message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.FactCheck,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            modifier = Modifier.size(48.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
