package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.core.DateFormatters
import com.example.data.model.Business
import com.example.data.model.Customer
import com.example.data.model.DeliveryRecord
import com.example.data.model.Order
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentKind
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecord
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.Rider
import com.example.data.repository.ReceiptVerificationResult
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrdersScreen(
    business: Business,
    orders: List<Order>,
    customers: List<Customer>,
    products: List<Product>,
    isExpanded: Boolean,
    onCreateOrder: (String?, String, String, List<OrderLineItem>, Long, Long, Long, PaymentMethod, Long, String?, String?, String?, String?) -> Unit,
    onTransitionOrderStatus: (String, OrderStatus) -> Unit,
    onRecordPayment: (String, Long, PaymentMethod, PaymentKind, String?) -> Unit,
    onTrackOnMap: (Order) -> Unit = {},
    onDeleteOrder: (String) -> Unit,
    payments: List<PaymentRecord> = emptyList(),
    receiptVerifyState: UiState<ReceiptVerificationResult>? = null,
    onScanReceiptForOrder: (Order, android.net.Uri) -> Unit = { _, _ -> },
    onClearReceiptVerifyState: () -> Unit = {},
    onSendWhatsAppReceipt: ((Order, String) -> Unit)? = null,
    isSendingWhatsApp: Boolean = false,
    riders: List<Rider> = emptyList(),
    deliveries: List<DeliveryRecord> = emptyList()
) {
    val tokens = LocalBrandTokens.current
    val cur = business.currency

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var onlyBalanceDue by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var paymentOrder by remember { mutableStateOf<Order?>(null) }
    var invoiceOrder by remember { mutableStateOf<Order?>(null) }
    var trackingOrder by remember { mutableStateOf<Order?>(null) }

    val totalSalesKobo = remember(orders) { orders.sumOf { it.totalKobo } }
    val collectedKobo = remember(orders) { orders.sumOf { it.amountPaidKobo } }
    val outstandingKobo = remember(orders) { orders.sumOf { it.outstandingKobo } }
    val openOrdersCount = remember(orders) {
        orders.count { it.orderStatusEnum() != OrderStatus.COMPLETED && it.orderStatusEnum() != OrderStatus.CANCELLED }
    }

    val filtered = remember(orders, searchQuery, statusFilter, onlyBalanceDue) {
        val q = searchQuery.trim().lowercase()
        orders.filter { o ->
            val matchStatus = statusFilter == null || o.orderStatusEnum() == statusFilter
            val matchBalance = !onlyBalanceDue || o.outstandingKobo > 0L
            val matchText = q.isEmpty() ||
                o.orderNumber.lowercase().contains(q) ||
                o.customerName.lowercase().contains(q) ||
                o.itemsSummary.orEmpty().lowercase().contains(q)
            matchStatus && matchBalance && matchText
        }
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
                title = "Orders",
                subtitle = "${orders.size} orders · ${CurrencyFormat.formatNaira(outstandingKobo, cur)} outstanding balance",
                primaryActionLabel = "Create Order",
                primaryActionIcon = Icons.Rounded.Add,
                onPrimaryAction = { showCreateDialog = true }
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth().testTag("orders_kpi_strip"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OrderKpiBadge("Sales", CurrencyFormat.formatNaira(totalSalesKobo, cur), tokens.accentSoft, tokens.onAccentSoft)
                OrderKpiBadge("Collected", CurrencyFormat.formatNaira(collectedKobo, cur), StatusSuccessContainer, StatusSuccess)
                OrderKpiBadge("Balance Due", CurrencyFormat.formatNaira(outstandingKobo, cur), if (outstandingKobo > 0L) StatusDangerContainer else StatusSuccessContainer, if (outstandingKobo > 0L) StatusDanger else StatusSuccess)
                OrderKpiBadge("Open", "$openOrdersCount active", StatusInfoContainer, StatusInfo)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search order #, customer, or item...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedBorderColor = tokens.cardBorder
                ),
                modifier = Modifier.fillMaxWidth().testTag("orders_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = statusFilter == null && !onlyBalanceDue,
                    onClick = {
                        statusFilter = null
                        onlyBalanceDue = false
                    },
                    shape = CircleShape,
                    label = { Text("All") }
                )
                FilterChip(
                    selected = onlyBalanceDue,
                    onClick = { onlyBalanceDue = !onlyBalanceDue },
                    shape = CircleShape,
                    label = { Text("Balance Due") },
                    modifier = Modifier.testTag("orders_filter_balance_due")
                )
                OrderStatus.entries.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        shape = CircleShape,
                        label = { Text(st.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "No orders yet",
                    message = "Create your first customer order to generate a branded receipt, track payments, and deduct stock automatically on completion.",
                    actionLabel = "Create Order",
                    onAction = { showCreateDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { order ->
                var showStatusMenu by remember { mutableStateOf(false) }
                val orderStatus = order.orderStatusEnum()
                val payStatus = order.paymentStatusEnum()
                val (payBg, payFg) = when (payStatus) {
                    PaymentStatus.PAID -> StatusSuccessContainer to StatusSuccess
                    PaymentStatus.PARTIALLY_PAID -> StatusWarningContainer to StatusWarning
                    PaymentStatus.UNPAID -> StatusDangerContainer to StatusDanger
                    PaymentStatus.REFUNDED -> StatusInfoContainer to StatusInfo
                }

                val checkoutUrl = if (order.outstandingKobo > 0L) {
                    business.buildPaymentCheckoutUrl(order.orderNumber, order.outstandingKobo)
                } else null

                ReplyPilotCard(
                    accentStripColor = payFg,
                    modifier = Modifier.fillMaxWidth().testTag("order_card_${order.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${order.orderNumber} · ${order.customerName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${DateFormatters.formatTimestamp(order.createdAt)} · ${order.paymentMethodEnum().label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText
                            )
                        }
                        StatusPill(label = payStatus.label, containerColor = payBg, contentColor = payFg)
                    }

                    if (!order.itemsSummary.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Total: ${CurrencyFormat.formatNaira(order.totalKobo, cur)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Paid ${CurrencyFormat.formatNaira(order.amountPaidKobo, cur)} · Balance ${CurrencyFormat.formatNaira(order.outstandingKobo, cur)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (order.outstandingKobo > 0L) StatusDanger else tokens.mutedText
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (checkoutUrl != null) {
                                StatusPill(
                                    label = "${business.paymentGatewayProviderEnum().label} Link",
                                    containerColor = StatusInfoContainer,
                                    contentColor = StatusInfo
                                )
                            }
                            if (order.stockDeducted) {
                                StatusPill("Stock Deducted", tokens.accentSoft, tokens.primaryBrand)
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = tokens.cardBorder)

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box {
                            OutlinedButton(
                                onClick = { showStatusMenu = true },
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Status: ${orderStatus.label}")
                            }
                            DropdownMenu(expanded = showStatusMenu, onDismissRequest = { showStatusMenu = false }) {
                                OrderStatus.entries.forEach { target ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (target == OrderStatus.COMPLETED) "${target.label} (Deducts Stock)" else target.label
                                            )
                                        },
                                        onClick = {
                                            showStatusMenu = false
                                            onTransitionOrderStatus(order.id, target)
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { paymentOrder = order },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Payment")
                        }
                        if (order.outstandingKobo > 0L) {
                            OutlinedButton(
                                onClick = { paymentOrder = order },
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("order_scan_receipt_${order.id}")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Scan Receipt")
                            }
                        }
                        OutlinedButton(
                            onClick = { invoiceOrder = order },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("order_invoice_${order.id}")
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (order.outstandingKobo <= 0L) "Receipt / PDF" else "Invoice / PDF")
                        }
                        OutlinedButton(
                            onClick = { onTrackOnMap(order) },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("order_track_map_${order.id}")
                        ) {
                            Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Track on Map")
                        }
                        TextButton(
                            onClick = { trackingOrder = order },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Customer Portal")
                        }
                        IconButton(onClick = { onDeleteOrder(order.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete order", tint = StatusDanger)
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showCreateDialog) {
        CreateOrderDialog(
            business = business,
            customers = customers,
            products = products,
            onDismiss = { showCreateDialog = false },
            onCreate = { custId, custName, custPhone, items, disc, fee, expense, method, paid, addr, st, courier, notes ->
                onCreateOrder(custId, custName, custPhone, items, disc, fee, expense, method, paid, addr, st, courier, notes)
                showCreateDialog = false
            }
        )
    }

    paymentOrder?.let { order ->
        RecordPaymentDialog(
            order = order,
            currencySymbol = cur,
            business = business,
            receiptVerifyState = receiptVerifyState,
            onScanReceiptPhoto = { uri -> onScanReceiptForOrder(order, uri) },
            onClearReceiptVerifyState = onClearReceiptVerifyState,
            onDismiss = { paymentOrder = null },
            onSubmit = { amount, method, kind, ref ->
                onRecordPayment(order.id, amount, method, kind, ref)
                paymentOrder = null
            }
        )
    }

    invoiceOrder?.let { order ->
        InvoicePreviewDialog(
            business = business,
            order = order,
            paymentRecords = payments.filter { it.orderId == order.id },
            onSendWhatsAppReceipt = onSendWhatsAppReceipt,
            isSendingWhatsApp = isSendingWhatsApp,
            onDismiss = { invoiceOrder = null }
        )
    }

    trackingOrder?.let { order ->
        val matchedDelivery = deliveries.firstOrNull { it.orderId == order.id }
        val matchedRider = riders.firstOrNull { r ->
            (matchedDelivery?.riderId != null && r.id == matchedDelivery.riderId) ||
                (!order.courierName.isNullOrBlank() && r.name.equals(order.courierName, ignoreCase = true))
        }
        val resolvedPhone = order.courierPhone ?: matchedDelivery?.riderPhone ?: matchedRider?.phone
        CustomerOrderPortalDialog(
            business = business,
            order = order,
            riderPhone = resolvedPhone,
            onTrackOnMap = {
                trackingOrder = null
                onTrackOnMap(order)
            },
            onDismiss = { trackingOrder = null }
        )
    }
}

@Composable
private fun OrderKpiBadge(
    label: String,
    value: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = contentColor.copy(alpha = 0.85f))
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = contentColor)
        }
    }
}
