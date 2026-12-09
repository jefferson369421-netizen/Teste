package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.services.FeedbackTone
import com.example.domain.entities.AppSettings
import com.example.domain.entities.BeepSoundProfile
import com.example.domain.entities.HardwareScannerBeepMode
import com.example.ui.theme.LocalAppSemanticColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundSettingsScreen(
    settings: AppSettings,
    onSelectBeepProfile: (BeepSoundProfile) -> Unit,
    onPreviewBeepProfile: (BeepSoundProfile, FeedbackTone) -> Unit,
    onSelectHardwareBeepMode: (HardwareScannerBeepMode) -> Unit,
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetVibrationEnabled: (Boolean) -> Unit,
    onTestTone: (FeedbackTone) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalAppSemanticColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Sons, Bipes e Leitores Físicos") },
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("sound_settings_back_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar",
                            )
                        }
                    },
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .testTag("screen_sound_settings"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 620.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Controles gerais
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = if (settings.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                        contentDescription = "Áudio do aplicativo",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Column {
                                        Text(
                                            text = "Bipes sonoros do aplicativo",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(
                                            text = "Emite som na câmera, toques e confirmações",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Switch(
                                    checked = settings.soundEnabled,
                                    onCheckedChange = onSetSoundEnabled,
                                    modifier = Modifier.testTag("sound_screen_audio_switch"),
                                )
                            }

                            HorizontalDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Vibration,
                                        contentDescription = "Vibração tátil",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Column {
                                        Text(
                                            text = "Vibração tátil nas leituras",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(
                                            text = "Rápida no acerto (opcional) e longa em código não encontrado",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Switch(
                                    checked = settings.vibrationEnabled,
                                    onCheckedChange = onSetVibrationEnabled,
                                    modifier = Modifier.testTag("sound_screen_vibration_switch"),
                                )
                            }
                        }
                    }

                    // 1. Personalização: 7 Tipos de Som
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = "Tipo de som",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Personalização do Bip (7 tipos)",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Text(
                                text = "Escolha o timbre usado para leitura correta (80–120 ms), item repetido e erro grave.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            BeepSoundProfile.entries.forEach { profile ->
                                val selected = settings.beepSoundProfile == profile
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    },
                                    border = if (selected) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onSelectBeepProfile(profile)
                                            onPreviewBeepProfile(profile, FeedbackTone.OK)
                                        }
                                        .testTag("beep_profile_row_${profile.name.lowercase()}"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            RadioButton(
                                                selected = selected,
                                                onClick = {
                                                    onSelectBeepProfile(profile)
                                                    onPreviewBeepProfile(profile, FeedbackTone.OK)
                                                },
                                                modifier = Modifier.testTag("beep_profile_radio_${profile.name.lowercase()}"),
                                            )
                                            Column {
                                                Text(
                                                    text = profile.displayName,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = profile.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onPreviewBeepProfile(profile, FeedbackTone.OK) },
                                            modifier = Modifier.testTag("beep_profile_play_${profile.name.lowercase()}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "Ouvir ${profile.displayName}",
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Compatibilidade com Leitores Físicos (Bluetooth / USB HID)
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.QrCodeScanner,
                                    contentDescription = "Leitor físico Bluetooth ou USB",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Compatibilidade com Leitores Físicos",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Text(
                                text = "Ao conectar um leitor Bluetooth ou USB (Zebra, Honeywell, Elgin, Datalogic etc.), escolha qual bip deve tocar para evitar dois sons simultâneos:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            HardwareScannerBeepMode.entries.forEach { mode ->
                                val selected = settings.hardwareScannerBeepMode == mode
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    },
                                    border = if (selected) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
                                    } else {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectHardwareBeepMode(mode) }
                                        .testTag("hardware_beep_row_${mode.name.lowercase()}"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = { onSelectHardwareBeepMode(mode) },
                                            modifier = Modifier.testTag("hardware_beep_radio_${mode.name.lowercase()}"),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = mode.displayName,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = mode.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Simulação ao vivo dos 3 estados (OK, Já Conferido, Não Encontrado)
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Testar Sinais Sonoros e Vibração",
                                style = MaterialTheme.typography.titleMedium,
                            )

                            if (settings.hardwareScannerBeepMode == HardwareScannerBeepMode.MUTE_ALL || !settings.soundEnabled) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = semantic.warningContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = if (settings.hardwareScannerBeepMode == HardwareScannerBeepMode.MUTE_ALL) {
                                            "Modo \"Desativar todos os bipes\" ativo: áudio silenciado, mantendo apenas avisos visuais e vibração."
                                        } else {
                                            "Avisos sonoros estão desligados acima: mantendo apenas avisos visuais e vibração."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantic.onWarningContainer,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onTestTone(FeedbackTone.OK)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Leitura correta confirmada.")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = semantic.successContainer,
                                    contentColor = semantic.onSuccessContainer,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("test_beep_ok_btn"),
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Leitura correta (Bip curto)")
                            }

                            FilledTonalButton(
                                onClick = {
                                    onTestTone(FeedbackTone.DUPLICATE)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Item já conferido.")
                                    }
                                },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = semantic.warningContainer,
                                    contentColor = semantic.onWarningContainer,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("test_beep_duplicate_btn"),
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null)
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Produto já conferido (2 bipes)")
                            }

                            Button(
                                onClick = {
                                    onTestTone(FeedbackTone.NOT_FOUND)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Código não encontrado.")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = semantic.criticalContainer,
                                    contentColor = semantic.onCriticalContainer,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("test_beep_not_found_btn"),
                            ) {
                                Icon(Icons.Filled.Error, contentDescription = null)
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Não encontrado (Bip grave em 2 estágios)")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
