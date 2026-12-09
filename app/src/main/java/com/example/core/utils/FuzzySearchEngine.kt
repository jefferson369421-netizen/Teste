package com.example.core.utils

import com.example.domain.entities.TransferItem
import kotlin.math.min

/**
 * Motor de busca instantânea multi-token com tolerância leve a erros de digitação (Fuzzy).
 */
object FuzzySearchEngine {

    fun matches(item: TransferItem, query: String): Boolean {
        val cleanQuery = TextNormalizer.normalizeForSearch(query)
        if (cleanQuery.isBlank()) return true

        val haystack = buildString {
            append(TextNormalizer.normalizeForSearch(item.code))
            append(' ')
            item.barcodes.forEach { ean ->
                append(TextNormalizer.normalizeForSearch(ean))
                append(' ')
            }
            append(TextNormalizer.normalizeForSearch(item.description))
            if (!item.variationNote.isNullOrBlank()) {
                append(' ')
                append(TextNormalizer.normalizeForSearch(item.variationNote))
            }
        }

        if (haystack.contains(cleanQuery)) return true

        val queryTokens = cleanQuery.split(' ').filter { it.isNotBlank() }
        val haystackWords = haystack.split(' ').filter { it.isNotBlank() }

        return queryTokens.all { qToken ->
            if (haystack.contains(qToken)) {
                true
            } else if (qToken.length >= 4) {
                haystackWords.any { hWord ->
                    hWord.length >= 3 && boundedEditDistance(qToken, hWord) <= 1
                }
            } else {
                false
            }
        }
    }

    private fun boundedEditDistance(a: String, b: String): Int {
        if (kotlin.math.abs(a.length - b.length) > 1) return 2
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = temp
            }
        }
        return dp[b.length]
    }
}
