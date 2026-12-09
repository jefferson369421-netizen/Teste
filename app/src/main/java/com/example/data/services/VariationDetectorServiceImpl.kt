package com.example.data.services

import com.example.core.utils.TextNormalizer

data class VariationPromptSpec(
    val category: String,
    val message: String,
    val quickOptions: List<String>,
)

/**
 * Implementação nativa do ConferenciaVariationHelper do sistema original.
 */
class VariationDetectorServiceImpl : VariationDetectorService {

    private val abbreviationRules: List<Pair<Regex, String>> = listOf(
        Regex("\\bcica\\s+cola\\b", RegexOption.IGNORE_CASE) to "coca cola",
        Regex("\\babsorv\\.?\\b", RegexOption.IGNORE_CASE) to "absorvente",
        Regex("\\babs\\.?\\b", RegexOption.IGNORE_CASE) to "absorvente",
        Regex("\\bc/", RegexOption.IGNORE_CASE) to "com ",
        Regex("\\bs/", RegexOption.IGNORE_CASE) to "sem ",
        Regex("\\bref\\.?\\b", RegexOption.IGNORE_CASE) to "refrigerante",
        Regex("\\bcerv\\.?\\b", RegexOption.IGNORE_CASE) to "cerveja",
        Regex("\\blt\\b", RegexOption.IGNORE_CASE) to "lata",
        Regex("\\bln\\b", RegexOption.IGNORE_CASE) to "long neck",
    )

    private val absorventeQualifiers = listOf(
        "suave", "seca", "noturno", "diurno", "com abas", "sem abas",
        "c/ abas", "s/ abas", "ultra", "normal", "8un", "16un", "32un",
        "8 un", "16 un", "32 un", "m ", " g ", "gg", "xg",
    )

    private val refrigeranteQualifiers = listOf(
        "zero", "sem acucar", "diet", "light", "original", "tradicional",
        "lata", "350ml", "310ml", "220ml", "269ml", "600ml", "1l", "1,5l",
        "1.5l", "2l", "2,5l", "3l", "pet", "ks", "vidro", "retornavel",
    )

    private val cervejaQualifiers = listOf(
        "lata", "latinha", "latao", "long neck", "garrafa", "269ml", "350ml",
        "473ml", "550ml", "600ml", "1l", "puro malte", "pilsen", "ipa",
        "lager", "zero", "sem alcool", "duplo malte",
    )

    override fun normalizeAbbreviation(description: String): String {
        var result = description.trim()
        for ((pattern, replacement) in abbreviationRules) {
            result = pattern.replace(result, replacement)
        }
        return result.replace(Regex("\\s+"), " ").trim()
    }

    override fun detectMissingCategory(description: String): String? {
        return analyzeForPrompt(description)?.category
    }

    fun analyzeForPrompt(description: String): VariationPromptSpec? {
        val expanded = normalizeAbbreviation(description)
        val normalized = " ${TextNormalizer.normalizeForSearch(expanded)} "

        // 1. Absorvente / Always
        if (normalized.contains(" absorvente ") || normalized.contains(" always ")) {
            val hasSpec = absorventeQualifiers.any { normalized.contains(it) }
            if (!hasSpec) {
                return VariationPromptSpec(
                    category = "Absorvente / Always",
                    message = "Descrição genérica detectada. Especifique o tipo ou embalagem (ex.: Suave, Seca, Noturno, Com/Sem Abas, 8un/16un).",
                    quickOptions = listOf("Suave c/ Abas", "Seca c/ Abas", "Noturno", "Sem Abas", "16 Unidades"),
                )
            }
        }

        // 2. Coca Cola / Refrigerante
        if (normalized.contains(" coca cola ") || normalized.contains(" refrigerante ")) {
            val hasSpec = refrigeranteQualifiers.any { normalized.contains(it) }
            if (!hasSpec) {
                return VariationPromptSpec(
                    category = "Coca Cola / Refrigerante",
                    message = "Especifique a versão ou volume do refrigerante (ex.: Original, Zero, Lata 350ml, PET 2L).",
                    quickOptions = listOf("Original Lata 350ml", "Zero Lata 350ml", "PET 2L", "Zero PET 2L", "Garrafa 600ml"),
                )
            }
        }

        // 3. Cerveja
        if (normalized.contains(" cerveja ")) {
            val hasSpec = cervejaQualifiers.any { normalized.contains(it) }
            if (!hasSpec) {
                return VariationPromptSpec(
                    category = "Cerveja",
                    message = "Especifique o recipiente, volume ou tipo da cerveja (ex.: Lata 350ml, Latão 473ml, Long Neck, 600ml, Zero).",
                    quickOptions = listOf("Lata 350ml", "Latão 473ml", "Long Neck 330ml", "Garrafa 600ml", "Zero Álcool"),
                )
            }
        }

        return null
    }
}
