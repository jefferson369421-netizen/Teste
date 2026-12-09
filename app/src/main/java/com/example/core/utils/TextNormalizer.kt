package com.example.core.utils

import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Utilitários de normalização textual, formatação numérica e datas em pt-BR.
 */
object TextNormalizer {
    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val whitespaceRegex = Regex("\\s+")
    private val brazilLocale = Locale.forLanguageTag("pt-BR")

    fun normalizeForSearch(input: String): String {
        if (input.isBlank()) return ""
        val decomposed = Normalizer.normalize(input.trim(), Normalizer.Form.NFD)
        return diacriticsRegex
            .replace(decomposed, "")
            .lowercase(brazilLocale)
            .replace(whitespaceRegex, " ")
    }

    fun normalizeUpperDescription(input: String): String {
        return input.trim()
            .replace(whitespaceRegex, " ")
            .uppercase(brazilLocale)
    }

    fun formatDateBr(timestampMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("dd/MM/yyyy", brazilLocale)
        return formatter.format(Date(timestampMillis))
    }

    fun formatTimeBr(timestampMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("HH:mm", brazilLocale)
        return formatter.format(Date(timestampMillis))
    }

    fun formatDateTimeBr(timestampMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("dd/MM/yyyy HH:mm", brazilLocale)
        return formatter.format(Date(timestampMillis))
    }
}
