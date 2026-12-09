package com.example.ui.widgets

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.entities.FilterMode
import com.example.ui.theme.LocalAppSemanticColors
import kotlin.math.roundToInt

data class KpiMetrics(
    val pendingCount: Int,
    val doneCount: Int,
    val criticalCount: Int,
    val divergentCount: Int,
) {
    val totalCount: Int get() = pendingCount + doneCount
    val progressFraction: Float
        get() = if (totalCount == 0) 0f else (doneCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
}

@Composable
fun KpiSummaryStrip(
    metrics: KpiMetrics,
    activeFilter: FilterMode,
    showingDoneTab: Boolean,
    onKpiClick: (KpiTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalAppSemanticColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KpiCard(
                label = "Pendentes",
                value = metrics.pendingCount,
                accentColor = MaterialTheme.colorScheme.primary,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                selected = !showingDoneTab && activeFilter == FilterMode.ALL,
                onClick = { onKpiClick(KpiTarget.PENDING) },
                testTag = "kpi_pending",
                modifier = Modifier.weight(1f),
            )
            KpiCard(
                label = "Conferidos",
                value = metrics.doneCount,
                accentColor = semantic.success,
                containerColor = semantic.successContainer.copy(alpha = 0.5f),
                selected = showingDoneTab && activeFilter == FilterMode.ALL,
                onClick = { onKpiClick(KpiTarget.DONE) },
                testTag = "kpi_done",
                modifier = Modifier.weight(1f),
            )
            KpiCard(
                label = "Críticos",
                value = metrics.criticalCount,
                accentColor = semantic.critical,
                containerColor = semantic.criticalContainer.copy(alpha = 0.5f),
                selected = activeFilter == FilterMode.CRITICO,
                onClick = { onKpiClick(KpiTarget.CRITICAL) },
                testTag = "kpi_critical",
                modifier = Modifier.weight(1f),
            )
            KpiCard(
                label = "Diverg.",
                value = metrics.divergentCount,
                accentColor = semantic.warning,
                containerColor = semantic.warningContainer.copy(alpha = 0.5f),
                selected = activeFilter == FilterMode.DIFF,
                onClick = { onKpiClick(KpiTarget.DIVERGENT) },
                testTag = "kpi_divergent",
                modifier = Modifier.weight(1f),
            )
        }

        ConferenceProgressBar(
            doneCount = metrics.doneCount,
            totalCount = metrics.totalCount,
            progressFraction = metrics.progressFraction,
        )
    }
}

enum class KpiTarget {
    PENDING,
    DONE,
    CRITICAL,
    DIVERGENT,
}

@Composable
private fun KpiCard(
    label: String,
    value: Int,
    accentColor: Color,
    containerColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) containerColor else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ConferenceProgressBar(
    doneCount: Int,
    totalCount: Int,
    progressFraction: Float,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(durationMillis = 320),
        label = "conference_progress_anim",
    )
    val percent = (animatedProgress * 100f).roundToInt()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("conference_progress_bar"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Progresso da Conferência",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "$doneCount/$totalCount ($percent%)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("progress_percent_text"),
                )
            }
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (percent == 100 && totalCount > 0) {
                    LocalAppSemanticColors.current.success
                } else {
                    MaterialTheme.colorScheme.primary
                },
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }
    }
}
