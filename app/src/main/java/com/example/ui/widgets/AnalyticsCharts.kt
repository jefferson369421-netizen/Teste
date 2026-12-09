package com.example.ui.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.controllers.SessionChartPoint
import com.example.ui.theme.LocalAppSemanticColors

@Composable
fun ConferenceAccuracyDonutChart(
    checkedOkCount: Int,
    divergentCount: Int,
    pendingCount: Int,
    accuracyPercent: Int,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalAppSemanticColors.current
    val pendingColor = MaterialTheme.colorScheme.outlineVariant
    val total = (checkedOkCount + divergentCount + pendingCount).coerceAtLeast(1)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chart_accuracy_donut"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Distribuição e Acurácia das Conferências",
                style = MaterialTheme.typography.titleMedium,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(104.dp)) {
                        val strokeWidth = 18f
                        val diameter = (size.minDimension - strokeWidth).coerceAtLeast(1f)
                        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                        val arcSize = Size(diameter, diameter)

                        drawArc(
                            color = pendingColor.copy(alpha = 0.45f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth),
                        )

                        var currentStart = -90f
                        val okSweep = 360f * (checkedOkCount.toFloat() / total.toFloat())
                        val divSweep = 360f * (divergentCount.toFloat() / total.toFloat())

                        if (okSweep > 0f) {
                            drawArc(
                                color = semantic.success,
                                startAngle = currentStart,
                                sweepAngle = okSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                            )
                            currentStart += okSweep
                        }
                        if (divSweep > 0f) {
                            drawArc(
                                color = semantic.warning,
                                startAngle = currentStart,
                                sweepAngle = divSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$accuracyPercent%",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = semantic.success,
                        )
                        Text(
                            text = "Acurácia",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChartLegendRow(label = "Conferidos OK", value = checkedOkCount, color = semantic.success)
                    ChartLegendRow(label = "Com Divergência", value = divergentCount, color = semantic.warning)
                    ChartLegendRow(label = "Pendentes", value = pendingCount, color = pendingColor)
                }
            }
        }
    }
}

@Composable
fun SessionComparisonBarChart(
    points: List<SessionChartPoint>,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalAppSemanticColors.current
    val pendingColor = MaterialTheme.colorScheme.outlineVariant
    val maxTotal = points.maxOfOrNull { it.okCount + it.divergentCount + it.pendingCount }
        ?.coerceAtLeast(1) ?: 1

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chart_recent_sessions_bars"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Volume por Transferência (Últimas ${points.size})",
                style = MaterialTheme.typography.titleMedium,
            )

            if (points.isEmpty()) {
                Text(
                    text = "Importe ou conclua transferências para visualizar a evolução por sessão.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                ) {
                    val slotWidth = size.width / points.size
                    val barWidth = (slotWidth * 0.44f).coerceIn(18f, 54f)
                    val baselineY = size.height - 6f

                    drawLine(
                        color = pendingColor,
                        start = Offset(0f, baselineY),
                        end = Offset(size.width, baselineY),
                        strokeWidth = 2f,
                    )

                    points.forEachIndexed { idx, point ->
                        val centerX = slotWidth * idx + slotWidth / 2f
                        val xLeft = centerX - barWidth / 2f
                        val usableHeight = baselineY - 10f

                        val okH = (point.okCount.toFloat() / maxTotal) * usableHeight
                        val divH = (point.divergentCount.toFloat() / maxTotal) * usableHeight
                        val pendH = (point.pendingCount.toFloat() / maxTotal) * usableHeight

                        var cursorY = baselineY
                        if (okH > 0f) {
                            cursorY -= okH
                            drawRoundRect(
                                color = semantic.success,
                                topLeft = Offset(xLeft, cursorY),
                                size = Size(barWidth, okH),
                                cornerRadius = CornerRadius(6f, 6f),
                            )
                        }
                        if (divH > 0f) {
                            cursorY -= divH
                            drawRoundRect(
                                color = semantic.warning,
                                topLeft = Offset(xLeft, cursorY),
                                size = Size(barWidth, divH),
                                cornerRadius = CornerRadius(6f, 6f),
                            )
                        }
                        if (pendH > 0f) {
                            cursorY -= pendH
                            drawRoundRect(
                                color = pendingColor.copy(alpha = 0.7f),
                                topLeft = Offset(xLeft, cursorY),
                                size = Size(barWidth, pendH),
                                cornerRadius = CornerRadius(6f, 6f),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    points.forEach { point ->
                        Text(
                            text = point.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendRow(
    label: String,
    value: Int,
    color: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.size(6.dp))
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
    }
}
