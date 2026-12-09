package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.SmartButton
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.services.FeedbackTone
import com.example.domain.entities.ActionButtonColor
import com.example.domain.entities.AppSettings
import com.example.domain.entities.ConferenceState
import com.example.domain.entities.ItemStatus
import com.example.domain.entities.SaveButtonPosition
import com.example.domain.entities.SaveButtonSize
import com.example.domain.entities.SaveButtonVerticalPosition
import com.example.domain.entities.ThemeMode
import com.example.domain.entities.ThemePalette
import com.example.domain.entities.TransferItem
import com.example.ui.theme.PaletteSeeds
import com.example.ui.theme.resolveButtonColorPair
import com.example.ui.widgets.SaveItemConfirmDialog
import com.example.ui.widgets.TransferItemCard
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettingsScreen(
    settings: AppSettings,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectPalette: (ThemePalette) -> Unit,
    onAdjustFontScale: (Float) -> Unit,
    onResetFontScale: () -> Unit,
    onSelectSaveButtonSize: (SaveButtonSize) -> Unit,
    onSelectSaveButtonPosition: (SaveButtonPosition) -> Unit,
    onSelectSaveButtonVerticalPosition: (SaveButtonVerticalPosition) -> Unit,
    onSelectActionButtonColor: (ActionButtonColor) -> Unit,
    onSetApplyButtonColorToStepper: (Boolean) -> Unit,
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetVibrationEnabled: (Boolean) -> Unit,
    onTestFeedback: (FeedbackTone, String) -> Unit,
    onOpenSoundSettings: () -> Unit,
    onReplayOnboarding: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val fontPercent = (settings.fontScale * 100f).roundToInt()

    // Estado interativo apenas para a pré-visualização ao vivo do TransferItemCard
    var previewQty by remember { mutableIntStateOf(24) }
    var previewDone by remember { mutableStateOf(false) }
    var previewUnlocked by remember { mutableStateOf(false) }
    var previewDesc by remember { mutableStateOf("REFRIG. COCA COLA LATA 350ML") }
    var showPreviewConfirm by remember { mutableStateOf(false) }

    val previewItem = TransferItem(
        id = "preview_1",
        transferId = "preview",
        code = "10482",
        barcodes = listOf("7894900010015"),
        description = previewDesc,
        stockOrigin = 120,
        stockDestination = 18,
        expectedQty = 24,
        countedQty = previewQty,
        status = ItemStatus.CRITICO,
        conferenceState = if (previewDone) ConferenceState.CONFERIDO else ConferenceState.PENDENTE,
    )

    if (showPreviewConfirm) {
        SaveItemConfirmDialog(
            description = previewItem.description,
            expectedQty = previewItem.expectedQty,
            countedQty = previewItem.countedQty,
            onConfirm = {
                previewDone = true
                previewUnlocked = false
                showPreviewConfirm = false
                onTestFeedback(FeedbackTone.OK, "Prévia salva com sucesso.")
            },
            onDismiss = { showPreviewConfirm = false },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag("screen_settings"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Aparência e Personalização",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )

            // Seletor de Modo Claro / Escuro / Sistema
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SettingsBrightness,
                            contentDescription = "Tema do aplicativo",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Tema de Exibição",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }

                    val modes = listOf(
                        Triple(ThemeMode.DARK, "Escuro", Icons.Filled.DarkMode),
                        Triple(ThemeMode.LIGHT, "Claro", Icons.Filled.LightMode),
                        Triple(ThemeMode.SYSTEM, "Sistema", Icons.Filled.SettingsBrightness),
                    )
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_mode_selector"),
                    ) {
                        modes.forEachIndexed { index, (mode, label, icon) ->
                            SegmentedButton(
                                selected = settings.themeMode == mode,
                                onClick = { onSelectThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                                icon = {
                                    SegmentedButtonDefaults.Icon(active = settings.themeMode == mode) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Seletor das 9 Paletas
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = "Paletas de cores",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Paleta de Cores (9 opções)",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }

                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("palette_grid"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ThemePalette.entries.forEach { palette ->
                            val seed = PaletteSeeds.forPalette(palette)
                            val selected = settings.palette == palette
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                },
                                border = if (selected) {
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectPalette(palette) }
                                    .testTag("palette_chip_${palette.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(seed.primaryDark),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selecionada",
                                                tint = seed.onPrimaryDark,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = palette.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Controle de Tamanho da Fonte + Botão Salvar
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FormatSize,
                            contentDescription = "Tamanho da fonte",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Tamanho da Fonte",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalButton(
                            onClick = { onAdjustFontScale(-0.05f) },
                            enabled = settings.fontScale > 0.86f,
                            modifier = Modifier.testTag("font_decrease_button"),
                        ) {
                            Text("A−")
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "$fontPercent%",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.testTag("font_scale_label"),
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = { onAdjustFontScale(0.05f) },
                            enabled = settings.fontScale < 1.34f,
                            modifier = Modifier.testTag("font_increase_button"),
                        ) {
                            Text("A+")
                        }

                        OutlinedButton(
                            onClick = onResetFontScale,
                            modifier = Modifier.testTag("font_reset_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Restaurar fonte padrão",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SmartButton,
                            contentDescription = "Personalizar botão Salvar",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Botão Salvar nos Cartões",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }

                    val sizeOptions = listOf(
                        SaveButtonSize.COMPACT to "Compacto",
                        SaveButtonSize.NORMAL to "Normal",
                        SaveButtonSize.LARGE to "Grande",
                    )
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_size_selector"),
                    ) {
                        sizeOptions.forEachIndexed { index, (size, label) ->
                            SegmentedButton(
                                selected = settings.saveButtonSize == size,
                                onClick = { onSelectSaveButtonSize(size) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = sizeOptions.size),
                                modifier = Modifier.testTag("save_size_${size.name.lowercase()}"),
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }

                    val positionOptions = listOf(
                        SaveButtonPosition.LEFT to "Esquerda",
                        SaveButtonPosition.CENTER to "Centro",
                        SaveButtonPosition.RIGHT to "Direita",
                    )
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_position_selector"),
                    ) {
                        positionOptions.forEachIndexed { index, (pos, label) ->
                            SegmentedButton(
                                selected = settings.saveButtonPosition == pos,
                                onClick = { onSelectSaveButtonPosition(pos) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = positionOptions.size),
                                modifier = Modifier.testTag("save_position_${pos.name.lowercase()}"),
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }

                    Text(
                        text = "Altura do Botão Salvar (Subir / Mesma Linha / Descer)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    val verticalOptions = listOf(
                        SaveButtonVerticalPosition.TOP to "Acima",
                        SaveButtonVerticalPosition.INLINE to "Mesma Linha",
                        SaveButtonVerticalPosition.BOTTOM to "Abaixo",
                    )
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_vertical_position_selector"),
                    ) {
                        verticalOptions.forEachIndexed { index, (vPos, label) ->
                            SegmentedButton(
                                selected = settings.saveButtonVerticalPosition == vPos,
                                onClick = { onSelectSaveButtonVerticalPosition(vPos) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = verticalOptions.size),
                                modifier = Modifier.testTag("save_vertical_${vPos.name.lowercase()}"),
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }

                    Text(
                        text = "Cor dos Botões (Salvar / Ação)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("action_button_color_grid"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ActionButtonColor.entries.forEach { btnColor ->
                            val (swatchContainer, swatchOn) = resolveButtonColorPair(btnColor)
                            val selected = settings.actionButtonColor == btnColor
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                border = if (selected) {
                                    BorderStroke(2.dp, swatchContainer)
                                } else {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectActionButtonColor(btnColor) }
                                    .testTag("btn_color_chip_${btnColor.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(swatchContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selecionada",
                                                tint = swatchOn,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = btnColor.displayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Aplicar cor também nos botões − / +",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = settings.applyButtonColorToStepper,
                            onCheckedChange = onSetApplyButtonColorToStepper,
                            modifier = Modifier.testTag("switch_button_color_stepper"),
                        )
                    }

                    Text(
                        text = "Pré-visualização interativa do cartão:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    TransferItemCard(
                        item = previewItem,
                        isUnlockedForEdit = previewUnlocked,
                        isHighlighted = false,
                        saveButtonSize = settings.saveButtonSize,
                        saveButtonPosition = settings.saveButtonPosition,
                        saveButtonInlineWithStepper = settings.saveButtonInlineWithStepper,
                        saveButtonVerticalPosition = settings.saveButtonVerticalPosition,
                        actionButtonColor = settings.actionButtonColor,
                        applyButtonColorToStepper = settings.applyButtonColorToStepper,
                        onQuantityDelta = { delta -> previewQty = (previewQty + delta).coerceAtLeast(0) },
                        onQuantitySet = { qty -> previewQty = qty.coerceAtLeast(0) },
                        onDescriptionChange = { previewDesc = it },
                        onSaveClick = { showPreviewConfirm = true },
                        onUnlockEditClick = { previewUnlocked = true },
                        onCancelEditClick = { previewUnlocked = false },
                        onMoveBackPendingClick = {
                            previewDone = false
                            previewUnlocked = false
                            onTestFeedback(FeedbackTone.DUPLICATE, "Prévia retornada para pendentes.")
                        },
                    )
                }
            }

            // Feedback Sonoro e Tátil
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "Feedback sonoro e tátil",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Som e Vibração",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = "Som ativo")
                            Text("Avisos sonoros", style = MaterialTheme.typography.bodyLarge)
                        }
                        Switch(
                            checked = settings.soundEnabled,
                            onCheckedChange = onSetSoundEnabled,
                            modifier = Modifier.testTag("switch_sound_enabled"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Vibration, contentDescription = "Vibração ativa")
                            Text("Vibração tátil", style = MaterialTheme.typography.bodyLarge)
                        }
                        Switch(
                            checked = settings.vibrationEnabled,
                            onCheckedChange = onSetVibrationEnabled,
                            modifier = Modifier.testTag("switch_vibration_enabled"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = { onTestFeedback(FeedbackTone.OK, "Feedback OK reproduzido.") },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("test_feedback_ok_btn"),
                        ) {
                            Text("Testar OK")
                        }
                        OutlinedButton(
                            onClick = { onTestFeedback(FeedbackTone.NOT_FOUND, "Código não encontrado.") },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("test_feedback_warn_btn"),
                        ) {
                            Text("Testar Alerta")
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Som atual: ${settings.beepSoundProfile.displayName} • Leitor: ${settings.hardwareScannerBeepMode.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FilledTonalButton(
                                onClick = onOpenSoundSettings,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_sound_settings_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = "Configurar tipos de bip e leitor físico",
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Tipos de Bip e Leitores Físicos")
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onReplayOnboarding,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("replay_onboarding_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Slideshow,
                    contentDescription = "Rever apresentação inicial",
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text("Rever Splash e Boas-vindas")
            }
        }
    }
}
