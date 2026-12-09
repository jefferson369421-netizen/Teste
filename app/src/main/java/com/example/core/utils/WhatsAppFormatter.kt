package com.example.core.utils

import android.content.Context
import android.content.Intent
import com.example.domain.entities.ConferenceState
import com.example.domain.entities.ItemStatus
import com.example.domain.entities.TransferItem
import com.example.domain.entities.TransferSession

enum class WhatsAppReportScope(val label: String) {
    ALL("Todos os itens"),
    DIVERGENT("Somente divergências"),
    PENDING("Somente pendentes"),
}

object WhatsAppFormatter {

    fun buildSummaryText(
        session: TransferSession,
        items: List<TransferItem>,
        scope: WhatsAppReportScope = WhatsAppReportScope.ALL,
    ): String {
        val checked = items.count { it.conferenceState == ConferenceState.CONFERIDO }
        val pending = items.count { it.conferenceState == ConferenceState.PENDENTE }
        val divergent = items.count { it.hasDivergence }
        val critical = items.count { it.status == ItemStatus.CRITICO }

        val filtered = when (scope) {
            WhatsAppReportScope.ALL -> items
            WhatsAppReportScope.DIVERGENT -> items.filter { it.hasDivergence }
            WhatsAppReportScope.PENDING -> items.filter { it.conferenceState == ConferenceState.PENDENTE }
        }

        val sb = StringBuilder()
        sb.appendLine("*CONFERÊNCIA DE TRANSFERÊNCIA*")
        sb.appendLine("Sala: ${session.roomName}")
        sb.appendLine("Rota: ${session.origin} → ${session.destination}")
        if (session.number.isNotBlank()) sb.appendLine("Nº: ${session.number}")
        if (session.responsible.isNotBlank()) sb.appendLine("Conferente: ${session.responsible}")
        if (session.createdDate.isNotBlank()) {
            sb.appendLine("Data: ${session.createdDate} ${session.createdTime}".trim())
        }
        sb.appendLine("Resumo: $checked/${items.size} conferidos • $pending pend. • $divergent div. • $critical crít.")
        sb.appendLine()
        sb.appendLine("*${scope.label} (${filtered.size}):*")

        if (filtered.isEmpty()) {
            sb.appendLine("• Nenhum item neste filtro.")
        } else {
            filtered.forEach { item ->
                val badge = when {
                    item.conferenceState == ConferenceState.PENDENTE -> "[PEND]"
                    item.difference != 0 -> {
                        val sign = if (item.difference > 0) "+${item.difference}" else item.difference.toString()
                        "[DIV $sign]"
                    }
                    else -> "[OK]"
                }
                val critTag = if (item.status == ItemStatus.CRITICO) " [CRÍTICO]" else ""
                sb.appendLine("• $badge$critTag ${item.code} - ${item.description} (${item.countedQty}/${item.expectedQty})")
            }
        }
        return sb.toString().trim()
    }

    fun launchShareIntent(context: Context, text: String, title: String = "Compartilhar Transferência") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            setPackage("com.whatsapp")
        }
        val fallback = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            },
            title,
        )
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            runCatching { context.startActivity(fallback) }
        }
    }
}
