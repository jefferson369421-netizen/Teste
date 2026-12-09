package com.example.ui.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.config.AppConfig
import com.example.core.utils.TextNormalizer
import com.example.domain.entities.TransferSession

data class NewTransferFormResult(
    val origin: String,
    val destination: String,
    val number: String,
    val responsible: String,
    val roomName: String,
    val durationMinutes: Int?,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewTransferDialog(
    existingSessionToEdit: TransferSession? = null,
    onConfirm: (NewTransferFormResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val now = remember { System.currentTimeMillis() }
    val autoDate = remember { existingSessionToEdit?.createdDate?.ifBlank { null } ?: TextNormalizer.formatDateBr(now) }
    val autoTime = remember { existingSessionToEdit?.createdTime?.ifBlank { null } ?: TextNormalizer.formatTimeBr(now) }

    var origin by remember { mutableStateOf(existingSessionToEdit?.origin ?: AppConfig.DEFAULT_ORIGIN) }
    var destination by remember { mutableStateOf(existingSessionToEdit?.destination ?: "") }
    var number by remember { mutableStateOf(existingSessionToEdit?.number ?: "") }
    var responsible by remember { mutableStateOf(existingSessionToEdit?.responsible ?: "") }
    var roomName by remember { mutableStateOf(existingSessionToEdit?.roomName ?: AppConfig.DEFAULT_ROOM_NAME) }
    var selectedDurationMin by remember { mutableStateOf<Int?>(null) }

    val durationOptions: List<Pair<Int?, String>> = listOf(
        null to "Sem limite",
        30 to "30 min",
        60 to "1 hora",
        120 to "2 horas",
        240 to "4 horas",
        480 to "8 horas",
        1440 to "24 horas",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.Filled.LocalShipping,
                contentDescription = "Cadastro de Transferência",
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(
                text = if (existingSessionToEdit == null) "Nova Transferência" else "Editar Transferência Atual",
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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Data: $autoDate", style = MaterialTheme.typography.labelMedium)
                        Text("Hora: $autoTime", style = MaterialTheme.typography.labelMedium)
                    }
                }

                OutlinedTextField(
                    value = roomName,
                    onValueChange = { roomName = it },
                    label = { Text("Nome da Sala") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_transfer_room_input"),
                )
                OutlinedTextField(
                    value = origin,
                    onValueChange = { origin = it },
                    label = { Text("Loja de Origem *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_transfer_origin_input"),
                )
                OutlinedTextField(
                    value = destination,
                    onValueChange = { destination = it },
                    label = { Text("Loja de Destino *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_transfer_dest_input"),
                )
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it },
                    label = { Text("Nº da Transferência (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_transfer_number_input"),
                )
                OutlinedTextField(
                    value = responsible,
                    onValueChange = { responsible = it },
                    label = { Text("Conferente Responsável *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_transfer_resp_input"),
                )

                Text(
                    text = "Tempo de sessão / expiração da sala:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    durationOptions.forEach { (minutes, label) ->
                        FilterChip(
                            selected = selectedDurationMin == minutes,
                            onClick = { selectedDurationMin = minutes },
                            label = { Text(label) },
                            modifier = Modifier.testTag("duration_chip_${minutes ?: "none"}"),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        NewTransferFormResult(
                            origin = origin.trim(),
                            destination = destination.trim(),
                            number = number.trim(),
                            responsible = responsible.trim(),
                            roomName = roomName.trim(),
                            durationMinutes = selectedDurationMin,
                        ),
                    )
                },
                enabled = origin.isNotBlank() && destination.isNotBlank() && responsible.isNotBlank(),
                modifier = Modifier.testTag("new_transfer_save_btn"),
            ) {
                Text(if (existingSessionToEdit == null) "Iniciar Conferência" else "Salvar Alterações")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("new_transfer_cancel_btn"),
            ) {
                Text("Cancelar")
            }
        },
        modifier = Modifier.testTag("new_transfer_dialog"),
    )
}
