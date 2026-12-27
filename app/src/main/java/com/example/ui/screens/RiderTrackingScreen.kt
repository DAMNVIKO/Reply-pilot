package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.CurrencyFormat
import com.example.core.DispatchCityFilter
import com.example.core.DispatchGeoEngine
import com.example.core.GoogleRoutesClient
import com.example.core.RoadRouteResult
import com.example.core.SystemActions
import com.example.data.model.Business
import com.example.data.model.DeliveryRecord
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Rider
import com.example.data.model.RiderLedgerStatus
import com.example.data.model.RiderTrackingStatus
import com.example.data.sql.RiderGpsWaypointEntity
import com.example.ui.components.DeliveryTimelineStep
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.LiveDeliveryStepTimeline
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.ResponsiveTwoColumnGrid
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedTabStrip
import com.example.ui.components.StatusPill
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
import com.google.android.gms.location.LocationServices
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RiderTrackingScreen(
    business: Business,
    riders: List<Rider>,
    deliveries: List<DeliveryRecord>,
    orders: List<Order>,
    isExpanded: Boolean,
    focusedOrderId: String? = null,
    waypoints: List<RiderGpsWaypointEntity> = emptyList(),
    onAddRider: (name: String, phone: String, city: String, hubArea: String, vehicleType: String, vehiclePlate: String?, notes: String?) -> Unit,
    onUpdateRiderTelemetry: (rider: Rider, city: String, zone: String, lat: Double, lng: Double, status: RiderTrackingStatus, speedKmh: Long, vehiclePlate: String?) -> Unit,
    onDispatchOrder: (order: Order, rider: Rider, city: String, dropoffZone: String) -> Unit,
    onUpdateDeliveryTracking: (delivery: DeliveryRecord, status: RiderLedgerStatus, note: String?, etaMinutes: Long?) -> Unit,
    onAdvanceRiderStep: (delivery: DeliveryRecord, rider: Rider) -> Unit = { _, _ -> },
    onBroadcastDeviceGps: (rider: Rider, lat: Double, lng: Double) -> Unit = { _, _, _ -> },
    onOpenRiderLedger: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    val cur = business.currency

    var cityFilter by remember { mutableStateOf(DispatchCityFilter.ALL) }
    var statusFilter by remember { mutableStateOf<RiderTrackingStatus?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedRiderId by remember(riders) { mutableStateOf(riders.firstOrNull()?.id) }
    var selectedDeliveryId by remember(deliveries) { mutableStateOf<String?>(null) }
    var focusTrigger by remember { mutableIntStateOf(0) }
    var gpsStatusBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(focusedOrderId, deliveries) {
        if (!focusedOrderId.isNullOrBlank()) {
            val match = deliveries.firstOrNull { it.orderId == focusedOrderId || it.orderNumber == focusedOrderId }
            if (match != null) {
                selectedDeliveryId = match.id
                if (match.riderId.isNotBlank()) selectedRiderId = match.riderId
                val city = DispatchGeoEngine.resolveCityForDelivery(match)
                cityFilter = if (city == "Abuja FCT") DispatchCityFilter.ABUJA else DispatchCityFilter.LAGOS
                focusTrigger++
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun captureDeviceGpsForRider(rider: Rider) {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.lastLocation
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    gpsStatusBanner = null
                    onBroadcastDeviceGps(rider, loc.latitude, loc.longitude)
                    focusTrigger++
                } else {
                    gpsStatusBanner = "Device GPS fix unavailable on this hardware/emulator; use Update GPS / Step Route to broadcast rider coordinates."
                }
            }
            .addOnFailureListener {
                gpsStatusBanner = "Could not acquire device GPS fix; use Update GPS / Step Route instead."
            }
    }

    var pendingGpsRider by remember { mutableStateOf<Rider?>(null) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
            (grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
        val target = pendingGpsRider
        pendingGpsRider = null
        if (granted && target != null) {
            captureDeviceGpsForRider(target)
        } else if (!granted) {
            gpsStatusBanner = "Location permission denied. You can still update rider GPS manually or advance along the route."
        }
    }

    var showAddRiderDialog by remember { mutableStateOf(false) }
    var showDispatchDialog by remember { mutableStateOf(false) }
    var gpsEditRider by remember { mutableStateOf<Rider?>(null) }

    val summary = remember(riders, deliveries, cityFilter) {
        DispatchGeoEngine.computeFleetTelemetrySummary(riders, deliveries, cityFilter)
    }

    val cityScopedRiders = remember(riders, cityFilter) {
        when (cityFilter) {
            DispatchCityFilter.ALL -> riders
            DispatchCityFilter.LAGOS -> riders.filter { DispatchGeoEngine.resolveCityForRider(it) == "Lagos" }
            DispatchCityFilter.ABUJA -> riders.filter { DispatchGeoEngine.resolveCityForRider(it) == "Abuja FCT" }
        }
    }

    val filteredRiders = remember(cityScopedRiders, statusFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        cityScopedRiders.filter { r ->
            val matchStatus = statusFilter == null || r.trackingStatusEnum() == statusFilter
            val matchQuery = q.isEmpty() ||
                r.name.lowercase().contains(q) ||
                r.riderCode.lowercase().contains(q) ||
                r.currentZone.orEmpty().lowercase().contains(q) ||
                r.hubArea.orEmpty().lowercase().contains(q) ||
                r.vehiclePlate.orEmpty().lowercase().contains(q)
            matchStatus && matchQuery
        }
    }

    val activeDeliveries = remember(deliveries, cityFilter, cityScopedRiders) {
        val riderIds = cityScopedRiders.map { it.id }.toSet()
        deliveries.filter { d ->
            val inCity = when (cityFilter) {
                DispatchCityFilter.ALL -> true
                DispatchCityFilter.LAGOS -> DispatchGeoEngine.resolveCityForDelivery(d) == "Lagos" || d.riderId in riderIds
                DispatchCityFilter.ABUJA -> DispatchGeoEngine.resolveCityForDelivery(d) == "Abuja FCT" || d.riderId in riderIds
            }
            val activeStatus = d.statusEnum() == RiderLedgerStatus.ASSIGNED || d.statusEnum() == RiderLedgerStatus.DISPATCHED
            inCity && activeStatus
        }
    }

    val dispatchableOrders = remember(orders) {
        orders.filter { o ->
            o.orderStatusEnum() != OrderStatus.CANCELLED && o.orderStatusEnum() != OrderStatus.COMPLETED
        }
    }

    val selectedRider = remember(riders, cityScopedRiders, selectedRiderId) {
        cityScopedRiders.firstOrNull { it.id == selectedRiderId }
            ?: cityScopedRiders.firstOrNull()
            ?: riders.firstOrNull { it.id == selectedRiderId }
    }

    val selectedRiderActiveDelivery = remember(selectedRider, deliveries) {
        selectedRider?.let { sr ->
            deliveries.firstOrNull { d ->
                d.riderId == sr.id && d.statusEnum() in setOf(
                    RiderLedgerStatus.ASSIGNED,
                    RiderLedgerStatus.DISPATCHED
                )
            }
        }
    }

    var roadRoutesByDeliveryId by remember { mutableStateOf<Map<String, RoadRouteResult>>(emptyMap()) }
    LaunchedEffect(activeDeliveries, riders) {
        if (activeDeliveries.isEmpty()) {
            roadRoutesByDeliveryId = emptyMap()
            return@LaunchedEffect
        }
        val resolved = mutableMapOf<String, RoadRouteResult>()
        activeDeliveries.take(8).forEach { del ->
            val r = riders.firstOrNull { it.id == del.riderId }
            val rLat = r?.currentLat
            val rLng = r?.currentLng
            val dLat = del.deliveryLat
            val dLng = del.deliveryLng
            if (rLat != null && rLng != null && dLat != null && dLng != null) {
                resolved[del.id] = GoogleRoutesClient.fetchRoadRoute(
                    originLat = rLat,
                    originLng = rLng,
                    destLat = dLat,
                    destLng = dLng,
                    speedKmh = r.speedKmh,
                    city = DispatchGeoEngine.resolveCityForDelivery(del)
                )
            }
        }
        roadRoutesByDeliveryId = resolved
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp)
            .testTag("rider_tracking_list"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            PageHeader(
                title = "Rider Delivery Tracking",
                subtitle = "Real-time Google Maps fleet monitoring across Lagos & Abuja corridors",
                primaryActionLabel = if (riders.isNotEmpty() && dispatchableOrders.isNotEmpty()) "Dispatch Order" else "Add Rider",
                primaryActionIcon = if (riders.isNotEmpty() && dispatchableOrders.isNotEmpty()) Icons.Rounded.LocalShipping else Icons.Rounded.Add,
                onPrimaryAction = {
                    if (riders.isNotEmpty() && dispatchableOrders.isNotEmpty()) {
                        showDispatchDialog = true
                    } else {
                        showAddRiderDialog = true
                    }
                },
                secondaryActionLabel = if (riders.isNotEmpty() && dispatchableOrders.isNotEmpty()) "Add Rider" else "POD Ledger",
                onSecondaryAction = {
                    if (riders.isNotEmpty() && dispatchableOrders.isNotEmpty()) {
                        showAddRiderDialog = true
                    } else {
                        onOpenRiderLedger()
                    }
                },
                modifier = Modifier.testTag("rider_tracking_header")
            )
        }

        // Lagos / Abuja City Switcher
        item {
            SegmentedTabStrip(
                tabs = DispatchCityFilter.entries.map { it.shortLabel },
                selectedIndex = DispatchCityFilter.entries.indexOf(cityFilter),
                onSelect = { idx ->
                    cityFilter = DispatchCityFilter.entries[idx]
                    focusTrigger = 0
                },
                testTags = listOf("tracking_city_all", "tracking_city_lagos", "tracking_city_abuja")
            )
        }

        // Real-time Fleet Telemetry KPIs
        item {
            ResponsiveTwoColumnGrid(
                isExpanded = isExpanded,
                items = listOf(
                    { mod ->
                        KpiMetricCard(
                            label = "Active on Road",
                            value = summary.activeOnRoadCount.toString(),
                            hint = "${summary.totalRiders} riders in view",
                            icon = Icons.Rounded.DirectionsBike,
                            iconTint = StatusWarning,
                            iconContainer = StatusWarningContainer,
                            onClick = { statusFilter = RiderTrackingStatus.EN_ROUTE },
                            modifier = mod.testTag("tracking_kpi_active_road")
                        )
                    },
                    { mod ->
                        KpiMetricCard(
                            label = "In-Transit Orders",
                            value = summary.inTransitDeliveriesCount.toString(),
                            hint = "${summary.completedDeliveriesCount} delivered",
                            icon = Icons.Rounded.LocalShipping,
                            iconTint = tokens.primaryBrand,
                            iconContainer = tokens.accentSoft,
                            onClick = { statusFilter = null },
                            modifier = mod.testTag("tracking_kpi_in_transit")
                        )
                    },
                    { mod ->
                        KpiMetricCard(
                            label = "Avg Route ETA",
                            value = if (summary.avgEtaMinutes > 0) "${summary.avgEtaMinutes}m" else "--",
                            hint = "Based on GPS speed",
                            icon = Icons.Rounded.Schedule,
                            iconTint = StatusInfo,
                            iconContainer = StatusInfoContainer,
                            onClick = { },
                            modifier = mod.testTag("tracking_kpi_avg_eta")
                        )
                    },
                    { mod ->
                        KpiMetricCard(
                            label = "Lagos · Abuja",
                            value = "${summary.lagosRidersCount} · ${summary.abujaRidersCount}",
                            hint = "${summary.availableAtHubCount} hub-ready",
                            icon = Icons.Rounded.Map,
                            iconTint = StatusPurple,
                            iconContainer = StatusPurpleContainer,
                            onClick = {
                                cityFilter = when (cityFilter) {
                                    DispatchCityFilter.ALL -> DispatchCityFilter.LAGOS
                                    DispatchCityFilter.LAGOS -> DispatchCityFilter.ABUJA
                                    DispatchCityFilter.ABUJA -> DispatchCityFilter.ALL
                                }
                            },
                            modifier = mod.testTag("tracking_kpi_city_split")
                        )
                    }
                )
            )
        }

        // Google Maps Interactive Dispatch View
        item {
            RiderTrackingMapCard(
                businessName = business.name,
                currencySymbol = cur,
                cityFilter = cityFilter,
                riders = cityScopedRiders,
                activeDeliveries = activeDeliveries,
                selectedRiderId = selectedRiderId,
                focusTrigger = focusTrigger,
                waypoints = waypoints,
                selectedDeliveryId = selectedDeliveryId,
                roadRoutesByDeliveryId = roadRoutesByDeliveryId,
                onSelectRider = { r ->
                    selectedRiderId = r.id
                    focusTrigger++
                },
                onSelectDelivery = { del ->
                    selectedDeliveryId = del.id
                    if (del.riderId.isNotBlank()) selectedRiderId = del.riderId
                    focusTrigger++
                },
                onFocusCity = { targetCity ->
                    cityFilter = targetCity
                    focusTrigger = 0
                }
            )
        }

        // Selected Rider Telemetry Spotlight
        if (selectedRider != null) {
            item {
                val city = DispatchGeoEngine.resolveCityForRider(selectedRider)
                val lat = selectedRider.currentLat ?: DispatchGeoEngine.coordinatesForZoneOrCity(selectedRider.hubArea, city).first
                val lng = selectedRider.currentLng ?: DispatchGeoEngine.coordinatesForZoneOrCity(selectedRider.hubArea, city).second
                val (badgeBg, badgeFg) = trackingStatusColors(selectedRider.trackingStatusEnum())
                val activeRoadRoute = selectedRiderActiveDelivery?.let { roadRoutesByDeliveryId[it.id] }
                val distanceKm = activeRoadRoute?.distanceKm ?: selectedRiderActiveDelivery?.let { del ->
                    if (del.deliveryLat != null && del.deliveryLng != null) {
                        DispatchGeoEngine.haversineDistanceKm(lat, lng, del.deliveryLat, del.deliveryLng)
                    } else null
                }
                val liveEta = activeRoadRoute?.etaMinutes ?: distanceKm?.let {
                    DispatchGeoEngine.estimateEtaMinutes(it, selectedRider.speedKmh, city)
                } ?: selectedRiderActiveDelivery?.etaMinutes?.toInt()

                ReplyPilotCard(
                    accentStripColor = badgeFg,
                    modifier = Modifier.fillMaxWidth().testTag("selected_rider_spotlight")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Selected Rider · ${selectedRider.name}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$city · ${selectedRider.currentZone ?: selectedRider.hubArea ?: "Hub"} · ${selectedRider.vehicleType ?: "Bike"} ${selectedRider.vehiclePlate?.let { "($it)" } ?: ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        StatusPill(selectedRider.trackingStatusEnum().label, badgeBg, badgeFg)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "GPS: ${String.format(Locale.US, "%.4f, %.4f", lat, lng)} · ${selectedRider.speedKmh ?: 0} km/h · ${DispatchGeoEngine.formatLastPingAgo(selectedRider.lastPingMillis)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (selectedRiderActiveDelivery != null) {
                        val progressPct = DispatchGeoEngine.computeDeliveryProgressPercent(
                            selectedRiderActiveDelivery.statusEnum(),
                            distanceKm
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = tokens.cardBorder)
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = tokens.subtleSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("active_delivery_tracker_card")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Active Drop-off: ${selectedRiderActiveDelivery.orderNumber} · ${selectedRiderActiveDelivery.customerName}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusPill("$progressPct% Route", tokens.accentSoft, tokens.onAccentSoft)
                                }
                                LinearProgressIndicator(
                                    progress = { progressPct / 100f },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                                )
                                val delLedgerStatus = selectedRiderActiveDelivery.statusEnum()
                                val isDelDone = delLedgerStatus in setOf(
                                    RiderLedgerStatus.DELIVERED,
                                    RiderLedgerStatus.CASH_COLLECTED,
                                    RiderLedgerStatus.PARTIALLY_REMITTED,
                                    RiderLedgerStatus.FULLY_REMITTED
                                )
                                val riderTimelineSteps = remember {
                                    listOf(
                                        DeliveryTimelineStep("ASSIGNED", "Assigned"),
                                        DeliveryTimelineStep("EN_ROUTE", "En Route"),
                                        DeliveryTimelineStep("AT_DROPOFF", "At Drop-off"),
                                        DeliveryTimelineStep("DELIVERED", "Delivered")
                                    )
                                }
                                val riderActiveStepIdx = when {
                                    isDelDone -> 3
                                    delLedgerStatus == RiderLedgerStatus.DISPATCHED &&
                                        selectedRider.trackingStatusEnum() == RiderTrackingStatus.AT_DROPOFF -> 2
                                    delLedgerStatus == RiderLedgerStatus.DISPATCHED -> 1
                                    else -> 0
                                }
                                LiveDeliveryStepTimeline(
                                    steps = riderTimelineSteps,
                                    activeStepIndex = riderActiveStepIdx,
                                    isCompleted = isDelDone,
                                    modifier = Modifier.padding(top = 4.dp),
                                    timelineTag = "rider_delivery_timeline"
                                )
                                Text(
                                    text = "${selectedRiderActiveDelivery.deliveryAddress ?: selectedRiderActiveDelivery.deliveryZone ?: "Address on file"}" +
                                        (distanceKm?.let { " · ${String.format(Locale.US, "%.1f", it)} km remaining" } ?: "") +
                                        (liveEta?.let { " · ETA ${it}m" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.mutedText
                                )
                                if (activeRoadRoute != null) {
                                    Text(
                                        text = activeRoadRoute.statusNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (activeRoadRoute.isLiveRoadRoute) StatusSuccess else tokens.mutedText,
                                        modifier = Modifier.testTag("spotlight_road_route_status")
                                    )
                                }
                            }
                        }
                    }

                    if (!gpsStatusBanner.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(gpsStatusBanner!!, style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { gpsEditRider = selectedRider },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("spotlight_update_gps_button")
                        ) {
                            Icon(Icons.Rounded.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Update GPS / Status")
                        }
                        OutlinedButton(
                            onClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    captureDeviceGpsForRider(selectedRider)
                                } else {
                                    pendingGpsRider = selectedRider
                                    locationPermissionLauncher.launch(
                                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                                    )
                                }
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ping_device_gps_button")
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Use Device GPS")
                        }
                        if (selectedRiderActiveDelivery != null) {
                            OutlinedButton(
                                onClick = {
                                    onAdvanceRiderStep(selectedRiderActiveDelivery, selectedRider)
                                    focusTrigger++
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("advance_delivery_step_button")
                            ) {
                                Icon(Icons.Rounded.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Advance Route Step")
                            }
                            if (selectedRiderActiveDelivery.deliveryLat != null && selectedRiderActiveDelivery.deliveryLng != null) {
                                OutlinedButton(
                                    onClick = {
                                        val dirUrl = DispatchGeoEngine.buildGoogleMapsDirectionsUrl(
                                            lat,
                                            lng,
                                            selectedRiderActiveDelivery.deliveryLat,
                                            selectedRiderActiveDelivery.deliveryLng
                                        )
                                        SystemActions.openUrl(context, dirUrl)
                                    },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("open_google_maps_directions_button")
                                ) {
                                    Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Live Directions")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    onUpdateDeliveryTracking(
                                        selectedRiderActiveDelivery,
                                        RiderLedgerStatus.DELIVERED,
                                        "Delivered at ${selectedRiderActiveDelivery.deliveryZone ?: "drop-off"}",
                                        0L
                                    )
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("spotlight_mark_delivered_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mark Delivered")
                            }
                        }
                        val isSpotlightDispatchActive = selectedRider.name.isNotBlank() && (
                            selectedRiderActiveDelivery?.statusEnum() in setOf(
                                RiderLedgerStatus.ASSIGNED,
                                RiderLedgerStatus.DISPATCHED
                            ) ||
                                selectedRider.trackingStatusEnum() in setOf(
                                    RiderTrackingStatus.EN_ROUTE,
                                    RiderTrackingStatus.AT_DROPOFF
                                )
                            )
                        val spotlightTelUrl = SystemActions.buildTelUrl(selectedRider.phone)
                        if (isSpotlightDispatchActive && spotlightTelUrl != null) {
                            OutlinedButton(
                                onClick = { SystemActions.dialPhone(context, selectedRider.phone) },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("spotlight_call_rider_button")
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Call Dispatch Rider")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val msg = DispatchGeoEngine.buildWhatsAppRiderShareText(
                                    business.name,
                                    selectedRider,
                                    selectedRiderActiveDelivery
                                )
                                SystemActions.shareText(context, "Live Rider Tracking", msg)
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Pin")
                        }
                        OutlinedButton(
                            onClick = {
                                SystemActions.openUrl(context, DispatchGeoEngine.buildGoogleMapsPinUrl(lat, lng))
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Google Maps")
                        }
                    }
                }
            }
        }

        // Search & Filter Bar
        item {
            SectionHeader(
                title = "Dispatch Fleet (${filteredRiders.size})",
                subtitle = "Tap any rider to center the map and inspect live route telemetry",
                actionLabel = "POD Ledger",
                onAction = onOpenRiderLedger
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search rider, zone (Ikeja, Wuse II), or plate...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                modifier = Modifier.fillMaxWidth().testTag("tracking_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    label = { Text("All (${cityScopedRiders.size})") }
                )
                RiderTrackingStatus.entries.forEach { st ->
                    val count = cityScopedRiders.count { it.trackingStatusEnum() == st }
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        label = { Text("${st.label} ($count)") }
                    )
                }
            }
        }

        // Fleet Rider Cards
        if (filteredRiders.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.DirectionsBike,
                    title = "No riders in ${cityFilter.shortLabel}",
                    message = "Add dispatch riders in Lagos or Abuja to track GPS pins, speeds, and delivery ETAs in real time.",
                    actionLabel = "Add Rider",
                    onAction = { showAddRiderDialog = true }
                )
            }
        } else {
            items(filteredRiders, key = { it.id }) { rider ->
                val status = rider.trackingStatusEnum()
                val (bg, fg) = trackingStatusColors(status)
                val city = DispatchGeoEngine.resolveCityForRider(rider)
                val assignedDel = deliveries.firstOrNull { d ->
                    d.riderId == rider.id && d.statusEnum() in setOf(
                        RiderLedgerStatus.ASSIGNED,
                        RiderLedgerStatus.DISPATCHED
                    )
                }
                val isSelected = rider.id == selectedRiderId

                ReplyPilotCard(
                    accentStripColor = if (isSelected) tokens.primaryBrand else fg,
                    borderColor = if (isSelected) tokens.primaryBrand else tokens.cardBorder,
                    onClick = {
                        selectedRiderId = rider.id
                        focusTrigger++
                    },
                    modifier = Modifier.fillMaxWidth().testTag("tracking_rider_card_${rider.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${rider.name} · ${rider.riderCode}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$city · ${rider.currentZone ?: rider.hubArea ?: "Hub"} · ${rider.vehicleType ?: "Bike"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        StatusPill(status.label, bg, fg)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            label = "${rider.speedKmh ?: 0} km/h",
                            containerColor = tokens.subtleSurface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPill(
                            label = DispatchGeoEngine.formatLastPingAgo(rider.lastPingMillis),
                            containerColor = StatusInfoContainer,
                            contentColor = StatusInfo
                        )
                        if (assignedDel != null) {
                            StatusPill(
                                label = "${assignedDel.orderNumber} -> ${assignedDel.deliveryZone ?: "Drop-off"}",
                                containerColor = tokens.accentSoft,
                                contentColor = tokens.onAccentSoft
                            )
                        }
                        if (rider.outstandingBalanceKobo > 0L) {
                            StatusPill(
                                label = "POD ${CurrencyFormat.formatNaira(rider.outstandingBalanceKobo, cur)}",
                                containerColor = StatusWarningContainer,
                                contentColor = StatusWarning
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                selectedRiderId = rider.id
                                focusTrigger++
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Locate")
                        }
                        OutlinedButton(
                            onClick = { gpsEditRider = rider },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("rider_update_gps_${rider.id}")
                        ) {
                            Icon(Icons.Rounded.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Update GPS")
                        }
                    }
                }
            }
        }

        // Active Delivery Routes Queue
        if (activeDeliveries.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Active Delivery Routes (${activeDeliveries.size})",
                    subtitle = "Live order drop-off coordinates and arrival ETAs"
                )
            }
            items(activeDeliveries, key = { it.id }) { del ->
                val rider = riders.firstOrNull { it.id == del.riderId }
                val delCity = DispatchGeoEngine.resolveCityForDelivery(del)
                val distKm = if (rider?.currentLat != null && rider.currentLng != null && del.deliveryLat != null && del.deliveryLng != null) {
                    DispatchGeoEngine.haversineDistanceKm(rider.currentLat, rider.currentLng, del.deliveryLat, del.deliveryLng)
                } else null
                val eta = distKm?.let {
                    DispatchGeoEngine.estimateEtaMinutes(it, rider?.speedKmh, delCity)
                } ?: del.etaMinutes?.toInt()

                ReplyPilotCard(
                    accentStripColor = if (delCity == "Abuja FCT") StatusPurple else tokens.primaryBrand,
                    modifier = Modifier.fillMaxWidth().testTag("tracking_delivery_card_${del.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${del.orderNumber} · ${del.customerName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Rider: ${del.riderName} -> ${del.deliveryZone ?: delCity} ($delCity)",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        StatusPill(
                            label = if (eta != null) "ETA ${eta}m" else del.statusEnum().label,
                            containerColor = StatusWarningContainer,
                            contentColor = StatusWarning
                        )
                    }
                    if (!del.deliveryAddress.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = del.deliveryAddress + (distKm?.let { " · ${String.format(Locale.US, "%.1f", it)} km remaining" } ?: ""),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (rider != null) {
                                    selectedRiderId = rider.id
                                    focusTrigger++
                                }
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Route, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Focus Route")
                        }
                        Button(
                            onClick = {
                                onUpdateDeliveryTracking(
                                    del,
                                    RiderLedgerStatus.DELIVERED,
                                    "Confirmed delivery to ${del.customerName}",
                                    0L
                                )
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("delivery_mark_delivered_${del.id}")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Delivered")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showAddRiderDialog) {
        AddFleetRiderDialog(
            defaultCity = cityFilter.cityValue ?: business.state ?: "Lagos",
            onDismiss = { showAddRiderDialog = false },
            onSave = { name, phone, city, hub, vehicleType, plate, notes ->
                onAddRider(name, phone, city, hub, vehicleType, plate, notes)
                showAddRiderDialog = false
            }
        )
    }

    if (showDispatchDialog) {
        DispatchOrderTrackingDialog(
            orders = dispatchableOrders,
            riders = riders,
            currencySymbol = cur,
            onDismiss = { showDispatchDialog = false },
            onDispatch = { order, rider, city, zone ->
                onDispatchOrder(order, rider, city, zone)
                selectedRiderId = rider.id
                focusTrigger++
                showDispatchDialog = false
            }
        )
    }

    gpsEditRider?.let { target ->
        UpdateRiderLocationDialog(
            rider = target,
            onDismiss = { gpsEditRider = null },
            onConfirm = { city, zone, lat, lng, status, speed, plate ->
                onUpdateRiderTelemetry(target, city, zone, lat, lng, status, speed, plate)
                selectedRiderId = target.id
                focusTrigger++
                gpsEditRider = null
            }
        )
    }
}

private fun trackingStatusColors(status: RiderTrackingStatus) = when (status) {
    RiderTrackingStatus.AVAILABLE -> StatusSuccessContainer to StatusSuccess
    RiderTrackingStatus.EN_ROUTE -> StatusWarningContainer to StatusWarning
    RiderTrackingStatus.AT_DROPOFF -> StatusInfoContainer to StatusInfo
    RiderTrackingStatus.RETURNING -> StatusPurpleContainer to StatusPurple
    RiderTrackingStatus.OFF_DUTY -> StatusDangerContainer to StatusDanger
}
