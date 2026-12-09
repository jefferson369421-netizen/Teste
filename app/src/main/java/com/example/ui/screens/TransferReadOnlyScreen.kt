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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.example.core.utils.FuzzySearchEngine
import com.example.core.utils.WhatsAppFormatter
import com.example.core.utils.WhatsAppReportScope
import com.example.domain.entities.ConferenceState
import com.example.domain.entities.ItemStatus
import com.example.domain.entities.TransferItem
import com.example.ui.controllers.ReadOnlyTransferState
import com.example.ui.theme.LocalAppSemanticColors
import com.example.ui.theme.MonoFontFamily

private enum class ReadOnlyFilter(val label: String) {
    ALL("Todos"),
    DONE("Conferidos"),
    DIVERGENT("Divergentes"),
    CRITICAL("Críticos"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransferReadOnlyScreen(
    state: ReadOnlyTransferState,
    onCloneToEditable: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val semantic = LocalAppSemanticColors.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ReadOnlyFilter.ALL) }
    var showWhatsAppPicker by remember { mutableStateOf(false) }

    val session = state.session
    val filteredItems = remember(state.items, query, filter) {
        state.items
            .filter { item ->
                when (filter) {
                    ReadOnlyFilter.ALL -> true
                    ReadOnlyFilter.DONE -> item.conferenceState == ConferenceState.CONFERIDO
                    ReadOnlyFilter.DIVERGENT -> item.hasDivergence
                    ReadOnlyFilter.CRITICAL -> item.status == ItemStatus.CRITICO
                }
            }
            .filter { FuzzySearchEngine.matches(it, query) }
    }

    if (showWhatsAppPicker && session != null) {
        AlertDialog(
            onDismissRequest = { showWhatsAppPicker = false },
            title = { Text("Compartilhar no WhatsApp") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Escolha quais itens incluir no resumo:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    WhatsAppReportScope.entries.forEach { scope ->
                        OutlinedButton(
                            onClick = {
                                showWhatsAppPicker = false
                                val text = WhatsAppFormatter.buildSummaryText(
                                    session = session,
                                    items = state.items,
                                    scope = scope,
                                )
                                WhatsAppFormatter.launchShareIntent(context, text)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("readonly_wa_scope_${scope.name.lowercase()}"),
                        ) {
                            Text(scope.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWhatsAppPicker = false }) { Text("Fechar") }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Modo Somente-Leitura") },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("readonly_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                        )
                    }
                },
            )
        },
        modifier = modifier.testTag("screen_transfer_readonly"),
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else if (session == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text("Registro de transferência não encontrado.")
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Registro protegido somente leitura",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Text(
                                    text = "Visualização protegida (Somente Leitura). Para editar contagens, gere uma Cópia Editável.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(session.roomName, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "${session.origin} → ${session.destination}" +
                                        if (session.number.isNotBlank()) " • Nº ${session.number}" else "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Conferente: ${session.responsible.ifBlank { "Não informado" }} • ${session.createdDate} ${session.createdTime}".trim(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = onCloneToEditable,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("readonly_clone_editable_btn"),
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Salvar Cópia Editável", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { showWhatsAppPicker = true },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("readonly_share_wa_btn"),
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = "Compartilhar WhatsApp", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Filtrar itens do histórico...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("readonly_search_input"),
                        )
                    }

                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReadOnlyFilter.entries.forEach { opt ->
                                FilterChip(
                                    selected = filter == opt,
                                    onClick = { filter = opt },
                                    label = { Text(opt.label) },
                                )
                            }
                        }
                    }

                    items(filteredItems, key = { it.id }) { item ->
                        ReadOnlyItemCard(item = item)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadOnlyItemCard(item: TransferItem) {
    val semantic = LocalAppSemanticColors.current
    val isDone = item.conferenceState == ConferenceState.CONFERIDO
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                item.status == ItemStatus.CRITICO -> semantic.critical.copy(alpha = 0.6f)
                isDone && item.difference != 0 -> semantic.warning.copy(alpha = 0.6f)
                isDone -> semantic.success.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            },
        ),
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
                Text(
                    text = item.code.ifBlank { "SEM CÓD." },
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.primary,
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when {
                        !isDone -> MaterialTheme.colorScheme.surfaceVariant
                        item.difference != 0 -> semantic.warningContainer
                        else -> semantic.successContainer
                    },
                ) {
                    val label = when {
                        !isDone -> "Pendente"
                        item.difference > 0 -> "Divergência +${item.difference}"
                        item.difference < 0 -> "Divergência ${item.difference}"
                        else -> "Conferido OK"
                    }
                    val fg = when {
                        !isDone -> MaterialTheme.colorScheme.onSurfaceVariant
                        item.difference != 0 -> semantic.onWarningContainer
                        else -> semantic.onSuccessContainer
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = fg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = item.description,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Esperado: ${item.expectedQty}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Contado: ${item.countedQty}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (!item.variationNote.isNullOrBlank()) {
                Text(
                    text = "Variação: ${item.variationNote}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
