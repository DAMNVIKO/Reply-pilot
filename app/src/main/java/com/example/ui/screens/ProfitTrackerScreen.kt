package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.core.DateFormatters
import com.example.data.model.Business
import com.example.data.model.BusinessExpense
import com.example.data.model.ExpenseCategory
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.ui.components.AdaptiveFormModal
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.HeroGradientBanner
import com.example.ui.components.HorizontalBarRow
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.ResponsiveFieldPair
import com.example.ui.components.ResponsiveTwoColumnGrid
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalAdaptiveLayout
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import kotlin.math.roundToInt

data class ProfitSummary(
    val grossSalesKobo: Long,
    val completedSalesKobo: Long,
    val collectedCashKobo: Long,
    val unpaidReceivablesKobo: Long,
    val productCogsKobo: Long,
    val deliveryExpenseKobo: Long,
    val operatingExpenseKobo: Long,
    val grossMarginKobo: Long,
    val netProfitKobo: Long,
    val collectedNetProfitKobo: Long,
    val profitMarginPct: Int
)

fun computeProfitSummary(
    orders: List<Order>,
    expenses: List<BusinessExpense>
): ProfitSummary {
    val activeOrders = orders.filter { it.orderStatusEnum() != OrderStatus.CANCELLED }
    val grossSales = activeOrders.sumOf { it.totalKobo }
    val completedSales = activeOrders.filter { it.orderStatusEnum() == OrderStatus.COMPLETED }.sumOf { it.totalKobo }
    val collected = activeOrders.sumOf { it.amountPaidKobo }
    val receivables = activeOrders.sumOf { it.outstandingKobo }
    val cogs = activeOrders.sumOf { order ->
        order.parsedItems().sumOf { it.costPriceKobo * it.quantity }
    }
    val deliveryCosts = activeOrders.sumOf { it.deliveryExpenseKobo ?: 0L }
    val operatingCosts = expenses.sumOf { it.amountKobo }
    val grossMargin = grossSales - cogs
    val netProfit = grossSales - cogs - deliveryCosts - operatingCosts
    val collectedNet = collected - cogs - deliveryCosts - operatingCosts
    val marginPct = if (grossSales > 0L) ((netProfit * 100.0) / grossSales.toDouble()).roundToInt() else 0

    return ProfitSummary(
        grossSalesKobo = grossSales,
        completedSalesKobo = completedSales,
        collectedCashKobo = collected,
        unpaidReceivablesKobo = receivables,
        productCogsKobo = cogs,
        deliveryExpenseKobo = deliveryCosts,
        operatingExpenseKobo = operatingCosts,
        grossMarginKobo = grossMargin,
        netProfitKobo = netProfit,
        collectedNetProfitKobo = collectedNet,
        profitMarginPct = marginPct
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfitTrackerScreen(
    business: Business,
    orders: List<Order>,
    expenses: List<BusinessExpense>,
    isExpanded: Boolean,
    onSaveExpense: (
        expenseId: String?,
        title: String,
        category: ExpenseCategory,
        amountKobo: Long,
        expenseDateIso: String,
        notes: String?
    ) -> Unit,
    onDeleteExpense: (BusinessExpense) -> Unit,
    onOpenAnalytics: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    val cur = business.currency

    var selectedCategory by remember { mutableStateOf<ExpenseCategory?>(null) }
    var editingExpense by remember { mutableStateOf<BusinessExpense?>(null) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }

    val summary = remember(orders, expenses) { computeProfitSummary(orders, expenses) }
    val activeOrders = remember(orders) { orders.filter { it.orderStatusEnum() != OrderStatus.CANCELLED } }

    val categoryTotals = remember(expenses) {
        ExpenseCategory.entries.map { cat ->
            cat to expenses.filter { it.categoryEnum() == cat }.sumOf { it.amountKobo }
        }.filter { it.second > 0L }.sortedByDescending { it.second }
    }
    val maxCategoryKobo = remember(categoryTotals) {
        ((categoryTotals.maxOfOrNull { it.second } ?: 100L) / 100L).toInt().coerceAtLeast(1)
    }

    val filteredExpenses = remember(expenses, selectedCategory) {
        if (selectedCategory == null) expenses else expenses.filter { it.categoryEnum() == selectedCategory }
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
                title = "Profit Tracker",
                subtitle = "Real-time Revenue, Product COGS, Rider Costs & Operating Expenses",
                primaryActionLabel = "Log Expense",
                primaryActionIcon = Icons.Rounded.Add,
                onPrimaryAction = {
                    editingExpense = null
                    showAddExpenseDialog = true
                },
                secondaryActionLabel = "Sales Analytics",
                onSecondaryAction = onOpenAnalytics
            )
        }

        // Financial Hero Summary
        item {
            HeroGradientBanner(modifier = Modifier.fillMaxWidth().testTag("profit_hero_card")) {
                Text(
                    text = "Net Business Profit",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.78f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = CurrencyFormat.formatNaira(summary.netProfitKobo, cur),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.testTag("net_profit_value")
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        label = "${summary.profitMarginPct}% Net Margin",
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White
                    )
                    StatusPill(
                        label = "Cash Net Profit: ${CurrencyFormat.formatNaira(summary.collectedNetProfitKobo, cur)}",
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White
                    )
                    if (summary.unpaidReceivablesKobo > 0L) {
                        StatusPill(
                            label = "Unpaid Receivables: ${CurrencyFormat.formatNaira(summary.unpaidReceivablesKobo, cur)}",
                            containerColor = Color(0xFFFBBF24).copy(alpha = 0.25f),
                            contentColor = Color(0xFFFEF3C7)
                        )
                    }
                }
            }
        }

        // 4 KPI Cards
        item {
            val adaptive = LocalAdaptiveLayout.current
            ResponsiveTwoColumnGrid(
                isExpanded = adaptive.isExpanded || (isExpanded && !adaptive.isMedium),
                items = listOf(
                    { mod ->
                        KpiMetricCard(
                            label = "Order Revenue",
                            value = CurrencyFormat.formatNaira(summary.grossSalesKobo, cur),
                            hint = "Completed: ${CurrencyFormat.formatNaira(summary.completedSalesKobo, cur)}",
                            icon = Icons.Rounded.MonetizationOn,
                            iconTint = StatusSuccess,
                            iconContainer = StatusSuccessContainer,
                            onClick = onOpenAnalytics,
                            modifier = mod
                        )
                    },
                    { mod ->
                        KpiMetricCard(
                            label = "Product COGS",
                            value = CurrencyFormat.formatNaira(summary.productCogsKobo, cur),
                            hint = "Gross margin: ${CurrencyFormat.formatNaira(summary.grossMarginKobo, cur)}",
                            icon = Icons.Rounded.ReceiptLong,
                            iconTint = tokens.primaryBrand,
                            iconContainer = tokens.accentSoft,
                            onClick = {},
                            modifier = mod
                        )
                    },
                    { mod ->
                        KpiMetricCard(
                            label = "Delivery Costs",
                            value = CurrencyFormat.formatNaira(summary.deliveryExpenseKobo, cur),
                            hint = "Rider dispatch expenses",
                            icon = Icons.Rounded.LocalShipping,
                            iconTint = StatusWarning,
                            iconContainer = StatusWarningContainer,
                            onClick = {},
                            modifier = mod
                        )
                    },
                    { mod ->
                        KpiMetricCard(
                            label = "Operating Costs",
                            value = CurrencyFormat.formatNaira(summary.operatingExpenseKobo, cur),
                            hint = "${expenses.size} logged expenses",
                            icon = Icons.Rounded.TrendingDown,
                            iconTint = StatusDanger,
                            iconContainer = StatusDangerContainer,
                            onClick = { showAddExpenseDialog = true },
                            modifier = mod
                        )
                    }
                )
            )
        }

        // Operating Expense Breakdown by Category
        if (categoryTotals.isNotEmpty()) {
            item {
                ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Operating Expenses by Category",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        categoryTotals.forEach { (cat, totalKobo) ->
                            HorizontalBarRow(
                                label = cat.label,
                                count = (totalKobo / 100L).toInt(),
                                maxCount = maxCategoryKobo,
                                valueText = CurrencyFormat.formatNaira(totalKobo, cur),
                                barColor = StatusDanger
                            )
                        }
                    }
                }
            }
        }

        // Operating Expense Filter + List Header
        item {
            Text(
                text = "Operating Expenses Ledger (${filteredExpenses.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    shape = CircleShape,
                    label = { Text("All") }
                )
                ExpenseCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        shape = CircleShape,
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        if (filteredExpenses.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Savings,
                    title = "No operating expenses logged",
                    message = "Record fuel, rent, packaging, ads, or payroll so your Net Profit calculation reflects true store margins.",
                    actionLabel = "Log Expense",
                    onAction = {
                        editingExpense = null
                        showAddExpenseDialog = true
                    }
                )
            }
        } else {
            items(filteredExpenses, key = { it.id }) { exp ->
                ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("expense_card_${exp.id}")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${exp.categoryEnum().label} · ${exp.expenseDateIso}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText
                            )
                            if (!exp.notes.isNullOrBlank()) {
                                Text(exp.notes, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = CurrencyFormat.formatNaira(exp.amountKobo, cur),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = StatusDanger
                            )
                            IconButton(onClick = {
                                editingExpense = exp
                                showAddExpenseDialog = true
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit expense")
                            }
                            IconButton(onClick = { onDeleteExpense(exp) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete expense", tint = StatusDanger)
                            }
                        }
                    }
                }
            }
        }

        // Per-Order Profit Ledger
        if (activeOrders.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Order Margin Breakdown (${activeOrders.size} orders)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(activeOrders.take(15), key = { "margin_${it.id}" }) { order ->
                val cogs = order.parsedItems().sumOf { it.costPriceKobo * it.quantity }
                val riderCost = order.deliveryExpenseKobo ?: 0L
                val orderProfit = order.totalKobo - cogs - riderCost
                ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${order.orderNumber} · ${order.customerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Rev ${CurrencyFormat.formatNaira(order.totalKobo, cur)} · COGS ${CurrencyFormat.formatNaira(cogs, cur)} · Delivery ${CurrencyFormat.formatNaira(riderCost, cur)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText
                            )
                        }
                        StatusPill(
                            label = "Net ${CurrencyFormat.formatNaira(orderProfit, cur)}",
                            containerColor = if (orderProfit >= 0L) StatusSuccessContainer else StatusDangerContainer,
                            contentColor = if (orderProfit >= 0L) StatusSuccess else StatusDanger
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showAddExpenseDialog) {
        ExpenseFormDialog(
            initial = editingExpense,
            currency = cur,
            onDismiss = { showAddExpenseDialog = false },
            onSave = { title, cat, amountKobo, dateIso, notes ->
                onSaveExpense(editingExpense?.id, title, cat, amountKobo, dateIso, notes)
                showAddExpenseDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpenseFormDialog(
    initial: BusinessExpense?,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (String, ExpenseCategory, Long, String, String?) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember { mutableStateOf(initial?.categoryEnum() ?: ExpenseCategory.LOGISTICS_FUEL) }
    var amountNaira by remember { mutableStateOf(initial?.let { CurrencyFormat.koboToEditableNaira(it.amountKobo) }.orEmpty()) }
    var dateIso by remember { mutableStateOf(initial?.expenseDateIso?.ifBlank { DateFormatters.todayIso() } ?: DateFormatters.todayIso()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }

    val amountKobo = CurrencyFormat.parseNairaInputToKobo(amountNaira)

    AdaptiveFormModal(
        title = if (initial == null) "Log Operating Expense" else "Edit Expense",
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = { onSave(title.trim(), category, amountKobo, dateIso.trim(), notes.trim().ifBlank { null }) },
                enabled = title.isNotBlank() && amountKobo > 0L,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("save_expense_button")
            ) {
                Text("Save Expense")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Cancel") }
        }
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Expense title *") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("expense_title_input")
        )
        ResponsiveFieldPair(
            firstField = { mod ->
                OutlinedTextField(
                    value = amountNaira,
                    onValueChange = { amountNaira = it },
                    label = { Text("Amount ($currency) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = mod.testTag("expense_amount_input")
                )
            },
            secondField = { mod ->
                OutlinedTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = mod
                )
            }
        )
        Text("Category:", style = MaterialTheme.typography.labelSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ExpenseCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    shape = CircleShape,
                    label = { Text(cat.label) }
                )
            }
        }
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes (optional)") },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
