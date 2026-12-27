package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quickreply
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.core.DateFormatters
import com.example.core.SystemActions
import com.example.data.model.Business
import com.example.data.model.Conversation
import com.example.data.model.ConversationStatus
import com.example.data.model.FollowUp
import com.example.data.model.FollowUpStatus
import com.example.data.model.Lead
import com.example.data.model.LeadStage
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentGatewayProvider
import com.example.data.model.PaymentRecord
import com.example.data.model.Product
import com.example.ui.components.DailyBarPoint
import com.example.ui.components.HeroGradientBanner
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.OrdersDoughnutChart
import com.example.ui.components.PageHeader
import com.example.ui.components.QuickActionTile
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.ResponsiveTwoPaneRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.SevenDayBarChart
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusSlice
import com.example.ui.navigation.Routes
import com.example.ui.theme.LocalAdaptiveLayout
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
import java.util.Calendar
import java.util.Date

private enum class DateScope(val label: String, val days: Int?) {
    TODAY("Today", 1),
    WEEK("7 Days", 7),
    MONTH("30 Days", 30),
    ALL("All Time", null)
}

private data class QuickActionSpec(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val container: Color,
    val route: String
)

private data class KpiSpec(
    val label: String,
    val value: String,
    val hint: String,
    val icon: ImageVector,
    val tint: Color,
    val container: Color,
    val route: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    business: Business,
    conversations: List<Conversation>,
    leads: List<Lead>,
    orders: List<Order>,
    payments: List<PaymentRecord>,
    products: List<Product>,
    followUps: List<FollowUp>,
    isExpanded: Boolean,
    onNavigate: (String) -> Unit,
    onToggleFollowUp: (FollowUp) -> Unit,
    onLoadStarterData: () -> Unit = {}
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    val cur = business.currency
    var selectedScope by remember { mutableStateOf(DateScope.WEEK) }
    val waMetaUrl = remember(business) { business.buildWhatsAppMetaLink() }
    val gatewayActive = business.paymentGatewayEnabled == true && business.paymentGatewayProviderEnum() != PaymentGatewayProvider.NONE

    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    val ownerFirst = business.ownerName?.trim()?.substringBefore(" ")?.ifBlank { "Owner" } ?: "Owner"

    val nowMs = System.currentTimeMillis()
    val scopedOrders = remember(orders, selectedScope) {
        val days = selectedScope.days ?: return@remember orders
        val cutoff = nowMs - days * 24L * 60L * 60L * 1000L
        orders.filter { o ->
            val ts = o.createdAt?.toDate()?.time ?: nowMs
            ts >= cutoff
        }
    }

    val activeOrders = remember(scopedOrders) {
        scopedOrders.filter { it.orderStatusEnum() != OrderStatus.CANCELLED }
    }
    val allActiveOrders = remember(orders) {
        orders.filter { it.orderStatusEnum() != OrderStatus.CANCELLED }
    }
    val grossSalesKobo = remember(activeOrders) { activeOrders.sumOf { it.totalKobo } }
    val collectedCashKobo = remember(activeOrders) { activeOrders.sumOf { it.amountPaidKobo } }
    val outstandingAllKobo = remember(allActiveOrders) { allActiveOrders.sumOf { it.outstandingKobo } }
    val productCostKobo = remember(activeOrders) {
        activeOrders.sumOf { o -> o.parsedItems().sumOf { it.costPriceKobo * it.quantity } }
    }
    val deliveryExpenseKobo = remember(activeOrders) {
        activeOrders.sumOf { it.deliveryExpenseKobo ?: 0L }
    }
    val netProfitKobo = grossSalesKobo - productCostKobo - deliveryExpenseKobo
    val collectionProgress = if (grossSalesKobo <= 0L) 0f else {
        (collectedCashKobo.toFloat() / grossSalesKobo.toFloat()).coerceIn(0f, 1f)
    }

    val openConversations = remember(conversations) {
        conversations.count { it.statusEnum() != ConversationStatus.CLOSED }
    }
    val activeLeads = remember(leads) {
        leads.filter { it.stageEnum() != LeadStage.WON && it.stageEnum() != LeadStage.LOST }
    }
    val pendingFollowUps = remember(followUps) {
        followUps.filter { it.statusEnum() != FollowUpStatus.COMPLETED }
    }
    val lowOrOutProducts = remember(products) {
        products.filter { it.availableQty <= it.lowStockThreshold }
    }

    val isWorkspaceEmpty = orders.isEmpty() && products.isEmpty() && conversations.isEmpty()

    val sevenDayPoints = remember(orders) {
        val cal = Calendar.getInstance()
        (6 downTo 0).map { offset ->
            val dayCal = (cal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -offset)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startMs = dayCal.timeInMillis
            val endMs = startMs + 24L * 60L * 60L * 1000L
            val dayOrders = orders.filter { o ->
                o.orderStatusEnum() != OrderStatus.CANCELLED &&
                    (o.createdAt?.toDate()?.time ?: nowMs) in startMs until endMs
            }
            DailyBarPoint(
                label = DateFormatters.formatDayShort(Date(startMs)),
                primaryKobo = dayOrders.sumOf { it.totalKobo },
                secondaryKobo = dayOrders.sumOf { it.amountPaidKobo }
            )
        }
    }

    val topItems = remember(allActiveOrders) {
        allActiveOrders
            .flatMap { it.parsedItems() }
            .groupBy { it.productName.ifBlank { "Item" } }
            .map { (name, items) ->
                Triple(name, items.sumOf { it.quantity }, items.sumOf { it.unitPriceKobo * it.quantity })
            }
            .sortedByDescending { it.third }
            .take(4)
    }

    val checklistItems = remember(business, products, orders, conversations) {
        listOf(
            "Business workspace set up" to true,
            "Add bank details for transfers" to (!business.bankName.isNullOrBlank() && !business.accountNumber.isNullOrBlank()),
            "Add products to stock inventory" to products.isNotEmpty(),
            "Record first customer enquiry or order" to (conversations.isNotEmpty() || orders.isNotEmpty())
        )
    }
    val completedSteps = checklistItems.count { it.second }

    val quickActions = remember(tokens) {
        listOf(
            QuickActionSpec("Auto-Reply", Icons.Rounded.Quickreply, tokens.primaryBrand, tokens.accentSoft, Routes.AUTO_REPLY_RULES),
            QuickActionSpec("AI Drafter", Icons.Rounded.Psychology, StatusPurple, StatusPurpleContainer, Routes.AI_DRAFTER),
            QuickActionSpec("Customers", Icons.Rounded.Group, StatusInfo, StatusInfoContainer, Routes.CUSTOMERS),
            QuickActionSpec("Stock", Icons.Rounded.Inventory2, StatusWarning, StatusWarningContainer, Routes.STOCK),
            QuickActionSpec("Web Chat", Icons.Rounded.Language, StatusInfo, StatusInfoContainer, Routes.WEBSITE_CHAT),
            QuickActionSpec("Rider Map", Icons.Rounded.Map, StatusPurple, StatusPurpleContainer, Routes.RIDER_TRACKING),
            QuickActionSpec("Profit", Icons.Rounded.AccountBalanceWallet, StatusSuccess, StatusSuccessContainer, Routes.PROFIT_TRACKER),
            QuickActionSpec("User Guide", Icons.Rounded.MenuBook, StatusInfo, StatusInfoContainer, Routes.TUTORIAL)
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            PageHeader(
                title = "$greeting, $ownerFirst",
                subtitle = "${business.name} · ${DateFormatters.todayHeader()}",
                primaryActionLabel = "New Enquiry",
                primaryActionIcon = Icons.Rounded.AddComment,
                onPrimaryAction = { onNavigate(Routes.INBOX) },
                secondaryActionLabel = "Auto-Reply Rules",
                onSecondaryAction = { onNavigate(Routes.AUTO_REPLY_RULES) },
                modifier = Modifier.testTag("dashboard_header")
            )
        }

        // 1. Hero Revenue, Cash & Scope Controls
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DateScope.entries.forEach { scope ->
                    FilterChip(
                        selected = selectedScope == scope,
                        onClick = { selectedScope = scope },
                        shape = CircleShape,
                        label = { Text(scope.label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            HeroGradientBanner {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedScope.label} Cash & Sales",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.heroHighlight
                    )
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "${activeOrders.size} active orders",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = CurrencyFormat.formatNaira(grossSalesKobo, cur),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Collected ${CurrencyFormat.formatNaira(collectedCashKobo, cur)} · Net Profit Est. ${CurrencyFormat.formatNaira(netProfitKobo, cur)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { collectionProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = tokens.heroHighlight,
                    trackColor = Color.White.copy(alpha = 0.2f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${(collectionProgress * 100).toInt()}% collected",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.heroHighlight
                    )
                    Text(
                        text = if (outstandingAllKobo > 0L) {
                            "${CurrencyFormat.formatNaira(outstandingAllKobo, cur)} unpaid"
                        } else {
                            "All balances settled"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onNavigate(Routes.ORDERS) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = tokens.charcoalSurface
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create Order", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onNavigate(Routes.AI_DRAFTER) },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White.copy(alpha = 0.08f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Drafter")
                    }
                    OutlinedButton(
                        onClick = { onNavigate(Routes.ANALYTICS) },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White.copy(alpha = 0.08f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Analytics")
                    }
                }
            }
        }

        // 2. Core Daily Workflows + Quick Tools & Store Links
        item {
            SectionHeader(
                title = "Core Daily Workflows",
                subtitle = "Run your WhatsApp store loop from one tap"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CoreWorkflowHubCard(
                    title = "Chats",
                    metric = "$openConversations open",
                    subtitle = "Reply & build AI orders",
                    icon = Icons.Rounded.ChatBubbleOutline,
                    tint = StatusSuccess,
                    container = StatusSuccessContainer,
                    onClick = { onNavigate(Routes.INBOX) },
                    modifier = Modifier.weight(1f).testTag("dashboard_core_hub_chats")
                )
                CoreWorkflowHubCard(
                    title = "Orders",
                    metric = "${allActiveOrders.size} active",
                    subtitle = "Checkout & cash tracking",
                    icon = Icons.Rounded.ShoppingBag,
                    tint = StatusInfo,
                    container = StatusInfoContainer,
                    onClick = { onNavigate(Routes.ORDERS) },
                    modifier = Modifier.weight(1f).testTag("dashboard_core_hub_orders")
                )
                CoreWorkflowHubCard(
                    title = "Broadcasts",
                    metric = "Tag promos",
                    subtitle = "VIP & repeat WhatsApp drops",
                    icon = Icons.Rounded.Campaign,
                    tint = tokens.primaryBrand,
                    container = tokens.accentSoft,
                    onClick = { onNavigate(Routes.BROADCASTS) },
                    modifier = Modifier.weight(1f).testTag("dashboard_core_hub_broadcasts")
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(quickActions) { spec ->
                    QuickActionTile(
                        label = spec.label,
                        icon = spec.icon,
                        tint = spec.tint,
                        container = spec.container,
                        onClick = { onNavigate(spec.route) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            ReplyPilotCard(
                accentStripColor = tokens.primaryBrand,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (waMetaUrl != null) {
                        OutlinedButton(
                            onClick = { SystemActions.copyToClipboard(context, "WhatsApp Meta Link", waMetaUrl) },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("dashboard_copy_wa_meta_link")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy wa.me Link")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onNavigate(Routes.SETTINGS) },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Set WhatsApp Meta Link")
                        }
                    }
                    OutlinedButton(
                        onClick = { onNavigate(Routes.SETTINGS) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Rounded.CreditCard, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (gatewayActive) "${business.paymentGatewayProviderEnum().label} Active" else "Configure Payment Gateway"
                        )
                    }
                    OutlinedButton(
                        onClick = { onNavigate(Routes.TUTORIAL) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("dashboard_open_tutorial_button")
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Step-by-Step Guide")
                    }
                }
            }
        }

        // 3. Actionable Onboarding & Alerts (Shown Only When Needed)
        if (isWorkspaceEmpty) {
            item {
                ReplyPilotCard(
                    containerColor = tokens.accentSoft.copy(alpha = 0.35f),
                    borderColor = tokens.primaryBrand.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(tokens.primaryBrand),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Explore with Sample Store Data", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Populate sample SKUs, customer chats, orders, rider POD ledger, and WhatsApp auto-reply rules.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onLoadStarterData,
                            shape = CircleShape,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("dashboard_load_sample_data_button")
                        ) {
                            Text("Load Sample Store Data")
                        }
                        OutlinedButton(
                            onClick = { onNavigate(Routes.STOCK) },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Add First Product")
                        }
                    }
                }
            }
        }

        if (outstandingAllKobo > 0L) {
            item {
                val overdueCount = allActiveOrders.count { it.outstandingKobo > 0L }
                Surface(
                    color = StatusWarningContainer,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(0.85.dp, StatusWarning.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(Routes.ORDERS) }
                        .testTag("dashboard_outstanding_alert")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusWarning)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "${CurrencyFormat.formatNaira(outstandingAllKobo, cur)} outstanding across $overdueCount orders",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StatusWarning,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tap to inspect unpaid orders and record bank transfers.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusWarning
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(label = "Collect", containerColor = Color.White.copy(alpha = 0.78f), contentColor = StatusWarning)
                    }
                }
            }
        }

        if (completedSteps < checklistItems.size) {
            item {
                ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Workspace Setup Checklist", style = MaterialTheme.typography.titleMedium)
                        StatusPill(
                            label = "$completedSteps / ${checklistItems.size}",
                            containerColor = tokens.accentSoft,
                            contentColor = tokens.primaryBrand
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { completedSteps.toFloat() / checklistItems.size.toFloat() },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = tokens.primaryBrand,
                        trackColor = tokens.accentSoft
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    checklistItems.forEachIndexed { index, (label, done) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    when (index) {
                                        1 -> onNavigate(Routes.SETTINGS)
                                        2 -> onNavigate(Routes.STOCK)
                                        3 -> onNavigate(Routes.INBOX)
                                    }
                                }
                                .padding(vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (done) StatusSuccess else tokens.mutedText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (done) tokens.mutedText else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 4. Live Operations Pulse (4-card grid linked directly into unified CRM & Ops)
        item {
            SectionHeader(title = "At a Glance", subtitle = "Live operations across chats, CRM, and stock")
            Spacer(modifier = Modifier.height(10.dp))
            KpiMetricGrid(
                items = listOf(
                    KpiSpec(
                        "Open Chats",
                        openConversations.toString(),
                        "Needs reply",
                        Icons.Rounded.ChatBubbleOutline,
                        tokens.primaryBrand,
                        tokens.accentSoft,
                        Routes.INBOX
                    ),
                    KpiSpec(
                        "Active Leads",
                        activeLeads.size.toString(),
                        "In Customers & CRM",
                        Icons.Rounded.Group,
                        StatusInfo,
                        StatusInfoContainer,
                        Routes.LEADS
                    ),
                    KpiSpec(
                        "Follow-ups",
                        pendingFollowUps.size.toString(),
                        "Due reminders",
                        Icons.Rounded.Schedule,
                        StatusPurple,
                        StatusPurpleContainer,
                        Routes.FOLLOW_UPS
                    ),
                    KpiSpec(
                        "Low Stock",
                        lowOrOutProducts.size.toString(),
                        "Below threshold",
                        Icons.Rounded.Inventory2,
                        if (lowOrOutProducts.isNotEmpty()) StatusDanger else StatusSuccess,
                        if (lowOrOutProducts.isNotEmpty()) StatusDangerContainer else StatusSuccessContainer,
                        Routes.STOCK
                    )
                ),
                isExpanded = isExpanded,
                onClickMetric = onNavigate
            )
        }

        // 5. 7-Day Performance + Orders by Status
        item {
            val statusSlices = listOf(
                StatusSlice("Pending", orders.count { it.orderStatusEnum() == OrderStatus.PENDING }, StatusWarning),
                StatusSlice("Confirmed", orders.count { it.orderStatusEnum() == OrderStatus.CONFIRMED }, StatusInfo),
                StatusSlice("Processing", orders.count { it.orderStatusEnum() == OrderStatus.PROCESSING }, tokens.primaryBrand),
                StatusSlice("Dispatched", orders.count { it.orderStatusEnum() == OrderStatus.DISPATCHED }, StatusPurple),
                StatusSlice("Completed", orders.count { it.orderStatusEnum() == OrderStatus.COMPLETED }, StatusSuccess),
                StatusSlice("Cancelled", orders.count { it.orderStatusEnum() == OrderStatus.CANCELLED }, StatusDanger)
            )
            ResponsiveTwoPaneRow(
                firstPane = { mod ->
                    ReplyPilotCard(modifier = mod) {
                        SectionHeader(
                            title = "7-Day Sales vs Collections",
                            subtitle = "Daily billed order totals compared to collected cash"
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        SevenDayBarChart(
                            points = sevenDayPoints,
                            primaryLabel = "Gross Sales",
                            secondaryLabel = "Collected",
                            currencySymbol = cur
                        )
                    }
                },
                secondPane = { mod ->
                    ReplyPilotCard(modifier = mod) {
                        SectionHeader(title = "Orders by Status", actionLabel = "All Orders", onAction = { onNavigate(Routes.ORDERS) })
                        Spacer(modifier = Modifier.height(12.dp))
                        OrdersDoughnutChart(slices = statusSlices, totalCount = orders.size)
                    }
                }
            )
        }

        // 6. CRM & Reminder Pulse + Top-Selling Items & Restock
        item {
            ResponsiveTwoPaneRow(
                firstPane = { mod ->
                    ReplyPilotCard(modifier = mod) {
                        SectionHeader(
                            title = "CRM & Reminder Queue",
                            subtitle = "${activeLeads.size} open leads · ${pendingFollowUps.size} follow-ups",
                            actionLabel = "Open CRM",
                            onAction = { onNavigate(Routes.CUSTOMERS) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (activeLeads.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LeadStage.entries.filter { it != LeadStage.LOST && it != LeadStage.WON }.forEach { stage ->
                                    val count = activeLeads.count { it.stageEnum() == stage }
                                    if (count > 0) {
                                        StatusPill(
                                            label = "${stage.label}: $count",
                                            containerColor = tokens.subtleSurface,
                                            contentColor = tokens.primaryBrand
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = tokens.cardBorder)
                        }
                        if (pendingFollowUps.isEmpty()) {
                            Text("All follow-up reminders are cleared.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                        } else {
                            pendingFollowUps.take(4).forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { onToggleFollowUp(item) },
                                        modifier = Modifier.testTag("dashboard_complete_followup_${item.id}")
                                    ) {
                                        Icon(Icons.Rounded.NotificationsActive, contentDescription = "Complete follow-up", tint = tokens.primaryBrand)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text("${item.customerName} · Due ${item.dueDateIso}", style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                                    }
                                    OutlinedButton(
                                        onClick = { onToggleFollowUp(item) },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text("Done")
                                    }
                                }
                            }
                        }
                    }
                },
                secondPane = { mod ->
                    ReplyPilotCard(modifier = mod) {
                        SectionHeader(
                            title = "Top Items & Restock",
                            actionLabel = "Stock",
                            onAction = { onNavigate(Routes.STOCK) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (topItems.isEmpty()) {
                            Text(
                                text = "No order items recorded yet. Create an order to see top sellers.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        } else {
                            topItems.forEach { (name, qty, rev) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("$qty sold · ${CurrencyFormat.formatNaira(rev, cur)}", style = MaterialTheme.typography.labelMedium, color = tokens.onAccentSoft)
                                }
                            }
                        }
                        if (lowOrOutProducts.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = tokens.cardBorder)
                            Text("Restock Alerts", style = MaterialTheme.typography.titleSmall, color = StatusDanger)
                            Spacer(modifier = Modifier.height(6.dp))
                            lowOrOutProducts.take(4).forEach { prod ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(prod.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    StatusPill(
                                        label = "${prod.availableQty} left",
                                        containerColor = if (prod.availableQty <= 0L) StatusDangerContainer else StatusWarningContainer,
                                        contentColor = if (prod.availableQty <= 0L) StatusDanger else StatusWarning
                                    )
                                }
                            }
                        }
                        if (payments.isNotEmpty() || orders.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = tokens.cardBorder)
                            OutlinedButton(
                                onClick = { onNavigate(Routes.PROFIT_TRACKER) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("View Full Profit & Cash Breakdown")
                            }
                        }
                    }
                }
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun KpiMetricGrid(
    items: List<KpiSpec>,
    isExpanded: Boolean,
    onClickMetric: (String) -> Unit
) {
    val adaptive = LocalAdaptiveLayout.current
    val rows = if (adaptive.isExpanded || isExpanded && !adaptive.isMedium) listOf(items) else items.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    KpiMetricCard(
                        label = item.label,
                        value = item.value,
                        hint = item.hint,
                        icon = item.icon,
                        iconTint = item.tint,
                        iconContainer = item.container,
                        onClick = { onClickMetric(item.route) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CoreWorkflowHubCard(
    title: String,
    metric: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ReplyPilotCard(
        onClick = onClick,
        accentStripColor = tint,
        contentPadding = PaddingValues(15.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(container),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = metric,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = LocalBrandTokens.current.mutedText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
