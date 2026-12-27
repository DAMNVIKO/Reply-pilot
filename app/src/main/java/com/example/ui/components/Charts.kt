package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.core.VisitorFunnelStage
import com.example.ui.theme.LocalBrandTokens

data class DailyBarPoint(
    val label: String,
    val primaryKobo: Long,
    val secondaryKobo: Long = 0L
)

data class StatusSlice(
    val label: String,
    val count: Int,
    val color: Color
)

@Composable
fun SevenDayBarChart(
    points: List<DailyBarPoint>,
    primaryLabel: String,
    secondaryLabel: String? = null,
    currencySymbol: String = "₦",
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    val primaryColor = tokens.primaryBrand
    val secondaryColor = tokens.primaryBrand.copy(alpha = 0.28f)
    val trackColor = tokens.subtleSurface
    val gridColor = tokens.cardBorder.copy(alpha = 0.4f)
    val maxVal = (points.maxOfOrNull { maxOf(it.primaryKobo, it.secondaryKobo) } ?: 0L).coerceAtLeast(100L)
    val weekTotal = points.sumOf { it.primaryKobo }
    val collectedTotal = points.sumOf { it.secondaryKobo }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = primaryColor, label = primaryLabel)
                if (!secondaryLabel.isNullOrBlank()) {
                    LegendDot(color = secondaryColor, label = secondaryLabel)
                }
            }
            if (weekTotal > 0L) {
                StatusPill(
                    label = if (secondaryLabel != null) {
                        "${CurrencyFormat.formatNaira(collectedTotal, currencySymbol)} / ${CurrencyFormat.formatNaira(weekTotal, currencySymbol)}"
                    } else {
                        CurrencyFormat.formatNaira(weekTotal, currencySymbol)
                    },
                    containerColor = tokens.accentSoft,
                    contentColor = tokens.onAccentSoft
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
        ) {
            val h = size.height
            val w = size.width
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                val y = h * (1f - frac)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 0.8.dp.toPx()
                )
            }
            if (points.isNotEmpty()) {
                val slotWidth = w / points.size.toFloat()
                val hasSecondary = secondaryLabel != null
                val barWidth = if (hasSecondary) (slotWidth * 0.27f) else (slotWidth * 0.42f)
                val pillRadius = CornerRadius(barWidth / 2f, barWidth / 2f)

                points.forEachIndexed { idx, pt ->
                    val centerX = slotWidth * idx + slotWidth / 2f
                    val pRatio = (pt.primaryKobo.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                    val pHeight = (h * pRatio).coerceAtLeast(if (pt.primaryKobo > 0L) 10.dp.toPx() else 4.dp.toPx())

                    if (hasSecondary) {
                        val sRatio = (pt.secondaryKobo.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                        val sHeight = (h * sRatio).coerceAtLeast(if (pt.secondaryKobo > 0L) 10.dp.toPx() else 4.dp.toPx())
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(centerX - barWidth - 2.dp.toPx(), 0f),
                            size = Size(barWidth * 2f + 4.dp.toPx(), h),
                            cornerRadius = pillRadius
                        )
                        drawRoundRect(
                            color = primaryColor,
                            topLeft = Offset(centerX - barWidth - 2.dp.toPx(), h - pHeight),
                            size = Size(barWidth, pHeight),
                            cornerRadius = pillRadius
                        )
                        drawRoundRect(
                            color = secondaryColor,
                            topLeft = Offset(centerX + 2.dp.toPx(), h - sHeight),
                            size = Size(barWidth, sHeight),
                            cornerRadius = pillRadius
                        )
                    } else {
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(centerX - barWidth / 2f, 0f),
                            size = Size(barWidth, h),
                            cornerRadius = pillRadius
                        )
                        drawRoundRect(
                            color = primaryColor,
                            topLeft = Offset(centerX - barWidth / 2f, h - pHeight),
                            size = Size(barWidth, pHeight),
                            cornerRadius = pillRadius
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.mutedText,
                    fontWeight = if (pt.primaryKobo > 0L) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
fun OrdersDoughnutChart(
    slices: List<StatusSlice>,
    totalCount: Int,
    modifier: Modifier = Modifier,
    centerLabel: String = "Orders"
) {
    val tokens = LocalBrandTokens.current
    val emptyRing = tokens.cardBorder.copy(alpha = 0.65f)
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val stackVertically = maxWidth < 310.dp
        val ringVisual: @Composable () -> Unit = {
            Box(
                modifier = Modifier.size(120.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(112.dp)) {
                    val strokeWidth = 17.dp.toPx()
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                    if (totalCount <= 0 || slices.sumOf { it.count } <= 0) {
                        drawArc(
                            color = emptyRing,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    } else {
                        val activeSlices = slices.filter { it.count > 0 }
                        val total = activeSlices.sumOf { it.count }.toFloat()
                        var startAngle = -90f
                        val capStyle = if (activeSlices.size == 1) StrokeCap.Butt else StrokeCap.Round
                        val gapAngle = if (activeSlices.size == 1) 0f else 12f
                        activeSlices.forEach { slice ->
                            val sweep = (slice.count / total) * 360f
                            drawArc(
                                color = slice.color,
                                startAngle = startAngle + gapAngle / 2f,
                                sweepAngle = (sweep - gapAngle).coerceAtLeast(3f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = capStyle)
                            )
                            startAngle += sweep
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = totalCount.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = centerLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText
                    )
                }
            }
        }
        val legendBlock: @Composable (Modifier) -> Unit = { legMod ->
            Column(
                modifier = legMod,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                slices.forEach { slice ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(slice.color)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = slice.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = slice.count.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (stackVertically) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ringVisual()
                legendBlock(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                ringVisual()
                legendBlock(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun HorizontalBarRow(
    label: String,
    count: Int,
    maxCount: Int,
    valueText: String,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    val targetFraction = if (maxCount <= 0) 0f else (count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
    val fraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "horizontal_bar"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.mutedText
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(tokens.subtleSurface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalBrandTokens.current.mutedText
        )
    }
}

@Composable
fun ConversionFunnelChart(
    stages: List<VisitorFunnelStage>,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        stages.forEachIndexed { idx, stage ->
            val targetFraction = (stage.overallRatePct / 100f).coerceIn(0.04f, 1f)
            val animatedWidth by animateFloatAsState(
                targetValue = if (stage.count == 0) 0f else targetFraction,
                animationSpec = tween(durationMillis = 480),
                label = "funnel_bar_$idx"
            )
            val barColor = tokens.primaryBrand.copy(alpha = (1f - idx * 0.16f).coerceAtLeast(0.42f))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${idx + 1}. ${stage.label}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stage.hint,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${stage.count}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPill(
                            label = "${stage.overallRatePct}%",
                            containerColor = tokens.accentSoft,
                            contentColor = tokens.onAccentSoft
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(tokens.subtleSurface)
                ) {
                    if (animatedWidth > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedWidth)
                                .height(12.dp)
                                .clip(CircleShape)
                                .background(barColor)
                        )
                    }
                }
                if (idx < stages.lastIndex) {
                    val next = stages[idx + 1]
                    val retainedPct = if (stage.count <= 0) 0 else ((next.count * 100f) / stage.count).toInt()
                    val dropOffPct = (100 - retainedPct).coerceIn(0, 100)
                    Surface(
                        color = tokens.subtleSurface,
                        border = BorderStroke(0.75.dp, tokens.cardBorder.copy(alpha = 0.55f)),
                        shape = CircleShape
                    ) {
                        Text(
                            text = "Step retention: $retainedPct%  ·  Drop-off: $dropOffPct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.mutedText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}
