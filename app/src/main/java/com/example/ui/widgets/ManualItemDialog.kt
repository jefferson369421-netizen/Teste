package com.example.ui.widgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.utils.FuzzySearchEngine
import com.example.domain.entities.EanCatalogEntry
import com.example.domain.entities.ItemStatus
import com.example.domain.entities.TransferItem
import com.example.ui.theme.LocalAppSemanticColors
import com.example.ui.theme.MonoFontFamily

sealed interface BarcodeLookupState {
    data object Idle : BarcodeLookupState
    data class MatchedInSession(val item: TransferItem) : BarcodeLookupState
    data class MatchedInCatalog(val entry: EanCatalogEntry) : BarcodeLookupState
    data class UnknownCanAssociate(val barcode: String) : BarcodeLookupState
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManualItemDialog(
    activeItems: List<TransferItem>,
    lookupState: BarcodeLookupState,
    initialBarcode: String = "",
    onLookupBarcode: (String) -> Unit,
    onAssociateBarcodeToItem: (TransferItem, String) -> Unit,
    onAddManualItem: (
        code: String,
        barcode: String,
        description: String,
        qty: Int,
        status: ItemStatus,
        isOutOfList: Boolean,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val semantic = LocalAppSemanticColors.current

    var barcode by remember(initialBarcode) { mutableStateOf(initialBarcode) }
    var code by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var status by remember { mutableStateOf(ItemStatus.NORMAL) }
    var isOutOfList by remember { mutableStateOf(true) }
    var showInlineScanner by remember { mutableStateOf(false) }

    LaunchedEffect(initialBarcode) {
        if (initialBarcode.isNotBlank()) {
            onLookupBarcode(initialBarcode)
        }
    }

    if (showInlineScanner) {
        BarcodeScannerDialog(
            title = "Bipar EAN para Item Avulso",
            allowContinuousMode = false,
            onBarcodeDetected = { scanned, _, _ ->
                barcode = scanned
                showInlineScanner = false
                onLookupBarcode(scanned)
            },
            onDismiss = { showInlineScanner = false },
        )
    }

    LaunchedEffect(lookupState) {
        when (lookupState) {
            is BarcodeLookupState.MatchedInCatalog -> {
                code = lookupState.entry.itemCode
                description = lookupState.entry.description
            }
            is BarcodeLookupState.MatchedInSession -> {
                code = lookupState.item.code
                description = lookupState.item.description
            }
            else -> Unit
        }
    }

    val matchingSuggestions = remember(description, activeItems, lookupState) {
        if (description.isBlank() && lookupState !is BarcodeLookupState.UnknownCanAssociate) {
            emptyList()
        } else if (description.isBlank()) {
            activeItems.take(5)
        } else {
            activeItems.filter { FuzzySearchEngine.matches(it, description) }.take(5)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.Filled.AddShoppingCart,
                contentDescription = "Item Avulso e Catálogo EAN",
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(
                text = "Item Avulso & Catálogo EAN",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = barcode,
                        onValueChange = { barcode = it },
                        label = { Text("Código de Barras / EAN") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (barcode.isNotBlank()) onLookupBarcode(barcode.trim()) },
                                    modifier = Modifier.testTag("manual_lookup_ean_btn"),
                                ) {
                                    Icon(Icons.Filled.Search, contentDescription = "Buscar EAN no catálogo")
                                }
                                IconButton(
                                    onClick = { showInlineScanner = true },
                                    modifier = Modifier.testTag("manual_scan_ean_btn"),
                                ) {
                                    Icon(Icons.Filled.QrCodeScanner, contentDescription = "Ler código pela câmera")
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .onPreviewKeyEvent { keyEvent ->
                                if (keyEvent.type == KeyEventType.KeyUp &&
                                    (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter) &&
                                    barcode.isNotBlank()
                                ) {
                                    onLookupBarcode(barcode.trim())
                                    true
                                } else {
                                    false
                                }
                            }
                            .testTag("manual_ean_input"),
                    )
                }

                // Feedback da busca EAN
                when (lookupState) {
                    is BarcodeLookupState.MatchedInSession -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = semantic.successContainer,
                        ) {
                            Text(
                                text = "Encontrado na lista atual: ${lookupState.item.description}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = semantic.onSuccessContainer,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                    is BarcodeLookupState.MatchedInCatalog -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "EAN reconhecido do Catálogo salvo: ${lookupState.entry.description}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                    is BarcodeLookupState.UnknownCanAssociate -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = semantic.warningContainer,
                        ) {
                            Text(
                                text = "EAN ${lookupState.barcode} desconhecido. Associe a um item abaixo ou salve como item avulso no catálogo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = semantic.onWarningContainer,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                    BarcodeLookupState.Idle -> Unit
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrição do Produto *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("manual_desc_input"),
                )

                // Sugestões para associar EAN desconhecido a item existente
                AnimatedVisibility(visible = barcode.isNotBlank() && matchingSuggestions.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = "Vincular EAN \"$barcode\" a item existente:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                            matchingSuggestions.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onAssociateBarcodeToItem(item, barcode.trim()) }
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = "Cód: ${item.code}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onAssociateBarcodeToItem(item, barcode.trim()) },
                                        modifier = Modifier.testTag("associate_ean_${item.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Link,
                                            contentDescription = "Vincular EAN",
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text("Vincular")
                                    }
                                }
                                if (idx < matchingSuggestions.lastIndex) {
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Código Interno") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("manual_code_input"),
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Qtd.") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.7f).testTag("manual_qty_input"),
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = status == ItemStatus.NORMAL,
                        onClick = { status = ItemStatus.NORMAL },
                        label = { Text("Normal") },
                        modifier = Modifier.testTag("manual_status_normal"),
                    )
                    FilterChip(
                        selected = status == ItemStatus.CRITICO,
                        onClick = { status = ItemStatus.CRITICO },
                        label = { Text("Crítico") },
                        modifier = Modifier.testTag("manual_status_critico"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Marcar como Fora da Lista (Avulso)",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = isOutOfList,
                        onCheckedChange = { isOutOfList = it },
                        modifier = Modifier.testTag("manual_out_of_list_switch"),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = qtyText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    onAddManualItem(
                        code.trim(),
                        barcode.trim(),
                        description.trim(),
                        qty,
                        status,
                        isOutOfList,
                    )
                },
                enabled = description.isNotBlank(),
                modifier = Modifier.testTag("manual_add_confirm_btn"),
            ) {
                Text("Adicionar Item")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("manual_cancel_btn"),
            ) {
                Text("Fechar")
            }
        },
        modifier = Modifier.testTag("manual_item_dialog"),
    )
}
