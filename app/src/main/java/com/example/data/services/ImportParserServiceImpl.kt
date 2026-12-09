package com.example.data.services

import com.example.core.utils.TextNormalizer
import com.example.domain.entities.ItemStatus
import com.example.domain.entities.TransferItem
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.util.UUID
import java.util.zip.Inflater
import kotlin.math.abs

enum class ImportMode {
    REPLACE,
    MERGE,
}

/**
 * Parser nativo para PDFs (layout Softplus e genéricos com extração espacial X/Y),
 * CSV, TXT e listas de texto coladas, preservando fielmente a ordem original da lista.
 */
class ImportParserServiceImpl : ImportParserService {

    override suspend fun parseTextLines(rawText: String, transferId: String): List<TransferItem> {
        val lines = rawText
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotBlank() }

        if (lines.isEmpty()) return emptyList()
        return parseOrderedLines(lines, transferId)
    }

    fun parsePdfBytes(bytes: ByteArray, transferId: String): List<TransferItem> {
        val extractedText = extractTextFromPdfBytes(bytes)
        if (extractedText.isBlank()) return emptyList()
        val lines = extractedText
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotBlank() }

        if (lines.isEmpty()) return emptyList()
        return parseOrderedLines(lines, transferId)
    }

    fun mergeItems(
        existing: List<TransferItem>,
        incoming: List<TransferItem>,
        mode: ImportMode,
        transferId: String,
    ): List<TransferItem> {
        val baseTime = System.currentTimeMillis()
        if (mode == ImportMode.REPLACE) {
            return incoming.mapIndexed { idx, item ->
                item.copy(
                    transferId = transferId,
                    displayOrder = idx,
                    updatedAtMillis = baseTime + idx,
                )
            }
        }

        val merged = existing
            .sortedBy { it.displayOrder }
            .map { it.copy(transferId = transferId) }
            .toMutableList()
        val indexByKey = HashMap<String, Int>()
        merged.forEachIndexed { idx, item ->
            indexByKey[mergeKeyFor(item)] = idx
        }

        for (inc in incoming) {
            val cleanInc = inc.copy(transferId = transferId)
            val key = mergeKeyFor(cleanInc)
            val existingIdx = indexByKey[key]
            if (existingIdx != null) {
                val cur = merged[existingIdx]
                val summedExpected = cur.expectedQty + cleanInc.expectedQty
                val nextCounted = if (cur.conferenceState == com.example.domain.entities.ConferenceState.PENDENTE) {
                    cur.countedQty + cleanInc.expectedQty
                } else {
                    cur.countedQty
                }
                val promotedStatus = if (cur.status == ItemStatus.CRITICO || cleanInc.status == ItemStatus.CRITICO) {
                    ItemStatus.CRITICO
                } else {
                    ItemStatus.NORMAL
                }
                merged[existingIdx] = cur.copy(
                    expectedQty = summedExpected,
                    countedQty = nextCounted,
                    status = promotedStatus,
                    barcodes = (cur.barcodes + cleanInc.barcodes).distinct(),
                    stockOrigin = maxOf(cur.stockOrigin, cleanInc.stockOrigin),
                    stockDestination = maxOf(cur.stockDestination, cleanInc.stockDestination),
                    updatedAtMillis = baseTime,
                )
            } else {
                indexByKey[key] = merged.size
                merged.add(cleanInc)
            }
        }

        return merged
            .distinctBy { it.id }
            .mapIndexed { idx, item ->
                item.copy(displayOrder = idx)
            }
    }

    private fun mergeKeyFor(item: TransferItem): String {
        val cleanCode = item.code.trim()
        return if (cleanCode.isNotBlank() && !cleanCode.startsWith("AUTO-")) {
            "C:${cleanCode.uppercase()}"
        } else {
            "D:${TextNormalizer.normalizeForSearch(item.description)}"
        }
    }

    private fun parseOrderedLines(lines: List<String>, transferId: String): List<TransferItem> {
        val softplusFullRegex = Regex(
            "^(\\d{2,14})\\s+(.+?)\\s+(-?\\d+(?:[.,]\\d+)?)\\s+(-?\\d+(?:[.,]\\d+)?)\\s+(\\d+(?:[.,]\\d+)?)(?:\\s+(UN|UND|CX|PC|KG|LT|FR|FD|DP|KIT|PAR))?(?:\\s+(CRITICO|CRÍTICO|NORMAL))?$",
            RegexOption.IGNORE_CASE,
        )
        val softplusWithEanRegex = Regex(
            "^(\\d{2,7})\\s+(\\d{8,14})\\s+(.+?)\\s+(-?\\d+(?:[.,]\\d+)?)\\s+(-?\\d+(?:[.,]\\d+)?)\\s+(\\d+(?:[.,]\\d+)?)(?:\\s+(CRITICO|CRÍTICO|NORMAL))?$",
            RegexOption.IGNORE_CASE,
        )
        val softplusSimpleRegex = Regex(
            "^(\\d{3,14})\\s+(.+?)\\s+(\\d+(?:[.,]\\d+)?)(?:\\s+(UN|UND|CX|PC|KG|LT|FR|FD|DP|KIT|PAR|CRITICO|CRÍTICO|NORMAL))+$",
            RegexOption.IGNORE_CASE,
        )

        val qtyPrefixUnit = Regex("^(\\d+)\\s*(?:und|un|unid|cx|pc|x)\\b\\s*[-:]?\\s*(.+)$", RegexOption.IGNORE_CASE)
        val qtyPrefixPlain = Regex("^(\\d+)\\s+(.+)$")
        val qtySuffixUnit = Regex("^(.+?)\\s*[-:]?\\s*(\\d+)\\s*(?:und|un|unid|cx|pc)\\.?$", RegexOption.IGNORE_CASE)
        val qtySuffixPlain = Regex("^(.+?)\\s+(\\d+)$")

        val result = mutableListOf<TransferItem>()
        val baseMillis = System.currentTimeMillis()

        for ((idx, rawLine) in lines.withIndex()) {
            val line = rawLine.replace(Regex("\\s+"), " ").trim()
            if (line.isBlank() || isNoiseOrHeaderLine(line, idx)) continue

            val seq = result.size

            // 1. Delimitado explícito (;, tab, |)
            val delimiter = when {
                line.contains(';') -> ';'
                line.contains('\t') -> '\t'
                line.contains('|') -> '|'
                else -> null
            }
            if (delimiter != null) {
                val cols = line.split(delimiter).map { it.trim().trim('"') }
                if (cols.size >= 2) {
                    val item = buildItemFromColumns(cols, transferId, seq + 1, seq, baseMillis + seq)
                    if (item != null) {
                        result.add(item)
                        continue
                    }
                }
            }

            // 2. CSV por vírgula (2+ vírgulas)
            if (line.count { it == ',' } >= 2) {
                val cols = line.split(',').map { it.trim().trim('"') }
                val item = buildItemFromColumns(cols, transferId, seq + 1, seq, baseMillis + seq)
                if (item != null) {
                    result.add(item)
                    continue
                }
            }

            // 3. Layout Softplus completo com EAN separado
            val eanMatch = softplusWithEanRegex.find(line)
            if (eanMatch != null) {
                val code = eanMatch.groupValues[1].trim()
                val ean = eanMatch.groupValues[2].trim()
                val desc = TextNormalizer.normalizeUpperDescription(eanMatch.groupValues[3])
                val stockOrig = parseIntRounded(eanMatch.groupValues[4])
                val stockDest = parseIntRounded(eanMatch.groupValues[5])
                val qty = parseIntRounded(eanMatch.groupValues[6]).coerceAtLeast(1)
                val statusTag = eanMatch.groupValues[7].uppercase()
                val status = if (statusTag.contains("CRIT")) ItemStatus.CRITICO else ItemStatus.NORMAL
                if (desc.length >= 2 && desc.any { it.isLetter() }) {
                    result.add(
                        TransferItem(
                            id = UUID.randomUUID().toString(),
                            transferId = transferId,
                            code = code,
                            barcodes = listOf(ean),
                            description = desc,
                            stockOrigin = stockOrig,
                            stockDestination = stockDest,
                            expectedQty = qty,
                            countedQty = qty,
                            status = status,
                            displayOrder = seq,
                            updatedAtMillis = baseMillis + seq,
                        ),
                    )
                    continue
                }
            }

            // 4. Layout Softplus completo padrão
            val fullMatch = softplusFullRegex.find(line)
            if (fullMatch != null) {
                val code = fullMatch.groupValues[1].trim()
                val desc = TextNormalizer.normalizeUpperDescription(fullMatch.groupValues[2])
                val stockOrig = parseIntRounded(fullMatch.groupValues[3])
                val stockDest = parseIntRounded(fullMatch.groupValues[4])
                val qty = parseIntRounded(fullMatch.groupValues[5]).coerceAtLeast(1)
                val statusTag = fullMatch.groupValues[7].uppercase()
                val status = if (statusTag.contains("CRIT")) ItemStatus.CRITICO else ItemStatus.NORMAL

                if (desc.length >= 2 && desc.any { it.isLetter() }) {
                    result.add(
                        TransferItem(
                            id = UUID.randomUUID().toString(),
                            transferId = transferId,
                            code = code,
                            barcodes = if (code.length >= 8) listOf(code) else emptyList(),
                            description = desc,
                            stockOrigin = stockOrig,
                            stockDestination = stockDest,
                            expectedQty = qty,
                            countedQty = qty,
                            status = status,
                            displayOrder = seq,
                            updatedAtMillis = baseMillis + seq,
                        ),
                    )
                    continue
                }
            }

            // 5. Softplus simplificado (COD DESC QTD UN)
            val simpleMatch = softplusSimpleRegex.find(line)
            if (simpleMatch != null) {
                val code = simpleMatch.groupValues[1].trim()
                val desc = TextNormalizer.normalizeUpperDescription(simpleMatch.groupValues[2])
                val qty = parseIntRounded(simpleMatch.groupValues[3]).coerceAtLeast(1)
                val upper = TextNormalizer.normalizeUpperDescription(line)
                val isCritical = upper.contains("CRITICO") || upper.contains("CRÍTICO")
                if (desc.length >= 2 && desc.any { it.isLetter() }) {
                    result.add(
                        TransferItem(
                            id = UUID.randomUUID().toString(),
                            transferId = transferId,
                            code = code,
                            barcodes = if (code.length >= 8) listOf(code) else emptyList(),
                            description = desc,
                            expectedQty = qty,
                            countedQty = qty,
                            status = if (isCritical) ItemStatus.CRITICO else ItemStatus.NORMAL,
                            displayOrder = seq,
                            updatedAtMillis = baseMillis + seq,
                        ),
                    )
                    continue
                }
            }

            val upper = TextNormalizer.normalizeUpperDescription(line)
            val status = if (upper.contains("CRITICO") || upper.contains("CRÍTICO")) {
                ItemStatus.CRITICO
            } else {
                ItemStatus.NORMAL
            }
            val cleanedLine = line.replace(Regex("\\bCR[IÍ]TICO\\b", RegexOption.IGNORE_CASE), "").trim()

            // 6. Padrões naturais com quantidade
            val prefixUnit = qtyPrefixUnit.find(cleanedLine)
            if (prefixUnit != null) {
                val qty = prefixUnit.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: 1
                val desc = TextNormalizer.normalizeUpperDescription(prefixUnit.groupValues[2])
                if (desc.any { it.isLetter() }) {
                    result.add(newGenericItem(transferId, seq + 1, desc, qty, status, seq, baseMillis + seq))
                }
                continue
            }

            val suffixUnit = qtySuffixUnit.find(cleanedLine)
            if (suffixUnit != null) {
                val desc = TextNormalizer.normalizeUpperDescription(suffixUnit.groupValues[1])
                val qty = suffixUnit.groupValues[2].toIntOrNull()?.coerceAtLeast(1) ?: 1
                if (desc.any { it.isLetter() }) {
                    result.add(newGenericItem(transferId, seq + 1, desc, qty, status, seq, baseMillis + seq))
                }
                continue
            }

            val prefixPlain = qtyPrefixPlain.find(cleanedLine)
            if (prefixPlain != null) {
                val qtyOrCode = prefixPlain.groupValues[1]
                val rest = prefixPlain.groupValues[2].trim()
                if (rest.any { it.isLetter() }) {
                    if (qtyOrCode.length <= 4) {
                        val qty = qtyOrCode.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        val desc = TextNormalizer.normalizeUpperDescription(rest)
                        result.add(newGenericItem(transferId, seq + 1, desc, qty, status, seq, baseMillis + seq))
                    } else {
                        val suffixM = qtySuffixPlain.find(rest)
                        if (suffixM != null) {
                            val desc = TextNormalizer.normalizeUpperDescription(suffixM.groupValues[1])
                            val qty = suffixM.groupValues[2].toIntOrNull()?.coerceAtLeast(1) ?: 1
                            result.add(
                                TransferItem(
                                    id = UUID.randomUUID().toString(),
                                    transferId = transferId,
                                    code = qtyOrCode,
                                    barcodes = if (qtyOrCode.length >= 8) listOf(qtyOrCode) else emptyList(),
                                    description = desc,
                                    expectedQty = qty,
                                    countedQty = qty,
                                    status = status,
                                    displayOrder = seq,
                                    updatedAtMillis = baseMillis + seq,
                                ),
                            )
                        } else {
                            result.add(
                                TransferItem(
                                    id = UUID.randomUUID().toString(),
                                    transferId = transferId,
                                    code = qtyOrCode,
                                    barcodes = if (qtyOrCode.length >= 8) listOf(qtyOrCode) else emptyList(),
                                    description = TextNormalizer.normalizeUpperDescription(rest),
                                    expectedQty = 1,
                                    countedQty = 1,
                                    status = status,
                                    displayOrder = seq,
                                    updatedAtMillis = baseMillis + seq,
                                ),
                            )
                        }
                    }
                }
                continue
            }

            val suffixPlain = qtySuffixPlain.find(cleanedLine)
            if (suffixPlain != null) {
                val desc = TextNormalizer.normalizeUpperDescription(suffixPlain.groupValues[1])
                val qty = suffixPlain.groupValues[2].toIntOrNull()?.coerceAtLeast(1) ?: 1
                if (desc.any { it.isLetter() }) {
                    result.add(newGenericItem(transferId, seq + 1, desc, qty, status, seq, baseMillis + seq))
                }
                continue
            }

            // 7. Apenas descrição (precisa conter letras e não ser rodapé/número isolado)
            val desc = TextNormalizer.normalizeUpperDescription(cleanedLine)
            if (desc.length >= 3 && desc.any { it.isLetter() }) {
                result.add(newGenericItem(transferId, seq + 1, desc, 1, status, seq, baseMillis + seq))
            }
        }

        return result
    }

    private fun isNoiseOrHeaderLine(line: String, lineIndex: Int): Boolean {
        val norm = TextNormalizer.normalizeForSearch(line)
        if (norm.isBlank()) return true
        // Linhas puramente separadoras (---, ===, ***)
        if (line.all { !it.isLetterOrDigit() }) return true
        // Números de página / totais / metadados de relatório PDF
        if (Regex("^pag(?:ina)?\\s*\\d+(?:\\s*(?:de|/)\\s*\\d+)?$", RegexOption.IGNORE_CASE).matches(norm)) {
            return true
        }
        val metadataPrefixes = listOf(
            "relatorio de transferencia",
            "transferencia entre filiais",
            "emitido em",
            "data emissao",
            "cnpj:",
            "ie:",
            "usuario:",
            "responsavel:",
            "total de itens",
            "total geral",
            "subtotal",
            "assinatura",
        )
        if (metadataPrefixes.any { norm.startsWith(it) }) return true

        val headerWords = listOf(
            "codigo", "cod", "ean", "barras", "descricao", "produto", "item",
            "qtd", "quant", "quantidade", "matriz", "filial", "estoque", "status",
        )
        val headerMatches = headerWords.count { w -> Regex("\\b$w\\b").containsMatchIn(norm) }
        if (headerMatches >= 3) return true
        if (lineIndex <= 5 && headerMatches >= 2 && norm.none { it.isDigit() }) return true
        return false
    }

    private fun buildItemFromColumns(
        cols: List<String>,
        transferId: String,
        seqIndex: Int,
        displayOrder: Int,
        timestamp: Long,
    ): TransferItem? {
        val statusCrit = cols.any { it.contains("CRIT", ignoreCase = true) }
        val status = if (statusCrit) ItemStatus.CRITICO else ItemStatus.NORMAL
        val nonStatusCols = cols.filterNot {
            it.equals("CRITICO", ignoreCase = true) ||
                it.equals("CRÍTICO", ignoreCase = true) ||
                it.equals("NORMAL", ignoreCase = true)
        }
        if (nonStatusCols.isEmpty()) return null

        return when (nonStatusCols.size) {
            1 -> null
            2 -> {
                val first = nonStatusCols[0]
                val second = nonStatusCols[1]
                val secondInt = parseIntNullable(second)
                if (secondInt != null) {
                    newGenericItem(
                        transferId = transferId,
                        seqIndex = seqIndex,
                        desc = TextNormalizer.normalizeUpperDescription(first),
                        qty = secondInt.coerceAtLeast(1),
                        status = status,
                        displayOrder = displayOrder,
                        timestamp = timestamp,
                    )
                } else {
                    TransferItem(
                        id = UUID.randomUUID().toString(),
                        transferId = transferId,
                        code = first,
                        barcodes = if (first.length >= 8 && first.all { it.isDigit() }) listOf(first) else emptyList(),
                        description = TextNormalizer.normalizeUpperDescription(second),
                        expectedQty = 1,
                        countedQty = 1,
                        status = status,
                        displayOrder = displayOrder,
                        updatedAtMillis = timestamp,
                    )
                }
            }
            3 -> {
                val col0 = nonStatusCols[0]
                val col1 = nonStatusCols[1]
                val col2 = nonStatusCols[2]
                val qty = parseIntNullable(col2)?.coerceAtLeast(1) ?: 1
                TransferItem(
                    id = UUID.randomUUID().toString(),
                    transferId = transferId,
                    code = col0.ifBlank { "AUTO-$seqIndex" },
                    barcodes = if (col0.length >= 8 && col0.all { it.isDigit() }) listOf(col0) else emptyList(),
                    description = TextNormalizer.normalizeUpperDescription(col1),
                    expectedQty = qty,
                    countedQty = qty,
                    status = status,
                    displayOrder = displayOrder,
                    updatedAtMillis = timestamp,
                )
            }
            else -> {
                val col0 = nonStatusCols[0]
                val col1 = nonStatusCols[1]
                val col2 = nonStatusCols[2]
                val col3 = nonStatusCols[3]
                val hasEanInCol1 = col1.length >= 8 && col1.all { it.isDigit() }
                val desc = if (hasEanInCol1) col2 else col1
                val qty = parseIntNullable(col3)?.coerceAtLeast(1)
                    ?: parseIntNullable(col2)?.coerceAtLeast(1)
                    ?: 1
                val barcodes = buildList {
                    if (col0.length >= 8 && col0.all { it.isDigit() }) add(col0)
                    if (hasEanInCol1) add(col1)
                }.distinct()

                TransferItem(
                    id = UUID.randomUUID().toString(),
                    transferId = transferId,
                    code = col0.ifBlank { "AUTO-$seqIndex" },
                    barcodes = barcodes,
                    description = TextNormalizer.normalizeUpperDescription(desc),
                    expectedQty = qty,
                    countedQty = qty,
                    status = status,
                    displayOrder = displayOrder,
                    updatedAtMillis = timestamp,
                )
            }
        }
    }

    private fun newGenericItem(
        transferId: String,
        seqIndex: Int,
        desc: String,
        qty: Int,
        status: ItemStatus,
        displayOrder: Int,
        timestamp: Long,
    ): TransferItem = TransferItem(
        id = UUID.randomUUID().toString(),
        transferId = transferId,
        code = "AUTO-$seqIndex",
        description = desc,
        expectedQty = qty,
        countedQty = qty,
        status = status,
        displayOrder = displayOrder,
        updatedAtMillis = timestamp,
    )

    private fun parseIntNullable(raw: String): Int? {
        val normalized = raw.trim().replace(",", ".")
        return normalized.toDoubleOrNull()?.toInt()
    }

    private fun parseIntRounded(raw: String): Int {
        return raw.trim().replace(",", ".").toDoubleOrNull()?.toInt() ?: 0
    }

    private data class PdfTextChunk(
        val x: Float,
        val y: Float,
        val order: Int,
        val text: String,
    )

    /**
     * Extrai linhas estruturadas de streams PDF (descomprimindo FlateDecode via Inflater)
     * com varredura linear por offsets de bytes (sem regex em binário) para evitar backtracking/OOM.
     */
    private fun extractTextFromPdfBytes(pdfBytes: ByteArray): String {
        if (pdfBytes.isEmpty()) return ""
        val out = StringBuilder()
        val latin = Charset.forName("ISO-8859-1")
        val ranges = findPdfStreamRanges(pdfBytes)
        var foundAnyStream = false

        for ((contentStart, contentEnd) in ranges) {
            foundAnyStream = true
            val streamLen = contentEnd - contentStart
            if (streamLen <= 0 || streamLen > 4 * 1024 * 1024) continue

            // Ignora streams binários de imagem ou fontes embutidas inspecionando apenas o dicionário deste objeto
            val headerStart = (contentStart - 512).coerceAtLeast(0)
            val rawLookback = String(pdfBytes, headerStart, contentStart - headerStart, latin)
            val objBoundary = maxOf(
                rawLookback.lastIndexOf("endstream"),
                rawLookback.lastIndexOf("endobj"),
            )
            val dictHeader = if (objBoundary >= 0) rawLookback.substring(objBoundary) else rawLookback
            if (dictHeader.contains("/Subtype /Image") ||
                dictHeader.contains("/Subtype/Image") ||
                dictHeader.contains("/FontFile")
            ) {
                continue
            }

            val slice = pdfBytes.copyOfRange(contentStart, contentEnd)
            val decodedStream = tryInflateZlib(slice) ?: String(slice, latin)
            if (decodedStream.length > 6 * 1024 * 1024) continue
            if (!looksLikePdfTextStream(decodedStream)) continue

            val textFromStream = runCatching { extractOperatorsText(decodedStream) }.getOrNull().orEmpty()
            if (textFromStream.isNotBlank()) {
                out.append(textFromStream).append('\n')
            }
        }

        if (!foundAnyStream || out.isBlank()) {
            val cappedLen = pdfBytes.size.coerceAtMost(2 * 1024 * 1024)
            val fallbackStr = String(pdfBytes, 0, cappedLen, latin)
            if (looksLikePdfTextStream(fallbackStr)) {
                val fallbackText = runCatching { extractOperatorsText(fallbackStr) }.getOrNull().orEmpty()
                if (fallbackText.isNotBlank()) {
                    out.append(fallbackText)
                }
            }
        }
        return out.toString()
    }

    private fun looksLikePdfTextStream(text: String): Boolean {
        return text.contains("BT") && (text.contains("Tj") || text.contains("TJ") || text.contains("'"))
    }

    private fun findPdfStreamRanges(bytes: ByteArray): List<Pair<Int, Int>> {
        val streamToken = "stream".toByteArray(Charsets.US_ASCII)
        val endStreamToken = "endstream".toByteArray(Charsets.US_ASCII)
        val ranges = mutableListOf<Pair<Int, Int>>()
        var cursor = 0
        val limit = bytes.size

        while (cursor < limit) {
            val streamIdx = indexOfToken(bytes, streamToken, cursor)
            if (streamIdx < 0) break

            // "stream" só é válido quando não é parte de "endstream" e é seguido por \r\n, \n ou \r
            val prevOk = streamIdx == 0 || !isAsciiLetter(bytes[streamIdx - 1])
            val afterStream = streamIdx + streamToken.size
            val contentStart = when {
                !prevOk -> -1
                afterStream + 1 < limit && bytes[afterStream] == '\r'.code.toByte() && bytes[afterStream + 1] == '\n'.code.toByte() -> afterStream + 2
                afterStream < limit && bytes[afterStream] == '\n'.code.toByte() -> afterStream + 1
                afterStream < limit && bytes[afterStream] == '\r'.code.toByte() -> afterStream + 1
                else -> -1
            }

            if (contentStart < 0) {
                cursor = afterStream
                continue
            }

            val endIdx = indexOfToken(bytes, endStreamToken, contentStart)
            if (endIdx < 0) break

            var contentEnd = endIdx
            if (contentEnd > contentStart && bytes[contentEnd - 1] == '\n'.code.toByte()) {
                contentEnd--
            }
            if (contentEnd > contentStart && bytes[contentEnd - 1] == '\r'.code.toByte()) {
                contentEnd--
            }
            if (contentEnd > contentStart) {
                ranges.add(contentStart to contentEnd)
            }
            cursor = endIdx + endStreamToken.size
        }
        return ranges
    }

    private fun indexOfToken(haystack: ByteArray, needle: ByteArray, startIndex: Int): Int {
        if (needle.isEmpty() || startIndex < 0) return -1
        val maxStart = haystack.size - needle.size
        var i = startIndex
        while (i <= maxStart) {
            if (haystack[i] == needle[0]) {
                var matched = true
                var j = 1
                while (j < needle.size) {
                    if (haystack[i + j] != needle[j]) {
                        matched = false
                        break
                    }
                    j++
                }
                if (matched) return i
            }
            i++
        }
        return -1
    }

    private fun isAsciiLetter(b: Byte): Boolean {
        val v = b.toInt() and 0xFF
        return (v in 'a'.code..'z'.code) || (v in 'A'.code..'Z'.code)
    }

    private fun tryInflateZlib(compressed: ByteArray): String? {
        return runCatching {
            val inflater = Inflater()
            try {
                inflater.setInput(compressed)
                val buffer = ByteArray(4096)
                val output = ByteArrayOutputStream()
                while (!inflater.finished()) {
                    val count = inflater.inflate(buffer)
                    if (count == 0) {
                        break
                    }
                    output.write(buffer, 0, count)
                    if (output.size() > 4 * 1024 * 1024) break
                }
                if (output.size() > 0) {
                    String(output.toByteArray(), Charset.forName("ISO-8859-1"))
                } else {
                    null
                }
            } finally {
                inflater.end()
            }
        }.getOrNull()
    }

    private fun extractOperatorsText(contentStream: String): String {
        val chunks = mutableListOf<PdfTextChunk>()
        val numStack = ArrayList<Float>(8)
        val arrayTextBuf = StringBuilder()

        var inTextObject = false
        var inArray = false
        var textX = 0f
        var textY = 0f
        var lineStartX = 0f
        var leading = 12f
        var virtualRowY = 0f
        var orderCounter = 0

        var i = 0
        val len = contentStream.length

        fun emitChunk(rawChunk: String, xPos: Float, yPos: Float) {
            val cleaned = rawChunk.replace('\u0000', ' ').trim()
            if (cleaned.isNotEmpty()) {
                chunks.add(
                    PdfTextChunk(
                        x = xPos,
                        y = yPos,
                        order = orderCounter++,
                        text = cleaned,
                    ),
                )
            }
        }

        while (i < len) {
            val ch = contentStream[i]
            when {
                ch.isWhitespace() -> i++
                ch == '%' -> {
                    while (i < len && contentStream[i] != '\n' && contentStream[i] != '\r') i++
                }
                ch == '(' -> {
                    val (decoded, nextIdx) = readPdfLiteralString(contentStream, i)
                    i = nextIdx
                    if (inTextObject) {
                        if (inArray) {
                            arrayTextBuf.append(decoded)
                        } else {
                            // Aguarda operador Tj / ' / " logo à frente
                            val opStart = skipSpaces(contentStream, i)
                            if (opStart < len && (contentStream[opStart] == '\'' || contentStream[opStart] == '"')) {
                                textY -= leading
                                textX = lineStartX
                                virtualRowY = textY
                                emitChunk(decoded, textX, virtualRowY)
                                i = opStart + 1
                                numStack.clear()
                            } else {
                                emitChunk(decoded, textX, virtualRowY)
                                textX += (decoded.length * 4.5f)
                            }
                        }
                    }
                }
                ch == '<' && i + 1 < len && contentStream[i + 1] != '<' -> {
                    val endHex = contentStream.indexOf('>', i + 1)
                    if (endHex > i) {
                        val hexDecoded = decodePdfHexString(contentStream.substring(i + 1, endHex))
                        i = endHex + 1
                        if (inTextObject) {
                            if (inArray) {
                                arrayTextBuf.append(hexDecoded)
                            } else {
                                emitChunk(hexDecoded, textX, virtualRowY)
                                textX += (hexDecoded.length * 4.5f)
                            }
                        }
                    } else {
                        i++
                    }
                }
                ch == '[' -> {
                    inArray = true
                    arrayTextBuf.setLength(0)
                    i++
                }
                ch == ']' -> {
                    inArray = false
                    if (inTextObject && arrayTextBuf.isNotEmpty()) {
                        emitChunk(arrayTextBuf.toString(), textX, virtualRowY)
                        textX += (arrayTextBuf.length * 4.5f)
                    }
                    arrayTextBuf.setLength(0)
                    i++
                }
                ch == '-' || ch == '+' || ch == '.' || ch.isDigit() -> {
                    val start = i
                    i++
                    while (i < len && (contentStream[i].isDigit() || contentStream[i] == '.')) i++
                    val numVal = contentStream.substring(start, i).toFloatOrNull()
                    if (numVal != null) {
                        if (inArray) {
                            // Em arrays TJ, ajuste negativo grande indica espaço entre palavras/colunas
                            if (numVal <= -140f && arrayTextBuf.isNotEmpty() && !arrayTextBuf.endsWith(' ')) {
                                arrayTextBuf.append(' ')
                            }
                        } else {
                            if (numStack.size >= 8) numStack.removeAt(0)
                            numStack.add(numVal)
                        }
                    }
                }
                ch.isLetter() || ch == '*' -> {
                    val start = i
                    i++
                    while (i < len && (contentStream[i].isLetterOrDigit() || contentStream[i] == '*')) i++
                    val op = contentStream.substring(start, i)
                    when (op) {
                        "BT" -> {
                            inTextObject = true
                            textX = 0f
                            textY = 0f
                            lineStartX = 0f
                            virtualRowY = 0f
                            numStack.clear()
                        }
                        "ET" -> {
                            inTextObject = false
                            numStack.clear()
                        }
                        "Tm" -> {
                            if (numStack.size >= 6) {
                                val newX = numStack[numStack.size - 2]
                                val newY = numStack[numStack.size - 1]
                                textX = newX
                                textY = newY
                                lineStartX = newX
                                virtualRowY = newY
                            }
                            numStack.clear()
                        }
                        "Td", "TD" -> {
                            if (numStack.size >= 2) {
                                val tx = numStack[numStack.size - 2]
                                val ty = numStack[numStack.size - 1]
                                textX += tx
                                textY += ty
                                lineStartX = textX
                                virtualRowY = textY
                                if (op == "TD" && ty != 0f) {
                                    leading = abs(ty)
                                }
                            }
                            numStack.clear()
                        }
                        "TL" -> {
                            if (numStack.isNotEmpty()) {
                                leading = abs(numStack.last()).coerceAtLeast(6f)
                            }
                            numStack.clear()
                        }
                        "T*" -> {
                            textY -= leading
                            textX = lineStartX
                            virtualRowY = textY
                            numStack.clear()
                        }
                        "cm" -> {
                            numStack.clear()
                        }
                        else -> {
                            if (op != "Tj" && op != "TJ") {
                                numStack.clear()
                            }
                        }
                    }
                }
                else -> i++
            }
        }

        if (chunks.isEmpty()) return ""

        // Agrupa chunks na mesma linha horizontal (tolerância vertical de 3.5pt),
        // ordena linhas de cima para baixo (Y decrescente) e colunas da esquerda para a direita (X crescente).
        val sortedByY = chunks.sortedWith(compareByDescending<PdfTextChunk> { it.y }.thenBy { it.x }.thenBy { it.order })
        val rows = mutableListOf<MutableList<PdfTextChunk>>()

        for (chunk in sortedByY) {
            val targetRow = rows.lastOrNull()
            if (targetRow == null || abs(targetRow.first().y - chunk.y) > 3.5f) {
                rows.add(mutableListOf(chunk))
            } else {
                targetRow.add(chunk)
            }
        }

        val out = StringBuilder()
        for (row in rows) {
            val orderedRow = row.sortedWith(compareBy<PdfTextChunk> { it.x }.thenBy { it.order })
            val joined = orderedRow.joinToString(" ") { it.text }.replace(Regex("\\s+"), " ").trim()
            if (joined.isNotBlank()) {
                out.append(joined).append('\n')
            }
        }
        return out.toString()
    }

    private fun skipSpaces(text: String, startIndex: Int): Int {
        var idx = startIndex
        while (idx < text.length && text[idx].isWhitespace()) idx++
        return idx
    }

    private fun readPdfLiteralString(stream: String, openParenIndex: Int): Pair<String, Int> {
        val rawBytes = ByteArrayOutputStream()
        var depth = 1
        var i = openParenIndex + 1
        val len = stream.length
        while (i < len && depth > 0 && rawBytes.size() < 16_384) {
            val c = stream[i]
            if (c == '\\' && i + 1 < len) {
                val next = stream[i + 1]
                when (next) {
                    'n' -> { rawBytes.write('\n'.code); i += 2 }
                    'r' -> { rawBytes.write(' '.code); i += 2 }
                    't' -> { rawBytes.write(' '.code); i += 2 }
                    'b' -> { i += 2 }
                    'f' -> { rawBytes.write(' '.code); i += 2 }
                    '(', ')', '\\' -> { rawBytes.write(next.code); i += 2 }
                    '\r' -> { i += if (i + 2 < len && stream[i + 2] == '\n') 3 else 2 }
                    '\n' -> { i += 2 }
                    in '0'..'7' -> {
                        var octEnd = i + 2
                        while (octEnd < len && octEnd < i + 4 && stream[octEnd] in '0'..'7') {
                            octEnd++
                        }
                        val octVal = stream.substring(i + 1, octEnd).toIntOrNull(8) ?: 32
                        rawBytes.write(octVal and 0xFF)
                        i = octEnd
                    }
                    else -> { rawBytes.write(next.code and 0xFF); i += 2 }
                }
            } else if (c == '(') {
                depth++
                rawBytes.write(c.code and 0xFF)
                i++
            } else if (c == ')') {
                depth--
                if (depth > 0) rawBytes.write(c.code and 0xFF)
                i++
            } else {
                rawBytes.write(c.code and 0xFF)
                i++
            }
        }
        return decodeBytesBestEffort(rawBytes.toByteArray()) to i
    }

    private fun decodePdfHexString(hex: String): String {
        val clean = hex.filter { !it.isWhitespace() }
        if (clean.length < 2) return ""
        val bytes = ByteArray(clean.length / 2)
        for (idx in bytes.indices) {
            val pair = clean.substring(idx * 2, idx * 2 + 2)
            bytes[idx] = (pair.toIntOrNull(16) ?: 32).toByte()
        }
        return decodeBytesBestEffort(bytes)
    }

    private fun decodeBytesBestEffort(bytes: ByteArray): String {
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        val utf8Candidate = String(bytes, Charsets.UTF_8)
        return if (!utf8Candidate.contains('\uFFFD')) {
            utf8Candidate
        } else {
            String(bytes, Charset.forName("windows-1252"))
        }
    }
}
