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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.core.SystemActions
import com.example.data.model.Business
import com.example.data.model.CartRecovery
import com.example.data.model.CartRecoveryStatus
import com.example.data.model.Customer
import com.example.data.model.PaymentMethod
import com.example.data.model.Product
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.KpiMetricCard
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderRecoveryScreen(
    business: Business,
    carts: List<CartRecovery>,
    customers: List<Customer>,
    products: List<Product>,
    isExpanded: Boolean,
    onSaveCart: (customerName: String, phone: String?, itemsSummary: String, valueKobo: Long, consent: Boolean) -> Unit,
    onUpdateCartStatus: (cartId: String, status: CartRecoveryStatus) -> Unit,
    onConvertCartToOrder: (cart: CartRecovery, product: Product?, quantity: Long, paymentMethod: PaymentMethod, notes: String?) -> Unit,
    onDeleteCart: (CartRecovery) -> Unit,
    onOpenOrders: () -> Unit,
    onOpenInbox: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    val cur = business.currency

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<CartRecoveryStatus?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var convertingCart by remember { mutableStateOf<CartRecovery?>(null) }

    val openCarts = remember(carts) {
        carts.filter { it.statusEnum() != CartRecoveryStatus.RECOVERED && it.statusEnum() != CartRecoveryStatus.DISMISSED }
    }
    val recoveredCarts = remember(carts) {
        carts.filter { it.statusEnum() == CartRecoveryStatus.RECOVERED }
    }
    val atRiskKobo = remember(openCarts) { openCarts.sumOf { it.estimatedValueKobo } }
    val recoveredKobo = remember(recoveredCarts) { recoveredCarts.sumOf { it.estimatedValueKobo } }
    val recoveryRatePct = remember(carts, recoveredCarts) {
        if (carts.isEmpty()) 0 else ((recoveredCarts.size * 100f) / carts.size.toFloat()).toInt()
    }

    val filtered = remember(carts, searchQuery, statusFilter) {
        carts.filter { cart ->
            val matchStatus = statusFilter == null || cart.statusEnum() == statusFilter
            val q = searchQuery.trim().lowercase()
            val matchText = q.isEmpty() ||
                cart.customerName.lowercase().contains(q) ||
                cart.itemsSummary.lowercase().contains(q) ||
                cart.customerPhone.orEmpty().contains(q)
            matchStatus && matchText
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
                title = "Order Recovery",
                subtitle = "Track unfinished enquiries & abandoned carts, send consented reminders, and convert to real orders",
                primaryActionLabel = "Add Unfinished Cart",
                primaryActionIcon = Icons.Rounded.Add,
                onPrimaryAction = { showAddDialog = true },
                secondaryActionLabel = "Open Orders",
                onSecondaryAction = onOpenOrders
            )
        }

        // KPI Row
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                KpiMetricCard(
                    label = "Open Carts",
                    value = openCarts.size.toString(),
                    hint = "Pending follow-up",
                    icon = Icons.Rounded.ShoppingCartCheckout,
                    iconTint = StatusWarning,
                    iconContainer = StatusWarningContainer,
                    onClick = { statusFilter = CartRecoveryStatus.ABANDONED },
                    modifier = Modifier.weight(1f, fill = false)
                )
                KpiMetricCard(
                    label = "At-Risk Value",
                    value = CurrencyFormat.formatNaira(atRiskKobo, cur),
                    hint = "Recoverable revenue",
                    icon = Icons.Rounded.MonetizationOn,
                    iconTint = StatusDanger,
                    iconContainer = StatusDangerContainer,
                    onClick = { statusFilter = null },
                    modifier = Modifier.weight(1f, fill = false)
                )
                KpiMetricCard(
                    label = "Recovered",
                    value = CurrencyFormat.formatNaira(recoveredKobo, cur),
                    hint = "${recoveredCarts.size} converted orders",
                    icon = Icons.Rounded.CheckCircle,
                    iconTint = StatusSuccess,
                    iconContainer = StatusSuccessContainer,
                    onClick = { statusFilter = CartRecoveryStatus.RECOVERED },
                    modifier = Modifier.weight(1f, fill = false)
                )
                KpiMetricCard(
                    label = "Recovery Rate",
                    value = "$recoveryRatePct%",
                    hint = "Of ${carts.size} total carts",
                    icon = Icons.Rounded.TrendingUp,
                    iconTint = tokens.primaryBrand,
                    iconContainer = tokens.accentSoft,
                    onClick = { statusFilter = null },
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }

        // Search & Filter
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search customer, phone, or cart items...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().testTag("order_recovery_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    shape = CircleShape,
                    label = { Text("All (${carts.size})") }
                )
                CartRecoveryStatus.entries.forEach { st ->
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
                    icon = Icons.Rounded.ShoppingCartCheckout,
                    title = "No unfinished carts yet",
                    message = "Capture stalled enquiries or abandoned checkout carts with consent so your team can follow up and convert them into paid orders.",
                    actionLabel = "Add Unfinished Cart",
                    onAction = { showAddDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { cart ->
                val st = cart.statusEnum()
                val (pillBg, pillFg) = when (st) {
                    CartRecoveryStatus.RECOVERED -> StatusSuccessContainer to StatusSuccess
                    CartRecoveryStatus.REMINDER_SENT -> StatusInfoContainer to StatusInfo
                    CartRecoveryStatus.DISMISSED -> tokens.subtleSurface to tokens.mutedText
                    else -> StatusWarningContainer to StatusWarning
                }
                ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("cart_recovery_card_${cart.id}")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cart.customerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = listOfNotNull(
                                    cart.customerPhone,
                                    cart.lastActivityIso?.let { "Last activity: $it" }
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(st.label, pillBg, pillFg)
                            IconButton(
                                onClick = { onDeleteCart(cart) },
                                modifier = Modifier.testTag("delete_cart_button_${cart.id}")
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete cart", tint = StatusDanger)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(cart.itemsSummary, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = CurrencyFormat.formatNaira(cart.estimatedValueKobo, cur),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.primaryBrand
                        )
                        StatusPill(
                            label = if (cart.consentGiven) "WhatsApp Consent OK" else "No Marketing Consent",
                            containerColor = if (cart.consentGiven) StatusSuccessContainer else StatusDangerContainer,
                            contentColor = if (cart.consentGiven) StatusSuccess else StatusDanger
                        )
                    }

                    if (!cart.recoveredOrderId.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Linked to Order ID: ${cart.recoveredOrderId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusSuccess,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (cart.consentGiven && st != CartRecoveryStatus.RECOVERED && st != CartRecoveryStatus.DISMISSED) {
                            OutlinedButton(
                                onClick = {
                                    val draft = "Hello ${cart.customerName}, your items (${cart.itemsSummary}) at ${business.name} are still reserved. Reply here if you'd like us to complete your order and arrange dispatch!"
                                    SystemActions.copyToClipboard(context, "Cart Recovery Reminder", draft)
                                    onUpdateCartStatus(cart.id, CartRecoveryStatus.REMINDER_SENT)
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("copy_cart_reminder_${cart.id}")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy WA Reminder")
                            }
                        }
                        if (st != CartRecoveryStatus.RECOVERED) {
                            Button(
                                onClick = { convertingCart = cart },
                                shape = CircleShape,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("convert_cart_order_${cart.id}")
                            ) {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Convert to Order")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onOpenOrders,
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("View in Orders")
                            }
                        }
                        if (st != CartRecoveryStatus.DISMISSED && st != CartRecoveryStatus.RECOVERED) {
                            TextButton(
                                onClick = { onUpdateCartStatus(cart.id, CartRecoveryStatus.DISMISSED) },
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Dismiss")
                            }
                        }
                        TextButton(
                            onClick = onOpenInbox,
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Inbox")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showAddDialog) {
        AddRecoveryCartDialog(
            customers = customers,
            products = products,
            currency = cur,
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, items, valKobo, consent ->
                onSaveCart(name, phone, items, valKobo, consent)
                showAddDialog = false
            }
        )
    }

    convertingCart?.let { targetCart ->
        ConvertCartToOrderDialog(
            cart = targetCart,
            products = products,
            currency = cur,
            onDismiss = { convertingCart = null },
            onConfirm = { prod, qty, method, notes ->
                onConvertCartToOrder(targetCart, prod, qty, method, notes)
                convertingCart = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddRecoveryCartDialog(
    customers: List<Customer>,
    products: List<Product>,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (String, String?, String, Long, Boolean) -> Unit
) {
    var customer by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+234") }
    var items by remember { mutableStateOf("") }
    var valueNaira by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Add Unfinished Cart") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (customers.isNotEmpty()) {
                    Text("Quick-pick Customer:", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        customers.take(4).forEach { c ->
                            FilterChip(
                                selected = customer == c.name,
                                onClick = {
                                    customer = c.name
                                    phone = c.phone
                                },
                                shape = CircleShape,
                                label = { Text(c.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(value = customer, onValueChange = { customer = it }, label = { Text("Customer name *") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("WhatsApp / Phone") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                if (products.isNotEmpty()) {
                    Text("Quick-pick Product:", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        products.take(3).forEach { p ->
                            FilterChip(
                                selected = items.contains(p.name),
                                onClick = {
                                    items = "1x ${p.name}"
                                    valueNaira = CurrencyFormat.koboToEditableNaira(p.sellingPriceKobo)
                                },
                                shape = CircleShape,
                                label = { Text(p.name.take(18)) }
                            )
                        }
                    }
                }
                OutlinedTextField(value = items, onValueChange = { items = it }, label = { Text("Cart items summary *") }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = valueNaira, onValueChange = { valueNaira = it }, label = { Text("Estimated value ($currency)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = consent, onCheckedChange = { consent = it })
                    Text("Customer consented to recovery messages", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(customer.trim(), phone.trim().ifBlank { null }, items.trim(), CurrencyFormat.parseNairaInputToKobo(valueNaira), consent) },
                enabled = customer.isNotBlank() && items.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Save Cart")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConvertCartToOrderDialog(
    cart: CartRecovery,
    products: List<Product>,
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (Product?, Long, PaymentMethod, String?) -> Unit
) {
    var selectedProduct by remember {
        mutableStateOf(products.firstOrNull { cart.itemsSummary.contains(it.name, ignoreCase = true) })
    }
    var qtyInput by remember { mutableStateOf("1") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.BANK_TRANSFER) }
    var notes by remember { mutableStateOf("Converted from unfinished cart") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Convert Cart to Order") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Customer: ${cart.customerName}", fontWeight = FontWeight.SemiBold)
                Text(
                    "Cart summary: ${cart.itemsSummary} (${CurrencyFormat.formatNaira(cart.estimatedValueKobo, currency)})",
                    style = MaterialTheme.typography.bodySmall
                )
                if (products.isNotEmpty()) {
                    Text("Link Inventory Product (optional):", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selectedProduct == null,
                            onClick = { selectedProduct = null },
                            shape = CircleShape,
                            label = { Text("Custom Line Item") }
                        )
                        products.take(4).forEach { prod ->
                            FilterChip(
                                selected = selectedProduct?.id == prod.id,
                                onClick = { selectedProduct = prod },
                                shape = CircleShape,
                                label = { Text("${prod.name.take(18)} (${prod.availableQty})") }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = qtyInput,
                    onValueChange = { qtyInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Quantity") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Payment Method:", style = MaterialTheme.typography.labelSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = paymentMethod == method,
                            onClick = { paymentMethod = method },
                            shape = CircleShape,
                            label = { Text(method.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Order Notes") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = qtyInput.toLongOrNull()?.coerceAtLeast(1L) ?: 1L
                    onConfirm(selectedProduct, qty, paymentMethod, notes.trim().ifBlank { null })
                },
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("confirm_convert_cart_order_button")
            ) {
                Text("Create Order")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Cancel") }
        }
    )
}
