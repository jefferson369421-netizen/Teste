package com.example.ui.providers

/**
 * Estado padrão de tela para carregamentos, sucesso e falhas recuperáveis.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class SnackbarPayload(
    val message: String,
    val actionLabel: String? = null,
)
