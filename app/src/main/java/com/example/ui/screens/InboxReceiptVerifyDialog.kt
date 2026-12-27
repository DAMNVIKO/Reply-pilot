package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.data.model.Business
import com.example.data.model.Conversation
import com.example.data.model.Order
import com.example.data.model.PaymentMethod
import com.example.data.repository.ReceiptVerificationResult
import com.example.ui.components.AdaptiveFormModal
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InboxReceiptVerifyDialog(
    business: Business,
    conversation: Conversation,
    orders: List<Order>,
    receiptVerifyState: UiState<ReceiptVerificationResult>?,
    onPickReceiptUri: (android.net.Uri, Order?) -> Unit,
    onClearState: () -> Unit,
    onConfirmPayment: (Order, Long, PaymentMethod, String?, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    val cur = business.currency
    val prioritizedOrders = remember(orders, conversation) {
        val matchingCustomer = orders.filter { o ->
            o.outstandingKobo > 0L && (
                (conversation.customerId != null && o.customerId == conversation.customerId) ||
                    o.customerName.equals(conversation.customerName, ignoreCase = true) ||
                    (!conversation.customerPhone.isNullOrBlank() && o.customerPhone == conversation.customerPhone)
                )
        }
        val otherUnpaid = orders.filter { o -> o.outstandingKobo > 0L && matchingCustomer.none { it.id == o.id } }
        val paid = orders.filter { o -> o.outstandingKobo <= 0L }
        matchingCustomer + otherUnpaid + paid
    }

    var selectedOrder by remember(prioritizedOrders) {
        mutableStateOf(prioritizedOrders.firstOrNull())
    }
    var orderDropdownExpanded by remember { mutableStateOf(false) }
    var amountNaira by remember(selectedOrder) {
        mutableStateOf(CurrencyFormat.koboToEditableNaira(selectedOrder?.outstandingKobo ?: 0L))
    }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.BANK_TRANSFER) }
    var reference by remember { mutableStateOf("") }
    var notifyCustomer by remember { mutableStateOf(true) }

    LaunchedEffect(receiptVerifyState) {
        if (receiptVerifyState is UiState.Success) {
            val res = receiptVerifyState.data
            if (res.amountNaira > 0L) {
                amountNaira = res.amountNaira.toString()
            }
            paymentMethod = res.paymentMethod
            val refParts = listOfNotNull(
                res.bankOrProvider.takeIf { it.isNotBlank() },
                res.referenceNumber.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            if (refParts.isNotBlank()) {
                reference = refParts
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickReceiptUri(uri, selectedOrder)
        }
    }

    val parsedAmountKobo = CurrencyFormat.parseNairaInputToKobo(amountNaira)

    AdaptiveFormModal(
        title = "AI Payment Receipt Verification",
        subtitle = "Verify bank transfer or POS slip for ${conversation.customerName}",
        onDismiss = {
            onClearState()
            onDismiss()
        },
        confirmButton = {
            val order = selectedOrder
            Button(
                onClick = {
                    if (order != null && parsedAmountKobo > 0L) {
                        onConfirmPayment(
                            order,
                            parsedAmountKobo,
                            paymentMethod,
                            reference.trim().ifBlank { null },
                            notifyCustomer
                        )
                        onDismiss()
                    }
                },
                enabled = order != null && parsedAmountKobo > 0L && receiptVerifyState !is UiState.Loading,
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("receipt_verify_confirm_button")
            ) {
                Text("Record Verified Payment")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onClearState()
                    onDismiss()
                },
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Close") }
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth().testTag("inbox_receipt_verify_dialog")) {
        if (prioritizedOrders.isEmpty()) {
            Surface(
                color = StatusWarningContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Create an order first using \"AI Order\" so you can link and settle a customer's payment receipt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusWarning,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            ExposedDropdownMenuBox(
                expanded = orderDropdownExpanded,
                onExpandedChange = { orderDropdownExpanded = !orderDropdownExpanded }
            ) {
                OutlinedTextField(
                    value = selectedOrder?.let { o ->
                        "${o.orderNumber} · ${o.customerName} (Due ${CurrencyFormat.formatNaira(o.outstandingKobo, cur)})"
                    } ?: "Select Order",
                    onValueChange = {},
                    readOnly = true,
                    shape = RoundedCornerShape(16.dp),
                    label = { Text("Order to Settle") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = orderDropdownExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = orderDropdownExpanded,
                    onDismissRequest = { orderDropdownExpanded = false }
                ) {
                    prioritizedOrders.take(15).forEach { o ->
                        DropdownMenuItem(
                            text = {
                                Text("${o.orderNumber} · ${o.customerName} (Due ${CurrencyFormat.formatNaira(o.outstandingKobo, cur)})")
                            },
                            onClick = {
                                selectedOrder = o
                                orderDropdownExpanded = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            enabled = receiptVerifyState !is UiState.Loading,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("receipt_verify_pick_button")
        ) {
            if (receiptVerifyState is UiState.Loading) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Analyzing receipt with Gemini Vision…")
            } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pick Transfer / POS Receipt Screenshot")
            }
        }

        when (receiptVerifyState) {
            is UiState.Success -> {
                val res = receiptVerifyState.data
                val cardBg = if (res.isValidReceipt) StatusSuccessContainer else StatusWarningContainer
                val cardFg = if (res.isValidReceipt) StatusSuccess else StatusWarning
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = cardBg,
                    border = BorderStroke(1.dp, cardFg.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("receipt_verify_result_card")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = if (res.isValidReceipt) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = cardFg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (res.isValidReceipt) "Receipt Verified" else "Needs Manual Check",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cardFg
                                )
                            }
                            StatusPill(
                                label = res.bankOrProvider.ifBlank { res.paymentMethod.label },
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = cardFg
                            )
                        }
                        Text(
                            text = res.confidenceSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (res.senderName.isNotBlank() || res.transactionDate.isNotBlank()) {
                            Text(
                                text = listOfNotNull(
                                    res.senderName.takeIf { it.isNotBlank() }?.let { "Sender: $it" },
                                    res.transactionDate.takeIf { it.isNotBlank() }?.let { "Date: $it" }
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText
                            )
                        }
                    }
                }
            }
            is UiState.Error -> {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = StatusDangerContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = receiptVerifyState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusDanger,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            else -> Unit
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = amountNaira,
            onValueChange = { amountNaira = it },
            label = { Text("Verified Amount (₦) *") },
            leadingIcon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("receipt_verify_amount_input")
        )

        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PaymentMethod.entries.forEach { pm ->
                FilterChip(
                    selected = paymentMethod == pm,
                    onClick = { paymentMethod = pm },
                    shape = CircleShape,
                    label = { Text(pm.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = reference,
            onValueChange = { reference = it },
            label = { Text("Bank / Session Reference") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("receipt_verify_reference_input")
        )

        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = notifyCustomer,
                onCheckedChange = { notifyCustomer = it }
            )
            Text(
                text = "Send confirmation reply to ${conversation.customerName} on WhatsApp",
                style = MaterialTheme.typography.bodySmall
            )
        }
        }
    }
}
