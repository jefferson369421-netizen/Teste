package com.example.ui.widgets

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier.testTag("app_snackbar_host"),
    ) { snackbarData ->
        Snackbar(
            shape = RoundedCornerShape(14.dp),
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            action = snackbarData.visuals.actionLabel?.let { label ->
                {
                    TextButton(
                        onClick = { snackbarData.performAction() },
                        modifier = Modifier.testTag("snackbar_action_btn"),
                    ) {
                        Text(
                            text = label,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            },
        ) {
            Text(text = snackbarData.visuals.message)
        }
    }
}

object ToastHelper {
    fun showShort(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}
