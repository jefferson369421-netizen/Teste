package com.example.ui.widgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.config.AppConfig
import com.example.ui.theme.LocalAppSemanticColors

/**
 * Diálogo de segurança em 2 etapas para ações sensíveis (limpar lista, voltar conferido, redefinir).
 */
@Composable
fun TwoStepGuardDialog(
    title: String,
    warningMessage: String,
    confirmActionLabel: String,
    validatePassword: (String) -> Boolean,
    onChangePassword: ((String) -> Boolean)? = null,
    onConfirmed: () -> Unit,
    onDismiss: () -> Unit,
) {
    val semantic = LocalAppSemanticColors.current
    var step by remember { mutableIntStateOf(1) }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showChangePassword by remember { mutableStateOf(false) }
    var newPasswordInput by remember { mutableStateOf("") }
    var passwordChangedFeedback by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = if (step == 1) Icons.Filled.Warning else Icons.Filled.Lock,
                contentDescription = title,
                tint = if (step == 1) semantic.warning else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
        },
        title = {
            Text(
                text = if (step == 1) "Etapa 1 de 2 — $title" else "Etapa 2 de 2 — Senha do Conferente",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            if (step == 1) {
                Text(
                    text = warningMessage,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Digite a senha de proteção para concluir esta operação.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            errorMessage = null
                        },
                        label = { Text("Senha de proteção") },
                        singleLine = true,
                        isError = errorMessage != null,
                        supportingText = errorMessage?.let { msg -> { Text(msg) } },
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        Icons.Filled.VisibilityOff
                                    } else {
                                        Icons.Filled.Visibility
                                    },
                                    contentDescription = "Alternar visibilidade da senha",
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guard_password_input"),
                    )

                    if (onChangePassword != null) {
                        TextButton(
                            onClick = { showChangePassword = !showChangePassword },
                            modifier = Modifier.testTag("guard_toggle_change_password"),
                        ) {
                            Text(if (showChangePassword) "Ocultar alteração de senha" else "Alterar senha de proteção")
                        }

                        AnimatedVisibility(visible = showChangePassword) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newPasswordInput,
                                    onValueChange = {
                                        newPasswordInput = it
                                        passwordChangedFeedback = null
                                    },
                                    label = { Text("Nova senha (mín. ${AppConfig.MIN_GUARD_PASSWORD_LENGTH} caracteres)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("guard_new_password_input"),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Button(
                                        onClick = {
                                            if (newPasswordInput.trim().length < AppConfig.MIN_GUARD_PASSWORD_LENGTH) {
                                                passwordChangedFeedback =
                                                    "Use pelo menos ${AppConfig.MIN_GUARD_PASSWORD_LENGTH} caracteres."
                                            } else if (onChangePassword(newPasswordInput.trim())) {
                                                passwordChangedFeedback = "Senha atualizada com sucesso."
                                                newPasswordInput = ""
                                                showChangePassword = false
                                            }
                                        },
                                        modifier = Modifier.testTag("guard_save_new_password_btn"),
                                    ) {
                                        Text("Salvar Nova Senha")
                                    }
                                }
                            }
                        }
                        passwordChangedFeedback?.let { feedback ->
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = feedback,
                                style = MaterialTheme.typography.bodyMedium,
                                color = semantic.success,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (step == 1) {
                Button(
                    onClick = { step = 2 },
                    modifier = Modifier.testTag("guard_next_step_btn"),
                ) {
                    Text("Avançar")
                }
            } else {
                Button(
                    onClick = {
                        if (validatePassword(passwordInput)) {
                            onConfirmed()
                        } else {
                            errorMessage = "Senha incorreta. Tente novamente."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semantic.critical),
                    modifier = Modifier.testTag("guard_confirm_btn"),
                ) {
                    Text(confirmActionLabel)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("guard_cancel_btn"),
            ) {
                Text("Cancelar")
            }
        },
        modifier = Modifier.testTag("two_step_guard_dialog"),
    )
}

@Composable
fun SaveItemConfirmDialog(
    description: String,
    expectedQty: Int,
    countedQty: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val semantic = LocalAppSemanticColors.current
    val diff = countedQty - expectedQty

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = { Text("Confirmar Conferência") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Enviado: $expectedQty  •  Contado: $countedQty",
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (diff != 0) {
                    val label = if (diff > 0) "Sobra de +$diff unidade(s)" else "Falta de ${kotlin.math.abs(diff)} unidade(s)"
                    Text(
                        text = "Divergência detectada: $label",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.warning,
                    )
                } else {
                    Text(
                        text = "Quantidade confere exatamente com a nota.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.success,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("save_confirm_ok_btn"),
            ) {
                Text("Confirmar e Salvar")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("save_confirm_cancel_btn"),
            ) {
                Text("Voltar")
            }
        },
        modifier = Modifier.testTag("save_item_confirm_dialog"),
    )
}
