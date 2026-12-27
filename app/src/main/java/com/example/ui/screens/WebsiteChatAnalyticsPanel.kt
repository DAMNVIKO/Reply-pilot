package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdsClick
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AnalyticsBreakdownItem
import com.example.core.CurrencyFormat
import com.example.core.VisitorAnalyticsSummary
import com.example.data.model.Business
import com.example.ui.components.ConversionFunnelChart
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.HorizontalBarRow
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.OrdersDoughnutChart
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.ResponsiveTwoColumnGrid
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusSlice
import com.example.ui.theme.ChannelWebsite
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusPurple
import com.example.ui.theme.StatusPurpleContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import java.util.Locale

@Composable
fun WebsiteChatAnalyticsPanel(
    business: Business,
    summary: VisitorAnalyticsSummary,
    webThreadsTotal: Int,
    webThreadsResolved: Int,
    isExpanded: Boolean,
    onTrackVisitorClick: () -> Unit,
    onFilterActiveVisitors: () -> Unit,
    onOpenCarts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current

    if (summary.totalVisitors == 0 && webThreadsTotal == 0) {
        EmptyStatePanel(
            icon = Icons.Rounded.Analytics,
            title = "No visitor analytics yet",
            message = "Track live storefront visitors or start a website chat conversation to measure active sessions, bounce rates, and conversion funnels.",
            actionLabel = "Track Storefront Visitor",
            onAction = onTrackVisitorClick,
            modifier = modifier.testTag("website_analytics_empty")
        )
        return
    }

    val qualifiedTotal = summary.convertedCount + summary.handedOverCount
    val engagedIdle = (summary.totalVisitors - summary.activeSessionsCount - summary.convertedCount - summary.bouncedCount)
        .coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("website_analytics_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Uniform KPI grid derived from tracked sessions & web threads
        ResponsiveTwoColumnGrid(
            isExpanded = isExpanded,
            items = listOf(
                { mod ->
                    KpiMetricCard(
                        label = "Active Sessions",
                        value = summary.activeSessionsCount.toString(),
                        hint = "${summary.totalVisitors} total tracked",
                        icon = Icons.Rounded.Visibility,
                        iconTint = ChannelWebsite,
                        iconContainer = ChannelWebsite.copy(alpha = 0.14f),
                        onClick = onFilterActiveVisitors,
                        modifier = mod.testTag("analytics_kpi_active_sessions")
                    )
                },
                { mod ->
                    KpiMetricCard(
                        label = "Bounce Rate",
                        value = "${summary.bounceRatePct}%",
                        hint = "${summary.bouncedCount} single-page exits",
                        icon = Icons.Rounded.TrendingDown,
                        iconTint = if (summary.bounceRatePct >= 50) StatusDanger else StatusWarning,
                        iconContainer = if (summary.bounceRatePct >= 50) StatusDangerContainer else StatusWarningContainer,
                        onClick = onFilterActiveVisitors,
                        modifier = mod.testTag("analytics_kpi_bounce_rate")
                    )
                },
                { mod ->
                    KpiMetricCard(
                        label = "Conversion Rate",
                        value = "${summary.overallConversionRatePct}%",
                        hint = "$qualifiedTotal converted/handed over",
                        icon = Icons.Rounded.TrendingUp,
                        iconTint = StatusSuccess,
                        iconContainer = StatusSuccessContainer,
                        onClick = onFilterActiveVisitors,
                        modifier = mod.testTag("analytics_kpi_conversion_rate")
                    )
                },
                { mod ->
                    val avgMinFormatted = String.format(Locale.US, "%.1fm avg", summary.avgSessionMinutes)
                    KpiMetricCard(
                        label = "Cart Pipeline",
                        value = CurrencyFormat.formatNaira(summary.totalCartValueKobo, business.currency),
                        hint = "${summary.cartEngagementCount} carts · $avgMinFormatted",
                        icon = Icons.Rounded.ShoppingCart,
                        iconTint = StatusPurple,
                        iconContainer = StatusPurpleContainer,
                        onClick = onOpenCarts,
                        modifier = mod.testTag("analytics_kpi_cart_pipeline")
                    )
                }
            )
        )

        // Conversion Funnel + Session Status Split
        if (isExpanded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                FunnelBreakdownCard(
                    summary = summary,
                    modifier = Modifier.weight(1.25f)
                )
                SessionHealthCard(
                    summary = summary,
                    engagedIdle = engagedIdle,
                    webThreadsTotal = webThreadsTotal,
                    webThreadsResolved = webThreadsResolved,
                    modifier = Modifier.weight(0.95f)
                )
            }
        } else {
            FunnelBreakdownCard(summary = summary)
            SessionHealthCard(
                summary = summary,
                engagedIdle = engagedIdle,
                webThreadsTotal = webThreadsTotal,
                webThreadsResolved = webThreadsResolved
            )
        }

        // Top Pages + Referrer Sources + Device Split
        if (isExpanded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                BreakdownCard(
                    title = "Top Storefront Pages",
                    subtitle = "Most viewed paths across tracked visitors",
                    icon = Icons.Rounded.Language,
                    items = summary.topPages,
                    emptyText = "No storefront paths logged yet.",
                    barColor = ChannelWebsite,
                    modifier = Modifier.weight(1f).testTag("analytics_top_pages_card")
                )
                BreakdownCard(
                    title = "Traffic Referrers",
                    subtitle = "Where storefront sessions originated",
                    icon = Icons.Rounded.AdsClick,
                    items = summary.referrerBreakdown,
                    emptyText = "No referrer sources recorded yet.",
                    barColor = tokens.primaryBrand,
                    modifier = Modifier.weight(1f).testTag("analytics_referrers_card")
                )
                BreakdownCard(
                    title = "Device Breakdown",
                    subtitle = "Mobile vs desktop visitor distribution",
                    icon = Icons.Rounded.Devices,
                    items = summary.deviceBreakdown,
                    emptyText = "No device data recorded yet.",
                    barColor = StatusPurple,
                    modifier = Modifier.weight(1f).testTag("analytics_devices_card")
                )
            }
        } else {
            BreakdownCard(
                title = "Top Storefront Pages",
                subtitle = "Most viewed paths across tracked visitors",
                icon = Icons.Rounded.Language,
                items = summary.topPages,
                emptyText = "No storefront paths logged yet.",
                barColor = ChannelWebsite,
                modifier = Modifier.testTag("analytics_top_pages_card")
            )
            BreakdownCard(
                title = "Traffic Referrers",
                subtitle = "Where storefront sessions originated",
                icon = Icons.Rounded.AdsClick,
                items = summary.referrerBreakdown,
                emptyText = "No referrer sources recorded yet.",
                barColor = tokens.primaryBrand,
                modifier = Modifier.testTag("analytics_referrers_card")
            )
            BreakdownCard(
                title = "Device Breakdown",
                subtitle = "Mobile vs desktop visitor distribution",
                icon = Icons.Rounded.Devices,
                items = summary.deviceBreakdown,
                emptyText = "No device data recorded yet.",
                barColor = StatusPurple,
                modifier = Modifier.testTag("analytics_devices_card")
            )
        }
    }
}

@Composable
private fun FunnelBreakdownCard(
    summary: VisitorAnalyticsSummary,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    ReplyPilotCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("analytics_conversion_funnel_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Visitor Conversion Funnel",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Storefront arrival → multi-page engagement → chat/cart → conversion",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
            }
            StatusPill(
                label = "${summary.overallConversionRatePct}% Overall",
                containerColor = StatusSuccessContainer,
                contentColor = StatusSuccess
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        ConversionFunnelChart(stages = summary.funnelStages)
    }
}

@Composable
private fun SessionHealthCard(
    summary: VisitorAnalyticsSummary,
    engagedIdle: Int,
    webThreadsTotal: Int,
    webThreadsResolved: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    ReplyPilotCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("analytics_session_health_card")
    ) {
        Text(
            text = "Session Engagement & Depth",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Live status breakdown and dwell-time averages",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.mutedText
        )
        Spacer(modifier = Modifier.height(14.dp))
        OrdersDoughnutChart(
            slices = listOf(
                StatusSlice("Active (Browse/Chat)", summary.activeSessionsCount, ChannelWebsite),
                StatusSlice("Handed Over / Sold", summary.convertedCount + summary.handedOverCount, StatusSuccess),
                StatusSlice("Bounced Exit", summary.bouncedCount, StatusDanger),
                StatusSlice("Idle (Engaged)", engagedIdle, StatusWarning)
            ),
            totalCount = summary.totalVisitors,
            centerLabel = "Sessions"
        )
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
            color = tokens.subtleSurface,
            border = BorderStroke(1.dp, tokens.cardBorder),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = tokens.primaryBrand,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text("Avg Depth & Dwell", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        val depthText = String.format(
                            Locale.US,
                            "%.1f pages/session · %.1f min avg",
                            summary.avgPagesPerSession,
                            summary.avgSessionMinutes
                        )
                        Text(
                            text = depthText,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                }
                StatusPill(
                    label = "$webThreadsResolved/$webThreadsTotal Resolved",
                    containerColor = StatusInfoContainer,
                    contentColor = StatusInfo
                )
            }
        }
    }
}

@Composable
private fun BreakdownCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    items: List<AnalyticsBreakdownItem>,
    emptyText: String,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    val maxCount = items.maxOfOrNull { it.count } ?: 1
    ReplyPilotCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = barColor,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (items.isEmpty()) {
            Box(modifier = Modifier.padding(vertical = 8.dp)) {
                Text(emptyText, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { item ->
                    HorizontalBarRow(
                        label = item.label,
                        count = item.count,
                        maxCount = maxCount,
                        valueText = "${item.count} (${item.sharePct}%)",
                        barColor = barColor
                    )
                }
            }
        }
    }
}
