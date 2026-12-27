package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.core.SystemActions
import com.example.data.model.Business
import com.example.data.model.Conversation
import com.example.data.model.OrderLineItem
import com.example.data.model.PaymentGatewayProvider
import com.example.data.model.PaymentMethod
import com.example.data.model.Product
import com.example.data.repository.InboxOrderExtraction
import com.example.ui.components.AdaptiveFormModal
import com.example.ui.components.ReplyPilotCard
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.viewmodel.InboxCreatedOrderOutcome
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InboxAiOrderDialog(
    business: Business,
    conversation: Conversation,
    products: List<Product>,
    extractState: UiState<InboxOrderExtraction>?,
    createdOutcome: InboxCreatedOrderOutcome?,
    isSavingOrder: Boolean,
    onDismiss: () -> Unit,
    onRetryExtract: () -> Unit,
    onCreateOrder: (
        customerName: String,
        customerPhone: String,
        lineItems: List<OrderLineItem>,
        discountKobo: Long,
        deliveryFeeKobo: Long,
        paymentMethod: PaymentMethod,
        deliveryAddress: String?,
        deliveryState: String?,
        notes: String?
    ) -> Unit,
    onInsertMessageIntoReply: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    val cur = business.currency
    val gatewayConfigured = business.paymentGatewayEnabled == true &&
        business.paymentGatewayProviderEnum() != PaymentGatewayProvider.NONE &&
        !business.paymentGatewayCheckoutUrl.isNullOrBlank()

    var customerName by remember(conversation.id) { mutableStateOf(conversation.customerName) }
    var customerPhone by remember(conversation.id) { mutableStateOf(conversation.customerPhone.orEmpty()) }
    val lineItems = remember(conversation.id) { mutableStateListOf<OrderLineItem>() }
    var deliveryFeeNaira by remember(conversation.id) {
        mutableStateOf(((business.defaultDeliveryFeeKobo ?: 0L) / 100L).toString())
    }
    var discountNaira by remember(conversation.id) { mutableStateOf("0") }
    var deliveryAddress by remember(conversation.id) { mutableStateOf("") }
    var deliveryState by remember(conversation.id) { mutableStateOf(business.state ?: "Lagos") }
    var paymentMethod by remember(conversation.id) {
        mutableStateOf(if (gatewayConfigured) PaymentMethod.ONLINE_GATEWAY else PaymentMethod.BANK_TRANSFER)
    }
    var notes by remember(conversation.id) { mutableStateOf("") }

    var showProductPicker by remember { mutableStateOf(false) }
    var showCustomItemForm by remember { mutableStateOf(false) }
    var customItemName by remember { mutableStateOf("") }
    var customItemNaira by remember { mutableStateOf("") }

    LaunchedEffect(extractState) {
        val extracted = (extractState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (extracted.customerName.isNotBlank()) customerName = extracted.customerName
        if (extracted.customerPhone.isNotBlank()) customerPhone = extracted.customerPhone
        lineItems.clear()
        extracted.lineItems.forEach { item ->
            lineItems.add(
                OrderLineItem(
                    productId = item.productId.orEmpty(),
                    productName = item.productName,
                    quantity = item.quantity.coerceAtLeast(1L),
                    unitPriceKobo = item.unitPriceKobo.coerceAtLeast(0L),
                    costPriceKobo = item.costPriceKobo.coerceAtLeast(0L)
                )
            )
        }
        discountNaira = (extracted.suggestedDiscountKobo / 100L).toString()
        deliveryFeeNaira = (extracted.deliveryFeeKobo / 100L).toString()
        deliveryAddress = extracted.deliveryAddress
        if (extracted.deliveryState.isNotBlank()) deliveryState = extracted.deliveryState
        paymentMethod = extracted.paymentMethod
        notes = extracted.notes
    }

    val subtotalKobo = lineItems.sumOf { it.unitPriceKobo * it.quantity }
    val deliveryKobo = (deliveryFeeNaira.trim().toLongOrNull() ?: 0L).coerceAtLeast(0L) * 100L
    val discountKobo = (discountNaira.trim().toLongOrNull() ?: 0L).coerceAtLeast(0L) * 100L
    val totalKobo = (subtotalKobo - discountKobo + deliveryKobo).coerceAtLeast(0L)

    if (createdOutcome != null) {
        AdaptiveFormModal(
            title = "Order ${createdOutcome.orderNumber} Created",
            subtitle = "Ready to share payment instructions with ${createdOutcome.customerName}",
            onDismiss = onDismiss,
            confirmButton = {
                Button(
                    onClick = { onInsertMessageIntoReply(createdOutcome.customerPaymentMessage) },
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("inbox_insert_payment_link_button")
                ) {
                    Text("Insert into Reply")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Done") }
            }
        ) {
            Surface(
                color = StatusSuccessContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("inbox_order_created_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusSuccess)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Order ${createdOutcome.orderNumber} saved · ${CurrencyFormat.formatNaira(createdOutcome.totalKobo, cur)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = StatusSuccess
                        )
                        Text(
                            text = if (createdOutcome.paymentLink != null) {
                                "${business.paymentGatewayProviderEnum().label} checkout link attached"
                            } else {
                                "Bank transfer & order breakdown ready to send"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusSuccess
                        )
                    }
                }
            }

            if (!createdOutcome.paymentLink.isNullOrBlank()) {
                ReplyPilotCard(
                    containerColor = tokens.accentSoft.copy(alpha = 0.35f),
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = tokens.primaryBrand, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Payment Checkout Link", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = createdOutcome.paymentLink,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.primaryBrand
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = createdOutcome.customerPaymentMessage,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(14.dp)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (!createdOutcome.whatsappLaunchUrl.isNullOrBlank()) {
                    Button(
                        onClick = { SystemActions.openUrl(context, createdOutcome.whatsappLaunchUrl) },
                        shape = CircleShape,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("inbox_send_whatsapp_payment_link_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send on WhatsApp")
                    }
                }
                OutlinedButton(
                    onClick = {
                        SystemActions.copyToClipboard(context, "Order ${createdOutcome.orderNumber} Payment", createdOutcome.customerPaymentMessage)
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("inbox_copy_payment_link_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Message")
                }
            }
        }
        return
    }

    AdaptiveFormModal(
        title = "1-Tap AI Order & Payment Link",
        subtitle = "Review items extracted from ${conversation.customerName}'s chat and generate checkout details",
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    onCreateOrder(
                        customerName.trim().ifBlank { conversation.customerName },
                        customerPhone.trim(),
                        lineItems.toList(),
                        discountKobo,
                        deliveryKobo,
                        paymentMethod,
                        deliveryAddress.trim().ifBlank { null },
                        deliveryState.trim().ifBlank { null },
                        notes.trim().ifBlank { null }
                    )
                },
                enabled = lineItems.isNotEmpty() && !isSavingOrder,
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("inbox_confirm_ai_order_button")
            ) {
                if (isSavingOrder) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Create Order & Payment Link")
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
        when (extractState) {
            is UiState.Loading -> {
                Surface(
                    color = StatusInfoContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("inbox_ai_extract_loading")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Gemini is reading this chat thread to extract items, quantity, and delivery details...",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusInfo
                        )
                    }
                }
            }
            is UiState.Success -> {
                Surface(
                    color = tokens.accentSoft,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("inbox_ai_extract_success")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = tokens.primaryBrand, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI Extracted (${extractState.data.modelUsed})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.primaryBrand
                            )
                            Text(
                                text = extractState.data.confidenceSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.onAccentSoft
                            )
                        }
                        IconButton(
                            onClick = onRetryExtract,
                            modifier = Modifier.testTag("inbox_rerun_ai_extract_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Re-run AI extraction", tint = tokens.primaryBrand)
                        }
                    }
                }
            }
            is UiState.Error -> {
                Surface(
                    color = StatusWarningContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("inbox_ai_extract_error")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = extractState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusWarning
                            )
                        }
                        TextButton(onClick = onRetryExtract) {
                            Text("Retry AI")
                        }
                    }
                }
            }
            null -> Unit
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = customerName,
                onValueChange = { customerName = it },
                label = { Text("Customer name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = customerPhone,
                onValueChange = { customerPhone = it },
                label = { Text("WhatsApp phone") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Order Items (${lineItems.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (products.isNotEmpty()) {
                    Box {
                        OutlinedButton(
                            onClick = { showProductPicker = true },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("inbox_order_add_catalog_item_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Stock Item")
                        }
                        DropdownMenu(expanded = showProductPicker, onDismissRequest = { showProductPicker = false }) {
                            products.take(25).forEach { prod ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${prod.name} (${CurrencyFormat.formatNaira(prod.sellingPriceKobo, cur)})")
                                    },
                                    onClick = {
                                        showProductPicker = false
                                        val existingIdx = lineItems.indexOfFirst { it.productId == prod.id && prod.id.isNotBlank() }
                                        if (existingIdx >= 0) {
                                            val old = lineItems[existingIdx]
                                            lineItems[existingIdx] = old.copy(quantity = old.quantity + 1L)
                                        } else {
                                            lineItems.add(
                                                OrderLineItem(
                                                    productId = prod.id,
                                                    productName = prod.name,
                                                    quantity = 1L,
                                                    unitPriceKobo = prod.sellingPriceKobo,
                                                    costPriceKobo = prod.costPriceKobo
                                                )
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                TextButton(
                    onClick = { showCustomItemForm = !showCustomItemForm },
                    modifier = Modifier.testTag("inbox_order_toggle_custom_item_button")
                ) {
                    Text(if (showCustomItemForm) "Hide Custom" else "+ Custom")
                }
            }
        }

        if (showCustomItemForm) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customItemName,
                    onValueChange = { customItemName = it },
                    label = { Text("Item name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1.2f).testTag("inbox_custom_item_name_input")
                )
                OutlinedTextField(
                    value = customItemNaira,
                    onValueChange = { customItemNaira = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Price ($cur)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(0.8f).testTag("inbox_custom_item_price_input")
                )
                Button(
                    onClick = {
                        val priceNaira = customItemNaira.toLongOrNull() ?: 0L
                        if (customItemName.isNotBlank() && priceNaira > 0L) {
                            lineItems.add(
                                OrderLineItem(
                                    productId = "",
                                    productName = customItemName.trim(),
                                    quantity = 1L,
                                    unitPriceKobo = priceNaira * 100L,
                                    costPriceKobo = 0L
                                )
                            )
                            customItemName = ""
                            customItemNaira = ""
                            showCustomItemForm = false
                        }
                    },
                    shape = CircleShape,
                    enabled = customItemName.isNotBlank() && (customItemNaira.toLongOrNull() ?: 0L) > 0L,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("inbox_custom_item_add_button")
                ) {
                    Text("Add")
                }
            }
        }

        if (lineItems.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No order items added yet. Tap \"Add Stock Item\" or \"+ Custom\" to add products.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lineItems.forEachIndexed { index, item ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.productName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${CurrencyFormat.formatNaira(item.unitPriceKobo, cur)} × ${item.quantity} = ${CurrencyFormat.formatNaira(item.unitPriceKobo * item.quantity, cur)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.mutedText
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (item.quantity > 1L) {
                                        lineItems[index] = item.copy(quantity = item.quantity - 1L)
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                            }
                            Text(
                                text = item.quantity.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = {
                                    lineItems[index] = item.copy(quantity = item.quantity + 1L)
                                }
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                            }
                            IconButton(
                                onClick = { lineItems.removeAt(index) }
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove item", tint = StatusDanger)
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = deliveryFeeNaira,
                onValueChange = { deliveryFeeNaira = it.filter { ch -> ch.isDigit() } },
                label = { Text("Delivery ($cur)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = discountNaira,
                onValueChange = { discountNaira = it.filter { ch -> ch.isDigit() } },
                label = { Text("Discount ($cur)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = deliveryAddress,
                onValueChange = { deliveryAddress = it },
                label = { Text("Delivery address") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1.3f)
            )
            OutlinedTextField(
                value = deliveryState,
                onValueChange = { deliveryState = it },
                label = { Text("State") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(0.7f)
            )
        }

        Text("Payment Method", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PaymentMethod.entries.forEach { method ->
                FilterChip(
                    selected = paymentMethod == method,
                    onClick = { paymentMethod = method },
                    shape = CircleShape,
                    label = { Text(method.label) }
                )
            }
        }

        if (paymentMethod == PaymentMethod.ONLINE_GATEWAY && !gatewayConfigured) {
            Surface(
                color = StatusDangerContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Online checkout gateway is not yet linked in Settings. We will attach your bank transfer details instead until you add your Paystack/Flutterwave link.",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusDanger,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Order note (optional)") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        ReplyPilotCard(
            containerColor = tokens.accentSoft.copy(alpha = 0.45f),
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Subtotal", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                Text(CurrencyFormat.formatNaira(subtotalKobo, cur), style = MaterialTheme.typography.bodySmall)
            }
            if (deliveryKobo > 0L) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Delivery", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                    Text(CurrencyFormat.formatNaira(deliveryKobo, cur), style = MaterialTheme.typography.bodySmall)
                }
            }
            if (discountKobo > 0L) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Discount", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                    Text("-${CurrencyFormat.formatNaira(discountKobo, cur)}", style = MaterialTheme.typography.bodySmall)
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = tokens.cardBorder)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Total Due", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = CurrencyFormat.formatNaira(totalKobo, cur),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.primaryBrand
                )
            }
        }
    }
}
