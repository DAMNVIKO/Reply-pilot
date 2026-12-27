package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.core.DateFormatters
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.Business
import com.example.data.model.CartRecovery
import com.example.data.model.CartRecoveryStatus
import com.example.data.model.ChannelType
import com.example.data.model.Conversation
import com.example.data.model.Customer
import com.example.data.model.Lead
import com.example.data.model.LeadStage
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentKind
import com.example.data.model.PaymentRecord
import com.example.ui.components.DailyBarPoint
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.HorizontalBarRow
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.OrdersDoughnutChart
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.ResponsiveTwoColumnGrid
import com.example.ui.components.ResponsiveTwoPaneRow
import com.example.ui.components.SevenDayBarChart
import com.example.ui.components.StatusSlice
import com.example.ui.theme.ChannelInstagram
import com.example.ui.theme.ChannelTikTok
import com.example.ui.theme.ChannelWebsite
import com.example.ui.theme.ChannelWhatsApp
import com.example.ui.theme.LocalAdaptiveLayout
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import java.util.Calendar
import kotlin.math.roundToInt

private enum class AnalyticsRange(val label: String, val days: Int?) {
    SEVEN_DAYS("7 Days", 7),
    THIRTY_DAYS("30 Days", 30),
    ALL_TIME("All Time", null)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    business: Business,
    orders: List<Order>,
    payments: List<PaymentRecord>,
    customers: List<Customer>,
    leads: List<Lead>,
    conversations: List<Conversation>,
    carts: List<CartRecovery>,
    bookings: List<Booking>,
    isExpanded: Boolean,
    onOpenProfitTracker: () -> Unit,
    onOpenOrders: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    val cur = business.currency
    var range by remember { mutableStateOf(AnalyticsRange.THIRTY_DAYS) }

    val cutoffMillis = remember(range) {
        val d = range.days ?: return@remember null
        System.currentTimeMillis() - d * 24L * 60L * 60L * 1000L
    }

    val scopedOrders = remember(orders, cutoffMillis) {
        if (cutoffMillis == null) orders else orders.filter { (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= cutoffMillis }
    }
    val scopedPayments = remember(payments, cutoffMillis) {
        if (cutoffMillis == null) payments else payments.filter { (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= cutoffMillis }
    }
    val activeOrders = remember(scopedOrders) {
        scopedOrders.filter { it.orderStatusEnum() != OrderStatus.CANCELLED }
    }

    val grossSalesKobo = remember(activeOrders) { activeOrders.sumOf { it.totalKobo } }
    val collectedCashKobo = remember(activeOrders) { activeOrders.sumOf { it.amountPaidKobo } }
    val completedOrdersCount = remember(activeOrders) { activeOrders.count { it.orderStatusEnum() == OrderStatus.COMPLETED } }
    val avgOrderKobo = remember(activeOrders, grossSalesKobo) {
        if (activeOrders.isEmpty()) 0L else grossSalesKobo / activeOrders.size
    }

    val wonLeads = remember(leads) { leads.count { it.stageEnum() == LeadStage.WON } }
    val leadConvPct = remember(leads, wonLeads) {
        if (leads.isEmpty()) 0 else ((wonLeads * 100f) / leads.size.toFloat()).roundToInt()
    }
    val recoveredCarts = remember(carts) { carts.count { it.statusEnum() == CartRecoveryStatus.RECOVERED } }
    val cartRecoveryPct = remember(carts, recoveredCarts) {
        if (carts.isEmpty()) 0 else ((recoveredCarts * 100f) / carts.size.toFloat()).roundToInt()
    }
    val completedBookings = remember(bookings) { bookings.count { it.statusEnum() == BookingStatus.COMPLETED } }
    val bookingRatePct = remember(bookings, completedBookings) {
        if (bookings.isEmpty()) 0 else ((completedBookings * 100f) / bookings.size.toFloat()).roundToInt()
    }

    // 7-day bar chart data
    val sevenDayPoints = remember(scopedOrders, scopedPayments) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        (6 downTo 0).map { offset ->
            val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val start = dayCal.timeInMillis
            val end = start + 24L * 60L * 60L * 1000L
            val daySales = orders.filter {
                it.orderStatusEnum() != OrderStatus.CANCELLED &&
                    (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) in start until end
            }.sumOf { it.totalKobo }
            val dayPaid = payments.filter {
                it.kindEnum() == PaymentKind.PAYMENT &&
                    (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) in start until end
            }.sumOf { it.amountKobo }
            DailyBarPoint(
                label = DateFormatters.formatDayShort(dayCal.time),
                primaryKobo = daySales,
                secondaryKobo = dayPaid
            )
        }
    }

    // Order status slices
    val orderSlices = remember(scopedOrders) {
        listOf(
            StatusSlice("Pending", scopedOrders.count { it.orderStatusEnum() == OrderStatus.PENDING }, StatusWarning),
            StatusSlice(
                "Processing",
                scopedOrders.count { it.orderStatusEnum() == OrderStatus.CONFIRMED || it.orderStatusEnum() == OrderStatus.PROCESSING },
                StatusInfo
            ),
            StatusSlice("Dispatched", scopedOrders.count { it.orderStatusEnum() == OrderStatus.DISPATCHED }, Color(0xFF7C3AED)),
            StatusSlice("Completed", scopedOrders.count { it.orderStatusEnum() == OrderStatus.COMPLETED }, StatusSuccess),
            StatusSlice("Cancelled", scopedOrders.count { it.orderStatusEnum() == OrderStatus.CANCELLED }, StatusDanger)
        )
    }

    // Channel attribution from real conversations + leads
    val channelStats = remember(conversations, leads) {
        ChannelType.entries.map { ch ->
            val count = conversations.count { it.channelEnum() == ch } + leads.count { it.channelEnum() == ch }
            ch to count
        }.sortedByDescending { it.second }
    }
    val maxChannelCount = remember(channelStats) { (channelStats.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1) }

    // Top selling products
    val topProducts = remember(activeOrders) {
        activeOrders.flatMap { it.parsedItems() }
            .groupBy { it.productName.ifBlank { "Unnamed item" } }
            .map { (name, items) ->
                val qty = items.sumOf { it.quantity }.toInt()
                val revKobo = items.sumOf { it.unitPriceKobo * it.quantity }
                Triple(name, qty, revKobo)
            }
            .sortedByDescending { it.third }
            .take(5)
    }
    val maxProdQty = remember(topProducts) { (topProducts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1) }

    // Top customers
    val topCustomers = remember(customers) {
        customers.filter { it.totalSpentKobo > 0L }
            .sortedByDescending { it.totalSpentKobo }
            .take(5)
    }
    val maxCustomerSpend = remember(topCustomers) {
        (topCustomers.maxOfOrNull { (it.totalSpentKobo / 100L).toInt() } ?: 1).coerceAtLeast(1)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            PageHeader(
                title = "Analytics",
                subtitle = "Live sales reports, conversion metrics, and channel performance from your records",
                primaryActionLabel = "Open Profit Tracker",
                primaryActionIcon = Icons.Rounded.MonetizationOn,
                onPrimaryAction = onOpenProfitTracker,
                secondaryActionLabel = "View Orders",
                onSecondaryAction = onOpenOrders
            )
        }

        // Date Range Filter
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AnalyticsRange.entries.forEach { option ->
                    FilterChip(
                        selected = range == option,
                        onClick = { range = option },
                        shape = CircleShape,
                        label = { Text(option.label) },
                        modifier = Modifier.testTag("analytics_range_${option.name.lowercase()}")
                    )
                }
            }
        }

        // Adaptive KPI Grid (2x2 on Mobile & Tablet, 4-across on Desktop)
        item {
            val adaptive = LocalAdaptiveLayout.current
            ResponsiveTwoColumnGrid(
                isExpanded = adaptive.isExpanded || (isExpanded && !adaptive.isMedium),
                items = listOf(
                    { mod ->
                        KpiMetricCard(
                            label = "Gross Sales",
                            value = CurrencyFormat.formatNaira(grossSalesKobo, cur),
                            hint = "${activeOrders.size} orders · $completedOrdersCount completed",
                            icon = Icons.Rounded.ReceiptLong,
                            iconTint = tokens.primaryBrand,
                            iconContainer = tokens.accentSoft,
                            onClick = onOpenOrders,
                            modifier = mod.testTag("analytics_kpi_gross_sales")
                        )
                    },
                    { mod ->
                        KpiMetricCard(
                            label = "Avg Order Value",
                            value = CurrencyFormat.formatNaira(avgOrderKobo, cur),
                            hint = "Collected: ${CurrencyFormat.formatNaira(collectedCashKobo, cur)}",
                            icon = Icons.Rounded.BarChart,
                            iconTint = StatusInfo,
                            iconContainer = StatusInfoContainer,
                            onClick = onOpenProfitTracker,
                            modifier = mod.testTag("analytics_kpi_avg_order")
                        )
                    },
                    { mod ->
                        KpiMetricCard(
                            label = "Lead Conversion",
                            value = "$leadConvPct%",
                            hint = "$wonLeads won of ${leads.size} leads",
                            icon = Icons.Rounded.AutoGraph,
                            iconTint = StatusSuccess,
                            iconContainer = StatusSuccessContainer,
                            onClick = onOpenOrders,
                            modifier = mod.testTag("analytics_kpi_lead_conv")
                        )
                    },
                    { mod ->
                        KpiMetricCard(
                            label = "Cart Recovery",
                            value = "$cartRecoveryPct%",
                            hint = "$recoveredCarts/${carts.size} carts · $bookingRatePct% bookings done",
                            icon = Icons.Rounded.ShoppingCartCheckout,
                            iconTint = StatusWarning,
                            iconContainer = StatusWarningContainer,
                            onClick = onOpenOrders,
                            modifier = mod.testTag("analytics_kpi_cart_recovery")
                        )
                    }
                )
            )
        }

        if (orders.isEmpty() && leads.isEmpty() && conversations.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.BarChart,
                    title = "No analytics records yet",
                    message = "Create your first order, lead, or customer conversation to unlock real-time sales charts and channel insights."
                )
            }
        } else {
            // 7-Day Sales vs Collections + Order Status Breakdown (Side-by-side on Tablet & Desktop)
            item {
                ResponsiveTwoPaneRow(
                    firstPane = { mod ->
                        ReplyPilotCard(modifier = mod) {
                            Text(
                                text = "7-Day Sales vs Collections",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            SevenDayBarChart(
                                points = sevenDayPoints,
                                primaryLabel = "Sales",
                                secondaryLabel = "Collected",
                                currencySymbol = cur
                            )
                        }
                    },
                    secondPane = { mod ->
                        ReplyPilotCard(modifier = mod) {
                            Text(
                                text = "Order Fulfillment Breakdown (${range.label})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OrdersDoughnutChart(
                                slices = orderSlices,
                                totalCount = scopedOrders.size
                            )
                        }
                    }
                )
            }

            // Channel Attribution + Top Products (Side-by-side on Tablet & Desktop)
            item {
                ResponsiveTwoPaneRow(
                    firstPane = { mod ->
                        ReplyPilotCard(modifier = mod) {
                            Text(
                                text = "Channel Attribution (Inbox + Leads)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                channelStats.forEach { (ch, cnt) ->
                                    val color = when (ch) {
                                        ChannelType.WHATSAPP -> ChannelWhatsApp
                                        ChannelType.INSTAGRAM -> ChannelInstagram
                                        ChannelType.TIKTOK -> ChannelTikTok
                                        ChannelType.WEBSITE_CHAT -> ChannelWebsite
                                    }
                                    HorizontalBarRow(
                                        label = ch.label,
                                        count = cnt,
                                        maxCount = maxChannelCount,
                                        valueText = "$cnt interactions",
                                        barColor = color
                                    )
                                }
                            }
                        }
                    },
                    secondPane = { mod ->
                        ReplyPilotCard(modifier = mod) {
                            Text(
                                text = "Top Selling Products (${range.label})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            if (topProducts.isEmpty()) {
                                Text(
                                    text = "Complete orders in this period to view product rankings.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.mutedText
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    topProducts.forEach { (name, qty, rev) ->
                                        HorizontalBarRow(
                                            label = name,
                                            count = qty,
                                            maxCount = maxProdQty,
                                            valueText = "$qty sold · ${CurrencyFormat.formatNaira(rev, cur)}",
                                            barColor = tokens.primaryBrand
                                        )
                                    }
                                }
                            }
                        }
                    }
                )
            }

            // Top Customers
            if (topCustomers.isNotEmpty()) {
                item {
                    ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Top Customers by Spend",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            topCustomers.forEach { c ->
                                HorizontalBarRow(
                                    label = c.name,
                                    count = (c.totalSpentKobo / 100L).toInt(),
                                    maxCount = maxCustomerSpend,
                                    valueText = "${c.totalOrders} orders · ${CurrencyFormat.formatNaira(c.totalSpentKobo, cur)}",
                                    barColor = StatusSuccess
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
