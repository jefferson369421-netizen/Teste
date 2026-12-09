package com.example.ui.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.core.utils.TextNormalizer
import com.example.data.services.VariationPromptSpec
import com.example.ui.theme.LocalAppSemanticColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VariationAlertDialog(
    itemDescription: String,
    spec: VariationPromptSpec,
    onConfirmVariation: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val semantic = LocalAppSemanticColors.current
    var selectedVariation by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = "Alerta de variação",
                tint = semantic.warning,
                modifier = Modifier.size(30.dp),
            )
        },
        title = {
            Text(
                text = "Confirmar Variação • ${spec.category}",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = itemDescription,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = spec.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    spec.quickOptions.forEach { option ->
                        FilterChip(
                            selected = selectedVariation.equals(option, ignoreCase = true),
                            onClick = { selectedVariation = option },
                            label = { Text(option) },
                            modifier = Modifier.testTag("variation_chip_${option.lowercase().replace(" ", "_")}"),
                        )
                    }
                }

                OutlinedTextField(
                    value = selectedVariation,
                    onValueChange = { selectedVariation = it },
                    label = { Text("Variação conferida (sabor, tamanho, embalagem)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("variation_custom_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = TextNormalizer.normalizeUpperDescription(selectedVariation)
                    if (clean.isNotBlank()) {
                        onConfirmVariation(clean)
                    }
                },
                enabled = selectedVariation.isNotBlank(),
                modifier = Modifier.testTag("variation_confirm_btn"),
            ) {
                Text("Confirmar Variação")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("variation_cancel_btn"),
            ) {
                Text("Voltar")
            }
        },
        modifier = Modifier.testTag("variation_alert_dialog"),
    )
}
