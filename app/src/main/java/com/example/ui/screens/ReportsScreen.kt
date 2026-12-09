package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.core.utils.WhatsAppFormatter
import com.example.core.utils.WhatsAppReportScope
import com.example.domain.entities.ConferenceState
import com.example.domain.entities.ItemStatus
import com.example.ui.controllers.MainUiState
import com.example.ui.theme.LocalAppSemanticColors
import com.example.ui.widgets.ConferenceAccuracyDonutChart
import com.example.ui.widgets.SessionComparisonBarChart
import kotlin.math.abs

@Composable
fun ReportsScreen(
    uiState: MainUiState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val semantic = LocalAppSemanticColors.current
    val session = uiState.activeSession
    val activeItems = uiState.analytics.activeItems
    var showWhatsAppDialog by remember { mutableStateOf(false) }

    val activeDivergences = remember(activeItems) {
        activeItems
            .filter { it.hasDivergence }
            .sortedByDescending { abs(it.difference) }
    }
    val activeCriticals = remember(activeItems) {
        activeItems.filter { it.status == ItemStatus.CRITICO }
    }

    if (showWhatsAppDialog && session != null) {
        AlertDialog(
            onDismissRequest = { showWhatsAppDialog = false },
            title = { Text("Enviar Relatório WhatsApp") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WhatsAppReportScope.entries.forEach { scope ->
                        OutlinedButton(
                            onClick = {
                                showWhatsAppDialog = false
                                val msg = WhatsAppFormatter.buildSummaryText(
                                    session = session,
                                    items = activeItems,
                                    scope = scope,
                                )
                                WhatsAppFormatter.launchShareIntent(context, msg)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reports_wa_${scope.name.lowercase()}"),
                        ) {
                            Text(scope.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWhatsAppDialog = false }) { Text("Fechar") }
            },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .testTag("screen_reports"),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Relatórios e Análises",
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = if (session != null) {
                                "Sessão atual: ${session.roomName} (${activeItems.size} itens)"
                            } else {
                                "Resumo consolidado de todas as transferências"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (session != null) {
                        Button(
                            onClick = { showWhatsAppDialog = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("reports_share_wa_btn"),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("WhatsApp")
                        }
                    }
                }
            }

            item {
                val activeOk = activeItems.count { it.conferenceState == ConferenceState.CONFERIDO && it.difference == 0 }
                val activeDiv = activeItems.count { it.hasDivergence }
                val activePend = activeItems.count { it.conferenceState == ConferenceState.PENDENTE }
                val activeChecked = activeOk + activeDiv
                val activeAccuracy = if (activeChecked > 0) ((activeOk * 100f) / activeChecked).toInt() else 100

                ConferenceAccuracyDonutChart(
                    checkedOkCount = if (session != null) activeOk else uiState.analytics.checkedOkCount,
                    divergentCount = if (session != null) activeDiv else uiState.analytics.divergentCount,
                    pendingCount = if (session != null) activePend else uiState.analytics.pendingCount,
                    accuracyPercent = if (session != null) activeAccuracy else uiState.analytics.accuracyPercent,
                )
            }

            item {
                SessionComparisonBarChart(points = uiState.analytics.recentSessions)
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Exportações em PDF, Planilha Excel (.xlsx), CSV, JSON e Cópia Linha-a-Linha serão habilitadas na Etapa 11.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            if (activeDivergences.isNotEmpty()) {
                item {
                    Text(
                        text = "Divergências da Sessão Atual (${activeDivergences.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = semantic.warning,
                    )
                }
                items(activeDivergences, key = { "div_${it.id}" }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.description, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Cód: ${item.code} • Esperado: ${item.expectedQty} | Contado: ${item.countedQty}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = semantic.warningContainer,
                            ) {
                                val sign = if (item.difference > 0) "+${item.difference}" else item.difference.toString()
                                Text(
                                    text = sign,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.onWarningContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (activeCriticals.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = semantic.critical, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Monitoramento Crítico (${activeCriticals.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = semantic.critical,
                        )
                    }
                }
                items(activeCriticals, key = { "crit_${it.id}" }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.description, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Status: ${if (item.conferenceState == ConferenceState.CONFERIDO) "Conferido" else "Pendente"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "${item.countedQty}/${item.expectedQty}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}
