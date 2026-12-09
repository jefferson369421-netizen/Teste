package com.example.ui.widgets

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.utils.TextNormalizer
import com.example.domain.entities.ActionButtonColor
import com.example.domain.entities.ConferenceState
import com.example.domain.entities.ItemStatus
import com.example.domain.entities.SaveButtonPosition
import com.example.domain.entities.SaveButtonSize
import com.example.domain.entities.SaveButtonVerticalPosition
import com.example.domain.entities.TransferItem
import com.example.ui.theme.LocalAppSemanticColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.resolveButtonColorPair
import com.example.ui.theme.resolveStepperTonalPair

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransferItemCard(
    item: TransferItem,
    isUnlockedForEdit: Boolean,
    isHighlighted: Boolean,
    saveButtonSize: SaveButtonSize,
    saveButtonPosition: SaveButtonPosition,
    saveButtonInlineWithStepper: Boolean = true,
    saveButtonVerticalPosition: SaveButtonVerticalPosition = if (saveButtonInlineWithStepper) {
        SaveButtonVerticalPosition.INLINE
    } else {
        SaveButtonVerticalPosition.BOTTOM
    },
    actionButtonColor: ActionButtonColor = ActionButtonColor.GREEN,
    applyButtonColorToStepper: Boolean = false,
    onQuantityDelta: (Int) -> Unit,
    onQuantitySet: (Int) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onUnlockEditClick: () -> Unit,
    onCancelEditClick: () -> Unit,
    onMoveBackPendingClick: () -> Unit,
    onHistoryClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalAppSemanticColors.current
    val (btnContainerColor, btnContentColor) = resolveButtonColorPair(actionButtonColor)
    val (stepperContainer, stepperContent) = if (applyButtonColorToStepper) {
        resolveStepperTonalPair(actionButtonColor)
    } else {
        null to null
    }
    val isDone = item.conferenceState == ConferenceState.CONFERIDO
    val isEditable = !isDone || isUnlockedForEdit

    val borderColor by animateColorAsState(
        targetValue = when {
            isHighlighted -> MaterialTheme.colorScheme.primary
            item.status == ItemStatus.CRITICO -> semantic.critical.copy(alpha = 0.7f)
            isDone && item.difference != 0 -> semantic.warning.copy(alpha = 0.7f)
            isDone -> semantic.success.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        },
        label = "item_card_border",
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("item_card_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isHighlighted) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        border = BorderStroke(
            width = if (isHighlighted) 2.dp else 1.2.dp,
            color = borderColor,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isHighlighted) 4.dp else 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                if (isDone && isUnlockedForEdit) {
                    OutlinedTextField(
                        value = item.description,
                        onValueChange = { onDescriptionChange(TextNormalizer.normalizeUpperDescription(it)) },
                        label = { Text("Descrição (caixa alta)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                            .testTag("desc_input_${item.id}"),
                    )
                } else {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (item.status == ItemStatus.CRITICO) {
                        StatusBadge(
                            text = "CRÍTICO",
                            bg = semantic.criticalContainer,
                            fg = semantic.onCriticalContainer,
                        )
                    } else {
                        StatusBadge(
                            text = "NORMAL",
                            bg = MaterialTheme.colorScheme.surfaceVariant,
                            fg = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (isDone) {
                        val diff = item.difference
                        if (diff != 0) {
                            val sign = if (diff > 0) "+$diff" else diff.toString()
                            StatusBadge(
                                text = "Div: $sign",
                                bg = semantic.warningContainer,
                                fg = semantic.onWarningContainer,
                            )
                        } else {
                            StatusBadge(
                                text = "OK",
                                bg = semantic.successContainer,
                                fg = semantic.onSuccessContainer,
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MetaChip(label = "Cód: ${item.code}", isMono = true)
                if (item.barcodes.isNotEmpty()) {
                    MetaChip(label = "EAN: ${item.barcodes.first()}", isMono = true)
                }
                MetaChip(label = "Matriz: ${item.stockOrigin}")
                MetaChip(label = "Filial: ${item.stockDestination}")
                MetaChip(label = "Enviar: ${item.expectedQty}", emphasize = true)
                if (item.isOutOfList) {
                    StatusBadge(
                        text = "FORA DA LISTA",
                        bg = semantic.warningContainer,
                        fg = semantic.onWarningContainer,
                    )
                }
                if (!item.variationNote.isNullOrBlank()) {
                    StatusBadge(
                        text = "Var: ${item.variationNote}",
                        bg = MaterialTheme.colorScheme.primaryContainer,
                        fg = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            val saveHeight = when (saveButtonSize) {
                SaveButtonSize.COMPACT -> 48.dp
                SaveButtonSize.NORMAL -> 52.dp
                SaveButtonSize.LARGE -> 58.dp
            }

            val actionAlignment = when (saveButtonPosition) {
                SaveButtonPosition.LEFT -> Alignment.CenterStart
                SaveButtonPosition.CENTER -> Alignment.Center
                SaveButtonPosition.RIGHT -> Alignment.CenterEnd
            }

            val showInlinePrimary = saveButtonVerticalPosition == SaveButtonVerticalPosition.INLINE &&
                (!isDone || !isUnlockedForEdit)
            val showTopPrimary = saveButtonVerticalPosition == SaveButtonVerticalPosition.TOP &&
                (!isDone || !isUnlockedForEdit)
            val showBottomActions = saveButtonVerticalPosition == SaveButtonVerticalPosition.BOTTOM ||
                (isDone && isUnlockedForEdit)

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (showTopPrimary) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = actionAlignment,
                    ) {
                        PrimaryCardActionButton(
                            itemId = item.id,
                            isDone = isDone,
                            saveHeight = saveHeight,
                            stretchFullWidth = !isDone && saveButtonSize == SaveButtonSize.LARGE,
                            compactPadding = false,
                            containerColor = btnContainerColor,
                            contentColor = btnContentColor,
                            onSaveClick = onSaveClick,
                            onUnlockEditClick = onUnlockEditClick,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QuantityStepper(
                        quantity = item.countedQty,
                        enabled = isEditable,
                        onDecrement = { onQuantityDelta(-1) },
                        onIncrement = { onQuantityDelta(1) },
                        onQuantityChange = onQuantitySet,
                        itemId = item.id,
                        buttonContainerColor = stepperContainer,
                        buttonContentColor = stepperContent,
                    )

                    if (showInlinePrimary) {
                        PrimaryCardActionButton(
                            itemId = item.id,
                            isDone = isDone,
                            saveHeight = saveHeight,
                            stretchFullWidth = false,
                            compactPadding = true,
                            containerColor = btnContainerColor,
                            contentColor = btnContentColor,
                            onSaveClick = onSaveClick,
                            onUnlockEditClick = onUnlockEditClick,
                        )
                    } else if (onHistoryClick != null) {
                        TextButton(
                            onClick = onHistoryClick,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("history_item_btn_${item.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = "Ver histórico",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Histórico")
                        }
                    }
                }

                if (showInlinePrimary && onHistoryClick != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            onClick = onHistoryClick,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("history_item_btn_${item.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = "Ver histórico",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Histórico")
                        }
                    }
                }

                if (showBottomActions) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = actionAlignment,
                    ) {
                        if (!isDone || !isUnlockedForEdit) {
                            PrimaryCardActionButton(
                                itemId = item.id,
                                isDone = isDone,
                                saveHeight = saveHeight,
                                stretchFullWidth = !isDone && saveButtonSize == SaveButtonSize.LARGE,
                                compactPadding = false,
                                containerColor = btnContainerColor,
                                contentColor = btnContentColor,
                                onSaveClick = onSaveClick,
                                onUnlockEditClick = onUnlockEditClick,
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onCancelEditClick,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("cancel_edit_btn_${item.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Cancelar edição",
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text("Cancelar")
                                }
                                OutlinedButton(
                                    onClick = onMoveBackPendingClick,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("back_pending_btn_${item.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Undo,
                                        contentDescription = "Voltar para pendentes",
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text("Voltar")
                                }
                                Button(
                                    onClick = onSaveClick,
                                    modifier = Modifier
                                        .heightIn(min = saveHeight)
                                        .testTag("save_unlocked_btn_${item.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = btnContainerColor,
                                        contentColor = btnContentColor,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Salvar alteração",
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text("Salvar")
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
private fun PrimaryCardActionButton(
    itemId: String,
    isDone: Boolean,
    saveHeight: Dp,
    stretchFullWidth: Boolean,
    compactPadding: Boolean,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    onSaveClick: () -> Unit,
    onUnlockEditClick: () -> Unit,
) {
    val contentPad = if (compactPadding) {
        PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    } else {
        ButtonDefaults.ContentPadding
    }
    if (!isDone) {
        Button(
            onClick = onSaveClick,
            contentPadding = contentPad,
            modifier = Modifier
                .heightIn(min = saveHeight)
                .let { if (stretchFullWidth) it.fillMaxWidth() else it }
                .testTag("save_item_btn_$itemId"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = containerColor,
                contentColor = contentColor,
            ),
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Salvar conferência do item",
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text("Salvar", maxLines = 1)
        }
    } else {
        FilledTonalButton(
            onClick = onUnlockEditClick,
            contentPadding = contentPad,
            modifier = Modifier
                .heightIn(min = saveHeight)
                .testTag("edit_item_btn_$itemId"),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "Item bloqueado, tocar para editar",
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.size(4.dp))
            Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.size(4.dp))
            Text("Editar", maxLines = 1)
        }
    }
}

@Composable
private fun StatusBadge(
    text: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun MetaChip(
    label: String,
    isMono: Boolean = false,
    emphasize: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (emphasize) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
    ) {
        Text(
            text = label,
            style = if (isMono) {
                MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily)
            } else {
                MaterialTheme.typography.labelMedium
            },
            color = if (emphasize) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
