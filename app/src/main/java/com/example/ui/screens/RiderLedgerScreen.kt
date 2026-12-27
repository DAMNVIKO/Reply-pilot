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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.core.MapsRuntimeHelper
import com.example.core.NigerianGeo
import com.example.data.model.Business
import com.example.data.model.DeliveryRecord
import com.example.data.model.Order
import com.example.data.model.PaymentMethod
import com.example.data.model.Rider
import com.example.data.model.RiderLedgerStatus
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RiderLedgerScreen(
    business: Business,
    riders: List<Rider>,
    deliveries: List<DeliveryRecord>,
    orders: List<Order>,
    isExpanded: Boolean,
    onSaveRider: (String, String, String, String?) -> Unit,
    onAssignDelivery: (Order, Rider) -> Unit,
    onRecordCollection: (DeliveryRecord, Long) -> Unit,
    onRecordRemittance: (DeliveryRecord, Long) -> Unit,
    onDeleteRider: (Rider) -> Unit,
    onOpenTrackingMap: () -> Unit = {}
) {
    val tokens = LocalBrandTokens.current
    val cur = business.currency

    var showAddRider by remember { mutableStateOf(false) }
    var showAssignOrder by remember { mutableStateOf(false) }
    var collectTarget by remember { mutableStateOf<DeliveryRecord?>(null) }
    var remitTarget by remember { mutableStateOf<DeliveryRecord?>(null) }

    val overdueDeliveries = remember(deliveries) { deliveries.filter { it.isOverdueRemittance() } }
    val expectedTotal = remember(riders) { riders.sumOf { it.expectedCashKobo } }
    val collectedTotal = remember(riders) { riders.sumOf { it.collectedCashKobo } }
    val remittedTotal = remember(riders) { riders.sumOf { it.remittedCashKobo } }
    val heldTotal = remember(riders) { riders.sumOf { it.outstandingBalanceKobo } }

    val context = LocalContext.current
    val mapsKeyConfigured = remember { MapsRuntimeHelper.isApiKeyConfigured() }
    val playServicesReady = remember(context) { MapsRuntimeHelper.isPlayServicesReady(context) }
    var authFallbackTriggered by remember(context) {
        mutableStateOf(MapsRuntimeHelper.isKeyMarkedAuthFailed(context))
    }
    var mapTilesLoaded by remember { mutableStateOf(false) }
    val canRenderGoogleMap = mapsKeyConfigured && playServicesReady && !authFallbackTriggered
    val hubCoords = remember(business.state) { NigerianGeo.coordinatesForState(business.state) }

    LaunchedEffect(canRenderGoogleMap) {
        if (canRenderGoogleMap && !mapTilesLoaded) {
            kotlinx.coroutines.delay(5_000L)
            if (!mapTilesLoaded) {
                MapsRuntimeHelper.markKeyAuthFailed(context)
                authFallbackTriggered = true
            }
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
                title = "Rider Ledger",
                subtitle = "Pay on Delivery cash collection, remittance reconciliation, and dispatch map",
                primaryActionLabel = "Add Rider",
                primaryActionIcon = Icons.Rounded.Add,
                onPrimaryAction = { showAddRider = true },
                secondaryActionLabel = if (riders.isNotEmpty() && orders.isNotEmpty()) "Dispatch POD Order" else null,
                onSecondaryAction = { showAssignOrder = true }
            )
        }

        if (overdueDeliveries.isNotEmpty()) {
            item {
                Surface(color = StatusDangerContainer, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusDanger)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${overdueDeliveries.size} rider delivery cash collection(s) have exceeded 24 hours without full remittance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusDanger,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Ledger Totals
        item {
            ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    LedgerMetric("Expected", CurrencyFormat.formatNaira(expectedTotal, cur))
                    LedgerMetric("Collected", CurrencyFormat.formatNaira(collectedTotal, cur))
                    LedgerMetric("Remitted", CurrencyFormat.formatNaira(remittedTotal, cur))
                    LedgerMetric("Cash Held", CurrencyFormat.formatNaira(heldTotal, cur), highlight = heldTotal > 0L)
                }
            }
        }

        // Google Maps Platform Dispatch & Rider Map
        item {
            ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = tokens.primaryBrand)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Live Dispatch & Rider Map (${business.state ?: "Lagos"})", style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(
                        onClick = onOpenTrackingMap,
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Full Radar", fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (canRenderGoogleMap) {
                    val center = LatLng(hubCoords.first, hubCoords.second)
                    val cameraState = rememberCameraPositionState {
                        position = CameraPosition.fromLatLngZoom(center, 11.5f)
                    }
                    GoogleMap(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .testTag("rider_google_map"),
                        cameraPositionState = cameraState,
                        onMapLoaded = { mapTilesLoaded = true }
                    ) {
                        Marker(
                            state = MarkerState(position = center),
                            title = business.name,
                            snippet = "Dispatch Hub (${business.state ?: "Lagos"})"
                        )
                        riders.forEachIndexed { idx, r ->
                            val lat = r.currentLat ?: (hubCoords.first + idx * 0.015)
                            val lng = r.currentLng ?: (hubCoords.second + idx * 0.015)
                            Marker(
                                state = MarkerState(position = LatLng(lat, lng)),
                                title = "${r.name} (${r.riderCode})",
                                snippet = "Cash Held: ${CurrencyFormat.formatNaira(r.outstandingBalanceKobo, cur)}"
                            )
                        }
                    }
                } else {
                    Surface(color = tokens.subtleSurface, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Google Maps Dispatch Hub: ${business.state ?: "Lagos"} (${hubCoords.first}, ${hubCoords.second})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (authFallbackTriggered) {
                                    "Google Maps API key authorization failed for ${context.packageName}. Enable Maps SDK for Android and add your debug/release SHA-1 in Google Cloud Console, or tap Full Radar for the offline coordinate radar."
                                } else {
                                    "Add your MAPS_API_KEY in the AI Studio Secrets panel to render the interactive Google Maps view with live rider and delivery pins."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                    }
                }
            }
        }

        // Riders List
        if (riders.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.LocalShipping,
                    title = "No independent riders added",
                    message = "Add dispatch riders to assign Pay on Delivery orders and track cash collected vs remitted.",
                    actionLabel = "Add Rider",
                    onAction = { showAddRider = true }
                )
            }
        } else {
            items(riders, key = { it.id }) { rider ->
                ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("rider_card_${rider.id}")) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rider.name} · ${rider.riderCode}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${rider.phone} · ${rider.hubArea ?: "Mainland"}", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                        }
                        IconButton(onClick = { onDeleteRider(rider) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove rider", tint = StatusDanger)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill("Expected ${CurrencyFormat.formatNaira(rider.expectedCashKobo, cur)}", MaterialTheme.colorScheme.surfaceVariant, tokens.mutedText)
                        StatusPill("Collected ${CurrencyFormat.formatNaira(rider.collectedCashKobo, cur)}", tokens.accentSoft, tokens.primaryBrand)
                        StatusPill(
                            "Held ${CurrencyFormat.formatNaira(rider.outstandingBalanceKobo, cur)}",
                            if (rider.outstandingBalanceKobo > 0L) StatusWarningContainer else StatusSuccessContainer,
                            if (rider.outstandingBalanceKobo > 0L) StatusWarning else StatusSuccess
                        )
                    }
                }
            }
        }

        // Delivery Records & Cash Reconciliation
        if (deliveries.isNotEmpty()) {
            item {
                Text("Dispatched POD Deliveries", style = MaterialTheme.typography.titleMedium)
            }
            items(deliveries, key = { it.id }) { del ->
                ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${del.orderNumber} · ${del.customerName}", fontWeight = FontWeight.SemiBold)
                            Text("Rider: ${del.riderName} · ${del.deliveryAddress ?: "Address on file"}", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                        }
                        StatusPill(
                            label = del.statusEnum().label,
                            containerColor = if (del.statusEnum() == RiderLedgerStatus.FULLY_REMITTED) StatusSuccessContainer else StatusWarningContainer,
                            contentColor = if (del.statusEnum() == RiderLedgerStatus.FULLY_REMITTED) StatusSuccess else StatusWarning
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Expected ${CurrencyFormat.formatNaira(del.expectedCashKobo, cur)} · Collected ${CurrencyFormat.formatNaira(del.actualCollectedKobo, cur)} · Remitted ${CurrencyFormat.formatNaira(del.remittedAmountKobo, cur)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { collectTarget = del },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("Record Cash Collected") }
                        if (del.outstandingRiderBalanceKobo > 0L) {
                            Button(
                                onClick = { remitTarget = del },
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Record Remittance") }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showAddRider) {
        AddRiderDialog(
            defaultHub = business.state ?: "Lagos Mainland",
            onDismiss = { showAddRider = false },
            onSave = { name, phone, hub, notes ->
                onSaveRider(name, phone, hub, notes)
                showAddRider = false
            }
        )
    }

    if (showAssignOrder) {
        AssignPodDialog(
            orders = orders.filter { it.paymentMethodEnum() == PaymentMethod.PAY_ON_DELIVERY || it.outstandingKobo > 0L },
            riders = riders,
            currencySymbol = cur,
            onDismiss = { showAssignOrder = false },
            onAssign = { order, rider ->
                onAssignDelivery(order, rider)
                showAssignOrder = false
            }
        )
    }

    collectTarget?.let { del ->
        CashAmountDialog(
            title = "Cash Collected by ${del.riderName}",
            defaultKobo = del.expectedCashKobo,
            onDismiss = { collectTarget = null },
            onConfirm = { amt ->
                onRecordCollection(del, amt)
                collectTarget = null
            }
        )
    }

    remitTarget?.let { del ->
        CashAmountDialog(
            title = "Remittance from ${del.riderName}",
            defaultKobo = del.outstandingRiderBalanceKobo,
            onDismiss = { remitTarget = null },
            onConfirm = { amt ->
                onRecordRemittance(del, amt)
                remitTarget = null
            }
        )
    }
}

@Composable
private fun LedgerMetric(label: String, value: String, highlight: Boolean = false) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = LocalBrandTokens.current.mutedText)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (highlight) StatusDanger else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun AddRiderDialog(defaultHub: String, onDismiss: () -> Unit, onSave: (String, String, String, String?) -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+234") }
    var hub by remember { mutableStateOf(defaultHub) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Add Delivery Rider", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Rider full name *") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (+234) *") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hub, onValueChange = { hub = it }, label = { Text("Dispatch hub / area") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Bike / guarantor notes") }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), phone.trim(), hub.trim(), notes.trim().ifBlank { null }) },
                enabled = name.isNotBlank() && phone.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Save Rider")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssignPodDialog(
    orders: List<Order>,
    riders: List<Rider>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onAssign: (Order, Rider) -> Unit
) {
    var selectedOrder by remember { mutableStateOf(orders.firstOrNull()) }
    var selectedRider by remember { mutableStateOf(riders.firstOrNull()) }
    var orderExp by remember { mutableStateOf(false) }
    var riderExp by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Dispatch POD Order to Rider", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (orders.isEmpty()) {
                    Text("No open or Pay on Delivery orders available to assign.")
                } else {
                    ExposedDropdownMenuBox(expanded = orderExp, onExpandedChange = { orderExp = !orderExp }) {
                        OutlinedTextField(
                            value = selectedOrder?.let { "${it.orderNumber} - ${it.customerName} (${CurrencyFormat.formatNaira(it.outstandingKobo, currencySymbol)})" } ?: "Select order",
                            onValueChange = {},
                            readOnly = true,
                            shape = RoundedCornerShape(16.dp),
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = orderExp) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = orderExp, onDismissRequest = { orderExp = false }) {
                            orders.forEach { o ->
                                DropdownMenuItem(text = { Text("${o.orderNumber} · ${o.customerName}") }, onClick = { selectedOrder = o; orderExp = false })
                            }
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = riderExp, onExpandedChange = { riderExp = !riderExp }) {
                    OutlinedTextField(
                        value = selectedRider?.let { "${it.name} (${it.riderCode})" } ?: "Select rider",
                        onValueChange = {},
                        readOnly = true,
                        shape = RoundedCornerShape(16.dp),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = riderExp) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = riderExp, onDismissRequest = { riderExp = false }) {
                        riders.forEach { r ->
                            DropdownMenuItem(text = { Text("${r.name} · ${r.hubArea ?: ""}") }, onClick = { selectedRider = r; riderExp = false })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (selectedOrder != null && selectedRider != null) onAssign(selectedOrder!!, selectedRider!!) },
                enabled = selectedOrder != null && selectedRider != null,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Assign Rider") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun CashAmountDialog(title: String, defaultKobo: Long, onDismiss: () -> Unit, onConfirm: (Long) -> Unit) {
    var amountNaira by remember { mutableStateOf(CurrencyFormat.koboToEditableNaira(defaultKobo)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = amountNaira,
                onValueChange = { amountNaira = it },
                label = { Text("Amount (₦)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            val kobo = CurrencyFormat.parseNairaInputToKobo(amountNaira)
            Button(
                onClick = { onConfirm(kobo) },
                enabled = kobo > 0L,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Confirm") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}
