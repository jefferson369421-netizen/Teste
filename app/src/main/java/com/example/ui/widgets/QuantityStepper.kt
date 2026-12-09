package com.example.ui.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MonoFontFamily

@Composable
fun QuantityStepper(
    quantity: Int,
    enabled: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onQuantityChange: (Int) -> Unit,
    itemId: String,
    buttonContainerColor: Color? = null,
    buttonContentColor: Color? = null,
    modifier: Modifier = Modifier,
) {
    val iconColors = if (buttonContainerColor != null && buttonContentColor != null) {
        IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = buttonContainerColor,
            contentColor = buttonContentColor,
        )
    } else {
        IconButtonDefaults.filledTonalIconButtonColors()
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.65f else 0.35f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = if (enabled) 0.55f else 0.25f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilledTonalIconButton(
                onClick = onDecrement,
                enabled = enabled && quantity > 0,
                colors = iconColors,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("stepper_dec_$itemId"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = "Diminuir quantidade",
                )
            }

            Box(
                modifier = Modifier
                    .widthIn(min = 52.dp, max = 72.dp)
                    .height(44.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicTextField(
                    value = quantity.toString(),
                    onValueChange = { raw ->
                        val digitsOnly = raw.filter { it.isDigit() }
                        val parsed = digitsOnly.toIntOrNull()?.coerceAtLeast(0) ?: 0
                        onQuantityChange(parsed)
                    },
                    enabled = enabled,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = if (enabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("stepper_input_$itemId"),
                )
            }

            FilledTonalIconButton(
                onClick = onIncrement,
                enabled = enabled,
                colors = iconColors,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("stepper_inc_$itemId"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Aumentar quantidade",
                )
            }
        }
    }
}
