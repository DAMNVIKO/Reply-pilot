package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.core.CustomerPortalLinks
import com.example.core.DateFormatters
import com.example.core.DownloadPdfResult
import com.example.core.GatewayVerifyResult
import com.example.core.InvoicePdfGenerator
import com.example.core.NigerianGeo
import com.example.core.PaymentGatewayClient
import com.example.core.QrCodeEncoder
import com.example.core.SystemActions
import com.example.core.WhatsAppCloudClient
import kotlinx.coroutines.launch
import com.example.data.model.Business
import com.example.data.model.Customer
import com.example.data.model.Order
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentGatewayProvider
import com.example.data.model.PaymentKind
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecord
import com.example.data.model.Product
import com.example.data.repository.ReceiptVerificationResult
import com.example.ui.components.AdaptiveFormModal
import com.example.ui.components.BusinessAvatar
import com.example.ui.components.DeliveryTimelineStep
import com.example.ui.components.LiveDeliveryStepTimeline
import com.example.ui.components.ResponsiveFieldPair
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChannelWhatsApp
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateOrderDialog(
    business: Business,
    customers: List<Customer>,
    products: List<Product>,
    onDismiss: () -> Unit,
    onCreate: (String?, String, String, List<OrderLineItem>, Long, Long, Long, PaymentMethod, Long, String?, String?, String?, String?) -> Unit
) {
    val cur = business.currency
    val focusManager = LocalFocusManager.current
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("+234") }
    var custExpanded by remember { mutableStateOf(false) }

    val selectedQuantities = remember { mutableStateMapOf<String, Long>() }
    var discountNaira by remember { mutableStateOf("") }
    var deliveryFeeNaira by remember { mutableStateOf(CurrencyFormat.koboToEditableNaira(business.defaultDeliveryFeeKobo ?: 0L)) }
    var deliveryExpenseNaira by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.BANK_TRANSFER) }
    var initialPaidNaira by remember { mutableStateOf("") }
    var deliveryAddress by remember { mutableStateOf("") }
    var deliveryState by remember { mutableStateOf(business.state ?: "Lagos") }
    var courierName by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val lineItems = products.mapNotNull { p ->
        val q = selectedQuantities[p.id] ?: 0L
        if (q > 0L) OrderLineItem(p.id, p.name, q, p.sellingPriceKobo, p.costPriceKobo) else null
    }
    val subtotal = lineItems.sumOf { it.unitPriceKobo * it.quantity }
    val discount = CurrencyFormat.parseNairaInputToKobo(discountNaira)
    val delFee = CurrencyFormat.parseNairaInputToKobo(deliveryFeeNaira)
    val delExpense = CurrencyFormat.parseNairaInputToKobo(deliveryExpenseNaira)
    val total = (subtotal - discount + delFee).coerceAtLeast(0L)

    AdaptiveFormModal(
        title = "Create Customer Order",
        subtitle = "Select saved customer & stock items",
        maxDialogWidth = 640.dp,
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        selectedCustomer?.id,
                        customerName.trim(),
                        customerPhone.trim(),
                        lineItems,
                        discount,
                        delFee,
                        delExpense,
                        paymentMethod,
                        CurrencyFormat.parseNairaInputToKobo(initialPaidNaira),
                        deliveryAddress.trim().ifBlank { null },
                        deliveryState,
                        courierName.trim().ifBlank { null },
                        notes.trim().ifBlank { null }
                    )
                },
                enabled = customerName.isNotBlank() && lineItems.isNotEmpty(),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Save Order") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Cancel") }
        }
    ) {
                if (customers.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = custExpanded, onExpandedChange = { custExpanded = !custExpanded }) {
                        OutlinedTextField(
                            value = selectedCustomer?.name ?: "Select saved customer (optional)",
                            onValueChange = {},
                            readOnly = true,
                            shape = RoundedCornerShape(16.dp),
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = custExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = custExpanded, onDismissRequest = { custExpanded = false }) {
                            customers.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.name} (${c.phone})") },
                                    onClick = {
                                        selectedCustomer = c
                                        customerName = c.name
                                        customerPhone = c.phone
                                        deliveryAddress = c.address.orEmpty()
                                        deliveryState = c.state ?: deliveryState
                                        custExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Customer name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text("Customer phone (+234) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()
                Text("Select Stock Items (${lineItems.size} chosen)", style = MaterialTheme.typography.titleSmall)
                if (products.isEmpty()) {
                    Text("No products in Stock yet. Add products in Stock first.", style = MaterialTheme.typography.bodySmall)
                } else {
                    products.take(15).forEach { prod ->
                        val qty = selectedQuantities[prod.id] ?: 0L
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prod.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text("${CurrencyFormat.formatNaira(prod.sellingPriceKobo, cur)} · ${prod.availableQty} in stock", style = MaterialTheme.typography.labelSmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = {
                                    if (qty > 0L) selectedQuantities[prod.id] = qty - 1L
                                }) { Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity") }
                                Text(qty.toString(), fontWeight = FontWeight.Bold)
                                IconButton(onClick = {
                                    selectedQuantities[prod.id] = qty + 1L
                                }) { Icon(Icons.Rounded.Add, contentDescription = "Increase quantity") }
                            }
                        }
                    }
                }

                HorizontalDivider()
                ResponsiveFieldPair(
                    firstField = { mod ->
                        OutlinedTextField(
                            value = discountNaira,
                            onValueChange = { discountNaira = it },
                            label = { Text("Discount (₦) (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                            modifier = mod
                        )
                    },
                    secondField = { mod ->
                        OutlinedTextField(
                            value = deliveryFeeNaira,
                            onValueChange = { deliveryFeeNaira = it },
                            label = { Text("Delivery fee (₦) (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                            modifier = mod
                        )
                    }
                )
                ResponsiveFieldPair(
                    firstField = { mod ->
                        OutlinedTextField(
                            value = deliveryExpenseNaira,
                            onValueChange = { deliveryExpenseNaira = it },
                            label = { Text("Rider cost (₦) (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                            modifier = mod
                        )
                    },
                    secondField = { mod ->
                        OutlinedTextField(
                            value = initialPaidNaira,
                            onValueChange = { initialPaidNaira = it },
                            label = { Text("Paid now (₦) (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                            modifier = mod
                        )
                    }
                )

                Text("Payment Method", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val activeGateway = business.paymentGatewayProviderEnum()
                        .takeIf { business.paymentGatewayEnabled == true && it != PaymentGatewayProvider.NONE }
                    PaymentMethod.entries.forEach { pm ->
                        val chipLabel = if (pm == PaymentMethod.ONLINE_GATEWAY && activeGateway != null) {
                            "${activeGateway.label} Checkout"
                        } else {
                            pm.label
                        }
                        FilterChip(selected = paymentMethod == pm, onClick = { paymentMethod = pm }, shape = CircleShape, label = { Text(chipLabel) })
                    }
                }

                OutlinedTextField(
                    value = deliveryAddress,
                    onValueChange = { deliveryAddress = it },
                    label = { Text("Delivery address (Optional)") },
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                    modifier = Modifier.fillMaxWidth()
                )
                ResponsiveFieldPair(
                    firstField = { mod ->
                        OutlinedTextField(
                            value = deliveryState,
                            onValueChange = { deliveryState = it },
                            label = { Text("State (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                            modifier = mod
                        )
                    },
                    secondField = { mod ->
                        OutlinedTextField(
                            value = courierName,
                            onValueChange = { courierName = it },
                            label = { Text("Courier / Rider (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                            modifier = mod
                        )
                    }
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Order notes (Optional)") },
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(color = LocalBrandTokens.current.accentSoft, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Order Total: ${CurrencyFormat.formatNaira(total, cur)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = LocalBrandTokens.current.onAccentSoft,
                        modifier = Modifier.padding(14.dp)
                    )
                }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordPaymentDialog(
    order: Order,
    currencySymbol: String,
    business: Business? = null,
    receiptVerifyState: UiState<ReceiptVerificationResult>? = null,
    onScanReceiptPhoto: ((android.net.Uri) -> Unit)? = null,
    onClearReceiptVerifyState: () -> Unit = {},
    onDismiss: () -> Unit,
    onSubmit: (Long, PaymentMethod, PaymentKind, String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    var amountNaira by remember { mutableStateOf(CurrencyFormat.koboToEditableNaira(order.outstandingKobo.coerceAtLeast(0L))) }
    var method by remember { mutableStateOf(order.paymentMethodEnum()) }
    var kind by remember { mutableStateOf(PaymentKind.PAYMENT) }
    var reference by remember { mutableStateOf("") }
    var isVerifyingGateway by remember { mutableStateOf(false) }
    var gatewayVerifyResult by remember { mutableStateOf<GatewayVerifyResult?>(null) }

    LaunchedEffect(receiptVerifyState) {
        if (receiptVerifyState is UiState.Success) {
            val res = receiptVerifyState.data
            if (res.amountNaira > 0L) {
                amountNaira = res.amountNaira.toString()
            }
            method = res.paymentMethod
            val refParts = listOfNotNull(
                res.bankOrProvider.takeIf { it.isNotBlank() },
                res.referenceNumber.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            if (refParts.isNotBlank()) {
                reference = refParts
            }
        }
    }

    val receiptPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onScanReceiptPhoto?.invoke(uri)
        }
    }

    AdaptiveFormModal(
        title = "Record Payment / Refund · ${order.orderNumber}",
        onDismiss = {
            onClearReceiptVerifyState()
            onDismiss()
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = CurrencyFormat.parseNairaInputToKobo(amountNaira)
                    if (amt > 0L) {
                        onSubmit(amt, method, kind, reference.trim().ifBlank { null })
                        onClearReceiptVerifyState()
                    }
                },
                enabled = CurrencyFormat.parseNairaInputToKobo(amountNaira) > 0L && receiptVerifyState !is UiState.Loading,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Save ${kind.label}") }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onClearReceiptVerifyState()
                    onDismiss()
                },
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Cancel") }
        }
    ) {
        Text("Outstanding balance: ${CurrencyFormat.formatNaira(order.outstandingKobo, currencySymbol)}", style = MaterialTheme.typography.bodySmall)
        if (onScanReceiptPhoto != null) {
            OutlinedButton(
                onClick = {
                    receiptPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                enabled = receiptVerifyState !is UiState.Loading,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("order_scan_receipt_button")
            ) {
                if (receiptVerifyState is UiState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Verifying receipt with Gemini Vision…")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scan Receipt Photo (AI)")
                }
            }
            when (receiptVerifyState) {
                is UiState.Success -> {
                    val res = receiptVerifyState.data
                    val cardBg = if (res.isValidReceipt) StatusSuccessContainer else StatusWarningContainer
                    val cardFg = if (res.isValidReceipt) StatusSuccess else StatusWarning
                    Surface(
                        color = cardBg,
                        border = BorderStroke(1.dp, cardFg.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("order_receipt_verify_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = if (res.isValidReceipt) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = cardFg,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (res.isValidReceipt) "Receipt Verified (${res.bankOrProvider.ifBlank { res.paymentMethod.label }})" else "Check Receipt Manually",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = cardFg
                                )
                            }
                            Text(res.confidenceSummary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                is UiState.Error -> {
                    Surface(color = StatusDangerContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(receiptVerifyState.message, style = MaterialTheme.typography.bodySmall, color = StatusDanger, modifier = Modifier.padding(12.dp))
                    }
                }
                else -> Unit
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PaymentKind.entries.forEach { k ->
                FilterChip(selected = kind == k, onClick = { kind = k }, shape = CircleShape, label = { Text(k.label) })
            }
        }
        OutlinedTextField(
            value = amountNaira,
            onValueChange = { amountNaira = it },
            label = { Text("Amount (₦)") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val activeGateway = business?.paymentGatewayProviderEnum()
                ?.takeIf { business.paymentGatewayEnabled == true && it != PaymentGatewayProvider.NONE }
            PaymentMethod.entries.forEach { pm ->
                val label = if (pm == PaymentMethod.ONLINE_GATEWAY && activeGateway != null) {
                    "${activeGateway.label} Checkout"
                } else {
                    pm.label
                }
                FilterChip(selected = method == pm, onClick = { method = pm }, shape = CircleShape, label = { Text(label) })
            }
        }
        OutlinedTextField(
            value = reference,
            onValueChange = {
                reference = it
                gatewayVerifyResult = null
            },
            label = { Text("Gateway / bank transfer / POS reference (Optional)") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth().testTag("order_payment_reference_input")
        )
        if (business != null) {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        isVerifyingGateway = true
                        val res = PaymentGatewayClient.verifyTransactionReference(context, business, reference)
                        gatewayVerifyResult = res
                        if (res.verifiedPaid) {
                            if (res.amountKobo > 0L) {
                                amountNaira = CurrencyFormat.koboToEditableNaira(res.amountKobo)
                            }
                            method = PaymentMethod.ONLINE_GATEWAY
                        }
                        isVerifyingGateway = false
                    }
                },
                enabled = reference.isNotBlank() && !isVerifyingGateway,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("order_verify_gateway_ref_button")
            ) {
                if (isVerifyingGateway) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Checking Gateway API…")
                } else {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Verify Reference Live (${business.paymentGatewayProviderEnum().label})")
                }
            }
            gatewayVerifyResult?.let { gv ->
                val bg = if (gv.verifiedPaid) StatusSuccessContainer else StatusWarningContainer
                val fg = if (gv.verifiedPaid) StatusSuccess else StatusWarning
                Surface(
                    color = bg,
                    border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("order_gateway_verify_card")
                ) {
                    Text(
                        text = gv.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = fg,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InvoicePreviewDialog(
    business: Business,
    order: Order,
    paymentRecords: List<PaymentRecord> = emptyList(),
    onSendWhatsAppReceipt: ((Order, String) -> Unit)? = null,
    isSendingWhatsApp: Boolean = false,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    val scope = rememberCoroutineScope()
    val cur = business.currency
    val items = order.parsedItems()
    val checkoutUrl = if (order.outstandingKobo > 0L) {
        business.buildPaymentCheckoutUrl(order.orderNumber, order.outstandingKobo)
    } else null
    val waMetaLink = business.buildWhatsAppMetaLink("Hi ${business.name}, updating you on Order ${order.orderNumber}.")
    val trackingUrl = remember(business.id, order.trackingToken, order.orderNumber) {
        CustomerPortalLinks.buildTrackingPortalUrl(business.id, order.trackingToken ?: order.orderNumber)
    }

    var isExportingPdf by remember { mutableStateOf(false) }
    var downloadResult by remember { mutableStateOf<DownloadPdfResult?>(null) }
    var pdfFeedbackError by remember { mutableStateOf<String?>(null) }
    var dynamicPaystackUrl by remember { mutableStateOf<String?>(null) }
    var isCreatingPaystackLink by remember { mutableStateOf(false) }

    val whatsappReceiptText = buildString {
        appendLine("*${business.name.uppercase()} — INVOICE / RECEIPT*")
        appendLine("Order: ${order.orderNumber}")
        appendLine("Date: ${DateFormatters.formatDateOnly(order.createdAt)}")
        appendLine("Customer: ${order.customerName}")
        appendLine("------------------------------")
        items.forEach { it ->
            appendLine("${it.quantity}x ${it.productName} — ${CurrencyFormat.formatNaira(it.unitPriceKobo * it.quantity, cur)}")
        }
        appendLine("------------------------------")
        appendLine("Total: ${CurrencyFormat.formatNaira(order.totalKobo, cur)}")
        appendLine("Paid: ${CurrencyFormat.formatNaira(order.amountPaidKobo, cur)}")
        appendLine("Balance: ${CurrencyFormat.formatNaira(order.outstandingKobo, cur)}")
        val activePayUrl = dynamicPaystackUrl ?: checkoutUrl
        if (activePayUrl != null) {
            appendLine("Pay Online (${business.paymentGatewayProviderEnum().label}): $activePayUrl")
        }
        appendLine("Track Order Live: $trackingUrl")
        if (!business.bankName.isNullOrBlank() && !business.accountNumber.isNullOrBlank()) {
            appendLine("Bank Transfer: ${business.bankName} | ${business.accountName.orEmpty()} | ${business.accountNumber}")
        }
        if (waMetaLink != null) {
            appendLine("WhatsApp Support: $waMetaLink")
        }
    }

    AdaptiveFormModal(
        title = business.name,
        titleContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BusinessAvatar(business.name, business.logoUrl, sizeDp = 34)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(business.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Invoice ${order.orderNumber}", style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                }
            }
        },
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    if (!isExportingPdf) {
                        isExportingPdf = true
                        pdfFeedbackError = null
                        scope.launch {
                            val res = InvoicePdfGenerator.downloadPdfToDeviceDownloads(context, business, order)
                            downloadResult = res
                            if (!res.success) {
                                pdfFeedbackError = res.errorMessage ?: "Unable to download PDF."
                            }
                            isExportingPdf = false
                        }
                    }
                },
                enabled = !isExportingPdf,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("invoice_download_pdf_button")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isExportingPdf) "Saving PDF..." else "Download PDF")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        val started = InvoicePdfGenerator.printInvoiceOrReceipt(context, business, order)
                        if (!started) {
                            pdfFeedbackError = "Print service unavailable on this device."
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("invoice_print_pdf_button")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Print")
                }
                TextButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Close") }
            }
        }
    ) {
                Surface(color = tokens.primaryBrand, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (order.outstandingKobo <= 0L) "OFFICIAL RECEIPT" else "PROFORMA INVOICE", color = tokens.onPrimaryBrand, fontWeight = FontWeight.Bold)
                        Text(order.paymentStatusEnum().label, color = tokens.onPrimaryBrand, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Text("Billed To: ${order.customerName} (${order.customerPhone ?: "-"})", style = MaterialTheme.typography.bodySmall)
                if (!order.deliveryAddress.isNullOrBlank()) {
                    Text("Deliver To: ${order.deliveryAddress}, ${order.deliveryState.orEmpty()}", style = MaterialTheme.typography.bodySmall)
                }
                HorizontalDivider()
                items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${item.quantity}x ${item.productName}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text(CurrencyFormat.formatNaira(item.unitPriceKobo * item.quantity, cur), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    }
                }
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total", fontWeight = FontWeight.Bold)
                    Text(CurrencyFormat.formatNaira(order.totalKobo, cur), fontWeight = FontWeight.Bold, color = tokens.onAccentSoft)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Paid", style = MaterialTheme.typography.bodySmall)
                    Text(CurrencyFormat.formatNaira(order.amountPaidKobo, cur), style = MaterialTheme.typography.bodySmall)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Balance Due", style = MaterialTheme.typography.bodySmall)
                    Text(CurrencyFormat.formatNaira(order.outstandingKobo, cur), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }

                if (paymentRecords.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Verified Payment Ledger", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    paymentRecords.forEach { rec ->
                        val isRefund = rec.kindEnum() == PaymentKind.REFUND
                        Row(
                            modifier = Modifier.fillMaxWidth().testTag("invoice_payment_row_${rec.id}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${rec.kindEnum().label} · ${rec.methodEnum().label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                                val meta = listOfNotNull(
                                    rec.reference?.takeIf { it.isNotBlank() }?.let { "Ref: $it" },
                                    DateFormatters.formatDateOnly(rec.createdAt).takeIf { it != "-" }
                                ).joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(meta, style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                                }
                            }
                            Text(
                                text = (if (isRefund) "-" else "+") + CurrencyFormat.formatNaira(rec.amountKobo, cur),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isRefund) StatusDanger else StatusSuccess
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        if (onSendWhatsAppReceipt != null) {
                            onSendWhatsAppReceipt(order, whatsappReceiptText)
                        } else {
                            SystemActions.openUrl(
                                context,
                                WhatsAppCloudClient.buildWaMeUrl(order.customerPhone, whatsappReceiptText)
                            )
                        }
                    },
                    enabled = !isSendingWhatsApp,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChannelWhatsApp,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("invoice_send_whatsapp_button")
                ) {
                    if (isSendingWhatsApp) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sending Receipt…")
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Receipt on WhatsApp")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val file = InvoicePdfGenerator.savePdfToCacheForShare(context, business, order)
                                if (!SystemActions.sharePdfFile(context, file, "${business.name} ${order.orderNumber} PDF")) {
                                    pdfFeedbackError = "No app found to share PDF."
                                }
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("invoice_share_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share PDF")
                    }
                    OutlinedButton(
                        onClick = { SystemActions.shareText(context, "Invoice ${order.orderNumber}", whatsappReceiptText) },
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("invoice_share_text_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share Text")
                    }
                    OutlinedButton(
                        onClick = { SystemActions.copyToClipboard(context, "Invoice", whatsappReceiptText) },
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy")
                    }
                }

                downloadResult?.takeIf { it.success }?.let { saved ->
                    Surface(
                        color = StatusSuccessContainer,
                        border = BorderStroke(1.dp, StatusSuccess.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("invoice_pdf_saved_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("PDF Saved: ${saved.fileName}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = StatusSuccess)
                                Text(saved.displayPath, style = MaterialTheme.typography.labelSmall)
                            }
                            if (saved.contentUri != null) {
                                OutlinedButton(
                                    onClick = { SystemActions.openPdfUri(context, saved.contentUri) },
                                    shape = CircleShape,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("invoice_open_downloaded_pdf_button")
                                ) {
                                    Text("Open")
                                }
                            }
                        }
                    }
                }

                if (!pdfFeedbackError.isNullOrBlank()) {
                    Text(pdfFeedbackError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                val activeCheckoutUrl = dynamicPaystackUrl ?: checkoutUrl
                if (order.outstandingKobo > 0L && (activeCheckoutUrl != null || PaymentGatewayClient.hasSecretKey(context, business.id))) {
                    Surface(
                        color = StatusSuccessContainer,
                        border = BorderStroke(1.dp, StatusSuccess.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Online Checkout (${business.paymentGatewayProviderEnum().label})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = StatusSuccess
                            )
                            if (activeCheckoutUrl != null) {
                                Text(activeCheckoutUrl, style = MaterialTheme.typography.labelSmall)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (activeCheckoutUrl != null) {
                                    OutlinedButton(
                                        onClick = { SystemActions.openUrl(context, activeCheckoutUrl) },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Pay Online")
                                    }
                                    OutlinedButton(
                                        onClick = { SystemActions.copyToClipboard(context, "Checkout Link", activeCheckoutUrl) },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Copy Link")
                                    }
                                }
                                if (PaymentGatewayClient.hasSecretKey(context, business.id)) {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                isCreatingPaystackLink = true
                                                val init = PaymentGatewayClient.initializePaystackCheckout(
                                                    context = context,
                                                    business = business,
                                                    orderNumber = order.orderNumber,
                                                    amountKobo = order.outstandingKobo,
                                                    customerEmail = business.email
                                                )
                                                isCreatingPaystackLink = false
                                                if (init.success && !init.authorizationUrl.isNullOrBlank()) {
                                                    dynamicPaystackUrl = init.authorizationUrl
                                                    pdfFeedbackError = null
                                                } else {
                                                    pdfFeedbackError = init.errorMessage
                                                }
                                            }
                                        },
                                        enabled = !isCreatingPaystackLink,
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("invoice_generate_paystack_link_button")
                                    ) {
                                        Text(if (isCreatingPaystackLink) "Generating…" else "Live Paystack Link")
                                    }
                                }
                            }
                        }
                    }
                }
                if (!business.bankName.isNullOrBlank() && !business.accountNumber.isNullOrBlank()) {
                    Surface(color = tokens.accentSoft, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Bank Transfer Details", style = MaterialTheme.typography.labelMedium, color = tokens.onAccentSoft)
                            Text("${business.bankName} · ${business.accountNumber} (${business.accountName.orEmpty()})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerOrderPortalDialog(
    business: Business,
    order: Order,
    riderPhone: String? = null,
    onTrackOnMap: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    val scope = rememberCoroutineScope()
    val token = order.trackingToken ?: order.orderNumber
    val portalUrl = remember(business.id, token) {
        CustomerPortalLinks.buildTrackingPortalUrl(business.id, token)
    }
    val qrMatrix = remember(portalUrl) {
        runCatching { QrCodeEncoder.encode(portalUrl) }.getOrNull()
    }
    val cur = business.currency
    val checkoutUrl = if (order.outstandingKobo > 0L) {
        business.buildPaymentCheckoutUrl(order.orderNumber, order.outstandingKobo)
    } else null
    val waMetaLink = business.buildWhatsAppMetaLink("Hi ${business.name}, checking my order ${order.orderNumber}.")
    val resolvedRiderPhone = remember(riderPhone, order.courierPhone, business.whatsappNumber) {
        SystemActions.sanitizeTelNumber(riderPhone ?: order.courierPhone ?: business.whatsappNumber)
    }
    val showCallDispatchRider = order.isActiveDispatch() && resolvedRiderPhone != null

    var isExportingPdf by remember { mutableStateOf(false) }
    var downloadResult by remember { mutableStateOf<DownloadPdfResult?>(null) }
    var portalFeedbackError by remember { mutableStateOf<String?>(null) }

    AdaptiveFormModal(
        title = "Customer Order Portal & QR",
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    if (!isExportingPdf) {
                        isExportingPdf = true
                        portalFeedbackError = null
                        scope.launch {
                            val res = InvoicePdfGenerator.downloadPdfToDeviceDownloads(context, business, order)
                            downloadResult = res
                            if (!res.success) {
                                portalFeedbackError = res.errorMessage ?: "Unable to download PDF receipt."
                            }
                            isExportingPdf = false
                        }
                    }
                },
                enabled = !isExportingPdf,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("customer_portal_download_receipt_button")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isExportingPdf) "Saving PDF..." else "Download PDF Receipt")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Close") }
        }
    ) {
        StatusPill("Public Token: $token", StatusInfoContainer, StatusInfo)
        Text("${business.name} — Order ${order.orderNumber}", fontWeight = FontWeight.Bold)
        val orderStatus = order.orderStatusEnum()
        val portalTimelineSteps = remember {
            listOf(
                DeliveryTimelineStep(OrderStatus.PENDING.name, "Pending"),
                DeliveryTimelineStep(OrderStatus.CONFIRMED.name, "Confirmed"),
                DeliveryTimelineStep(OrderStatus.PROCESSING.name, "Processing"),
                DeliveryTimelineStep(OrderStatus.DISPATCHED.name, "Dispatched"),
                DeliveryTimelineStep(OrderStatus.COMPLETED.name, "Completed")
            )
        }
        val portalActiveIdx = when (orderStatus) {
            OrderStatus.PENDING -> 0
            OrderStatus.CONFIRMED -> 1
            OrderStatus.PROCESSING -> 2
            OrderStatus.DISPATCHED -> 3
            OrderStatus.COMPLETED -> 4
            OrderStatus.CANCELLED -> 0
        }
        Surface(
            color = tokens.subtleSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, tokens.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            LiveDeliveryStepTimeline(
                steps = portalTimelineSteps,
                activeStepIndex = portalActiveIdx,
                isCompleted = orderStatus == OrderStatus.COMPLETED,
                isCancelled = orderStatus == OrderStatus.CANCELLED,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                timelineTag = "customer_portal_delivery_timeline"
            )
        }
        Text("Status: ${orderStatus.label}", style = MaterialTheme.typography.bodyMedium)
        Text("Payment: ${order.paymentStatusEnum().label} (${CurrencyFormat.formatNaira(order.amountPaidKobo, cur)} of ${CurrencyFormat.formatNaira(order.totalKobo, cur)})", style = MaterialTheme.typography.bodySmall)
        Text("Delivery Destination: ${order.deliveryAddress ?: order.deliveryState ?: "Confirmed at checkout"}", style = MaterialTheme.typography.bodySmall)

        if (qrMatrix != null) {
            Surface(
                color = tokens.subtleSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, tokens.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = tokens.primaryBrand, modifier = Modifier.size(18.dp))
                        Text("Live Order & Receipt QR Code", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0xFFDCE5E0))
                    ) {
                        Canvas(
                            modifier = Modifier
                                .padding(12.dp)
                                .size(164.dp)
                                .testTag("customer_portal_qr_code")
                        ) {
                            val cell = size.width / qrMatrix.size.toFloat()
                            for (r in 0 until qrMatrix.size) {
                                for (c in 0 until qrMatrix.size) {
                                    if (qrMatrix.isDark(r, c)) {
                                        drawRect(
                                            color = Color.Black,
                                            topLeft = Offset(c * cell, r * cell),
                                            size = Size(cell + 0.5f, cell + 0.5f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = "Scan to open live tracking and download the PDF sales receipt.",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText
                    )
                    Text(
                        text = portalUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val file = QrCodeEncoder.saveQrPngToCacheForShare(
                                        context,
                                        portalUrl,
                                        "QR_${order.orderNumber}.png"
                                    )
                                    if (!SystemActions.shareImageFile(
                                            context,
                                            file,
                                            "${business.name} Order ${order.orderNumber} QR",
                                            "Scan or open to track your order and download your PDF sales receipt: $portalUrl"
                                        )
                                    ) {
                                        portalFeedbackError = "No app found to share QR image."
                                    }
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("customer_portal_share_qr_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share QR")
                        }
                        OutlinedButton(
                            onClick = {
                                SystemActions.copyToClipboard(
                                    context,
                                    "Tracking Link",
                                    "Track your order ${order.orderNumber} from ${business.name}: $portalUrl"
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("customer_portal_copy_link_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Link")
                        }
                    }
                }
            }
        }

        downloadResult?.takeIf { it.success }?.let { saved ->
            Surface(
                color = StatusSuccessContainer,
                border = BorderStroke(1.dp, StatusSuccess.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("customer_portal_pdf_saved_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("PDF Saved: ${saved.fileName}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = StatusSuccess)
                        Text(saved.displayPath, style = MaterialTheme.typography.labelSmall)
                    }
                    if (saved.contentUri != null) {
                        OutlinedButton(
                            onClick = { SystemActions.openPdfUri(context, saved.contentUri) },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("Open") }
                    }
                }
            }
        }

        if (!portalFeedbackError.isNullOrBlank()) {
            Text(portalFeedbackError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        if (showCallDispatchRider) {
            Button(
                onClick = { SystemActions.dialPhone(context, resolvedRiderPhone) },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("customer_portal_call_rider_button")
            ) {
                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Call Dispatch Rider · ${order.courierName.orEmpty()}")
            }
        }
        OutlinedButton(
            onClick = { SystemActions.openUrl(context, portalUrl) },
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("customer_portal_open_web_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Open Live Customer Web Portal")
        }
        OutlinedButton(
            onClick = onTrackOnMap,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Track Delivery & Rider on Google Maps")
        }
        if (checkoutUrl != null) {
            OutlinedButton(
                onClick = { SystemActions.openUrl(context, checkoutUrl) },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pay ${CurrencyFormat.formatNaira(order.outstandingKobo, cur)} via ${business.paymentGatewayProviderEnum().label}")
            }
        }
        if (waMetaLink != null) {
            OutlinedButton(
                onClick = { SystemActions.openUrl(context, waMetaLink) },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = if (tokens.isDark) Color(0xFF4ADE80) else ChannelWhatsApp,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Message Store on WhatsApp")
            }
        }
    }
}
