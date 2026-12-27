package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.core.DispatchGeoEngine
import com.example.data.model.Order
import com.example.data.model.Rider
import com.example.data.model.RiderTrackingStatus
import com.example.ui.components.AdaptiveFormModal
import com.example.ui.components.ResponsiveFieldPair

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddFleetRiderDialog(
    defaultCity: String,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, city: String, hubArea: String, vehicleType: String, vehiclePlate: String?, notes: String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+234") }
    var selectedCity by remember {
        mutableStateOf(DispatchGeoEngine.normalizeCityName(defaultCity))
    }
    val zonesForSelectedCity = remember(selectedCity) { DispatchGeoEngine.zonesForCityName(selectedCity) }
    var selectedZone by remember(selectedCity) { mutableStateOf(zonesForSelectedCity.first().name) }
    var zoneExpanded by remember { mutableStateOf(false) }
    var vehicleType by remember { mutableStateOf("Dispatch Bike") }
    var vehiclePlate by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AdaptiveFormModal(
        title = "Add Lagos / Abuja Dispatch Rider",
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        phone.trim(),
                        selectedCity,
                        selectedZone,
                        vehicleType,
                        vehiclePlate.trim().ifBlank { null },
                        notes.trim().ifBlank { null }
                    )
                },
                enabled = name.isNotBlank() && phone.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("save_fleet_rider_button")
            ) {
                Text("Save Rider")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Cancel")
            }
        }
    ) {
                Text("Dispatch City", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Lagos", "Abuja FCT").forEach { city ->
                        FilterChip(
                            selected = selectedCity == city,
                            onClick = {
                                selectedCity = city
                                selectedZone = DispatchGeoEngine.zonesForCityName(city).first().name
                            },
                            shape = CircleShape,
                            label = { Text(city) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("add_rider_city_${city.lowercase().replace(" ", "_")}")
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Rider full name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("add_rider_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone (+234) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("add_rider_phone_input")
                )
                ExposedDropdownMenuBox(
                    expanded = zoneExpanded,
                    onExpandedChange = { zoneExpanded = !zoneExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedZone,
                        onValueChange = {},
                        readOnly = true,
                        shape = RoundedCornerShape(16.dp),
                        label = { Text("Primary Dispatch Hub / Zone") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = zoneExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = zoneExpanded, onDismissRequest = { zoneExpanded = false }) {
                        zonesForSelectedCity.forEach { z ->
                            DropdownMenuItem(
                                text = { Text(z.name) },
                                onClick = {
                                    selectedZone = z.name
                                    zoneExpanded = false
                                }
                            )
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Dispatch Bike", "Mini Van", "Car Courier").forEach { vt ->
                        FilterChip(
                            selected = vehicleType == vt,
                            onClick = { vehicleType = vt },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            label = { Text(vt) }
                        )
                    }
                }
                OutlinedTextField(
                    value = vehiclePlate,
                    onValueChange = { vehiclePlate = it },
                    label = { Text("Plate number (e.g. LAG-482-QA / ABJ-305-FC)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Guarantor / bike notes") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun UpdateRiderLocationDialog(
    rider: Rider,
    onDismiss: () -> Unit,
    onConfirm: (city: String, zone: String, lat: Double, lng: Double, status: RiderTrackingStatus, speedKmh: Long, vehiclePlate: String?) -> Unit
) {
    var selectedCity by remember { mutableStateOf(DispatchGeoEngine.resolveCityForRider(rider)) }
    val cityZones = remember(selectedCity) { DispatchGeoEngine.zonesForCityName(selectedCity) }
    var selectedZone by remember(rider) {
        mutableStateOf(
            rider.currentZone?.takeIf { z -> cityZones.any { it.name == z } } ?: cityZones.first().name
        )
    }
    var zoneExpanded by remember { mutableStateOf(false) }
    var latText by remember(rider) { mutableStateOf((rider.currentLat ?: cityZones.first().lat).toString()) }
    var lngText by remember(rider) { mutableStateOf((rider.currentLng ?: cityZones.first().lng).toString()) }
    var status by remember(rider) { mutableStateOf(rider.trackingStatusEnum()) }
    var speedText by remember(rider) { mutableStateOf((rider.speedKmh ?: 30L).toString()) }
    var plateText by remember(rider) { mutableStateOf(rider.vehiclePlate.orEmpty()) }

    val parsedLat = latText.toDoubleOrNull()
    val parsedLng = lngText.toDoubleOrNull()

    AdaptiveFormModal(
        title = "Update GPS Ping · ${rider.name}",
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    if (parsedLat != null && parsedLng != null) {
                        onConfirm(
                            selectedCity,
                            selectedZone,
                            parsedLat,
                            parsedLng,
                            status,
                            speedText.toLongOrNull() ?: 0L,
                            plateText.trim().ifBlank { null }
                        )
                    }
                },
                enabled = parsedLat != null && parsedLng != null,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("confirm_rider_gps_update_button")
            ) {
                Text("Broadcast GPS")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Cancel")
            }
        }
    ) {
                Text("City Corridor", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Lagos", "Abuja FCT").forEach { city ->
                        FilterChip(
                            selected = selectedCity == city,
                            onClick = {
                                selectedCity = city
                                val firstZone = DispatchGeoEngine.zonesForCityName(city).first()
                                selectedZone = firstZone.name
                                latText = firstZone.lat.toString()
                                lngText = firstZone.lng.toString()
                            },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            label = { Text(city) }
                        )
                    }
                }
                ExposedDropdownMenuBox(
                    expanded = zoneExpanded,
                    onExpandedChange = { zoneExpanded = !zoneExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedZone,
                        onValueChange = {},
                        readOnly = true,
                        shape = RoundedCornerShape(16.dp),
                        label = { Text("Current Checkpoint Zone") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = zoneExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = zoneExpanded, onDismissRequest = { zoneExpanded = false }) {
                        cityZones.forEach { z ->
                            DropdownMenuItem(
                                text = { Text("${z.name} (${z.city})") },
                                onClick = {
                                    selectedZone = z.name
                                    latText = z.lat.toString()
                                    lngText = z.lng.toString()
                                    zoneExpanded = false
                                }
                            )
                        }
                    }
                }
                Text("Tracking Status", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RiderTrackingStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = {
                                status = st
                                if (st == RiderTrackingStatus.AVAILABLE || st == RiderTrackingStatus.OFF_DUTY || st == RiderTrackingStatus.AT_DROPOFF) {
                                    speedText = "0"
                                } else if ((speedText.toLongOrNull() ?: 0L) == 0L) {
                                    speedText = if (selectedCity == "Abuja FCT") "40" else "30"
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            label = { Text(st.label) }
                        )
                    }
                }
                ResponsiveFieldPair(
                    firstField = { mod ->
                        OutlinedTextField(
                            value = speedText,
                            onValueChange = { speedText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Speed (km/h)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = mod.testTag("rider_gps_speed_input")
                        )
                    },
                    secondField = { mod ->
                        OutlinedTextField(
                            value = plateText,
                            onValueChange = { plateText = it },
                            label = { Text("Vehicle Plate") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = mod
                        )
                    }
                )
                ResponsiveFieldPair(
                    firstField = { mod ->
                        OutlinedTextField(
                            value = latText,
                            onValueChange = { latText = it },
                            label = { Text("Latitude") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = mod
                        )
                    },
                    secondField = { mod ->
                        OutlinedTextField(
                            value = lngText,
                            onValueChange = { lngText = it },
                            label = { Text("Longitude") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = mod
                        )
                    }
                )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DispatchOrderTrackingDialog(
    orders: List<Order>,
    riders: List<Rider>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onDispatch: (order: Order, rider: Rider, city: String, dropoffZone: String) -> Unit
) {
    var selectedOrder by remember { mutableStateOf(orders.firstOrNull()) }
    var selectedRider by remember { mutableStateOf(riders.firstOrNull()) }
    var orderExpanded by remember { mutableStateOf(false) }
    var riderExpanded by remember { mutableStateOf(false) }

    val initialCity = remember(selectedOrder, selectedRider) {
        DispatchGeoEngine.normalizeCityName(
            selectedOrder?.deliveryState ?: selectedRider?.let { DispatchGeoEngine.resolveCityForRider(it) } ?: "Lagos"
        )
    }
    var selectedCity by remember(initialCity) { mutableStateOf(initialCity) }
    val zones = remember(selectedCity) { DispatchGeoEngine.zonesForCityName(selectedCity) }
    var selectedZone by remember(selectedCity, selectedOrder) {
        val guessed = DispatchGeoEngine.resolveCoordinatesForAddress(selectedOrder?.deliveryAddress, selectedCity).third
        mutableStateOf(guessed)
    }
    var zoneExpanded by remember { mutableStateOf(false) }

    AdaptiveFormModal(
        title = "Dispatch Order with Live Tracking",
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    if (selectedOrder != null && selectedRider != null) {
                        onDispatch(selectedOrder!!, selectedRider!!, selectedCity, selectedZone)
                    }
                },
                enabled = selectedOrder != null && selectedRider != null,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("confirm_dispatch_tracking_button")
            ) {
                Text("Dispatch & Track")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Cancel")
            }
        }
    ) {
                if (orders.isEmpty()) {
                    Text("No active orders available to dispatch.")
                } else {
                    ExposedDropdownMenuBox(expanded = orderExpanded, onExpandedChange = { orderExpanded = !orderExpanded }) {
                        OutlinedTextField(
                            value = selectedOrder?.let {
                                "${it.orderNumber} · ${it.customerName} (${CurrencyFormat.formatNaira(it.totalKobo, currencySymbol)})"
                            } ?: "Select order",
                            onValueChange = {},
                            readOnly = true,
                            shape = RoundedCornerShape(16.dp),
                            label = { Text("Order") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = orderExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = orderExpanded, onDismissRequest = { orderExpanded = false }) {
                            orders.forEach { o ->
                                DropdownMenuItem(
                                    text = { Text("${o.orderNumber} · ${o.customerName} (${o.deliveryState ?: "Lagos"})") },
                                    onClick = {
                                        selectedOrder = o
                                        orderExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = riderExpanded, onExpandedChange = { riderExpanded = !riderExpanded }) {
                    OutlinedTextField(
                        value = selectedRider?.let {
                            "${it.name} · ${DispatchGeoEngine.resolveCityForRider(it)} (${it.trackingStatusEnum().label})"
                        } ?: "Select rider",
                        onValueChange = {},
                        readOnly = true,
                        shape = RoundedCornerShape(16.dp),
                        label = { Text("Dispatch Rider") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = riderExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = riderExpanded, onDismissRequest = { riderExpanded = false }) {
                        riders.forEach { r ->
                            DropdownMenuItem(
                                text = { Text("${r.name} · ${DispatchGeoEngine.resolveCityForRider(r)} (${r.currentZone ?: r.hubArea ?: ""})") },
                                onClick = {
                                    selectedRider = r
                                    riderExpanded = false
                                }
                            )
                        }
                    }
                }
                Text("Drop-off City", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Lagos", "Abuja FCT").forEach { city ->
                        FilterChip(
                            selected = selectedCity == city,
                            onClick = {
                                selectedCity = city
                                selectedZone = DispatchGeoEngine.zonesForCityName(city).first().name
                            },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            label = { Text(city) }
                        )
                    }
                }
                ExposedDropdownMenuBox(expanded = zoneExpanded, onExpandedChange = { zoneExpanded = !zoneExpanded }) {
                    OutlinedTextField(
                        value = selectedZone,
                        onValueChange = {},
                        readOnly = true,
                        shape = RoundedCornerShape(16.dp),
                        label = { Text("Customer Drop-off Zone") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = zoneExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = zoneExpanded, onDismissRequest = { zoneExpanded = false }) {
                        zones.forEach { z ->
                            DropdownMenuItem(
                                text = { Text(z.name) },
                                onClick = {
                                    selectedZone = z.name
                                    zoneExpanded = false
                                }
                            )
                        }
                    }
                }
    }
}
