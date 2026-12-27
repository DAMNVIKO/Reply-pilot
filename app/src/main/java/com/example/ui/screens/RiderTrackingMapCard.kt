package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.core.DispatchCityFilter
import com.example.core.DispatchGeoEngine
import com.example.core.MapsRuntimeHelper
import com.example.core.RoadRouteResult
import kotlinx.coroutines.delay
import com.example.data.model.DeliveryRecord
import com.example.data.model.Rider
import com.example.data.model.RiderLedgerStatus
import com.example.data.model.RiderTrackingStatus
import com.example.data.sql.RiderGpsWaypointEntity
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusPurple
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import java.util.Locale

private enum class MapLayerOption(val label: String, val mapType: MapType) {
    STREET("Street", MapType.NORMAL),
    SATELLITE("Satellite", MapType.HYBRID),
    TERRAIN("Terrain", MapType.TERRAIN)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RiderTrackingMapCard(
    businessName: String,
    currencySymbol: String,
    cityFilter: DispatchCityFilter,
    riders: List<Rider>,
    activeDeliveries: List<DeliveryRecord>,
    selectedRiderId: String?,
    focusTrigger: Int,
    onSelectRider: (Rider) -> Unit,
    onFocusCity: (DispatchCityFilter) -> Unit,
    waypoints: List<RiderGpsWaypointEntity> = emptyList(),
    selectedDeliveryId: String? = null,
    roadRoutesByDeliveryId: Map<String, RoadRouteResult> = emptyMap(),
    onSelectDelivery: (DeliveryRecord) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    val mapsKeyConfigured = remember { MapsRuntimeHelper.isApiKeyConfigured() }
    val playServicesReady = remember(context) { MapsRuntimeHelper.isPlayServicesReady(context) }
    var authFallbackTriggered by remember(context) {
        mutableStateOf(MapsRuntimeHelper.isKeyMarkedAuthFailed(context))
    }
    var preferCoordinateRadar by remember { mutableStateOf(false) }
    var mapTilesLoaded by remember { mutableStateOf(false) }
    var layerOption by remember { mutableStateOf(MapLayerOption.STREET) }

    val canRenderGoogleMap = mapsKeyConfigured && playServicesReady && !authFallbackTriggered && !preferCoordinateRadar

    LaunchedEffect(canRenderGoogleMap) {
        if (canRenderGoogleMap && !mapTilesLoaded) {
            delay(5_000L)
            if (!mapTilesLoaded) {
                MapsRuntimeHelper.markKeyAuthFailed(context)
                authFallbackTriggered = true
            }
        }
    }

    val selectedRider = remember(riders, selectedRiderId) {
        riders.firstOrNull { it.id == selectedRiderId }
    }
    val selectedDelivery = remember(activeDeliveries, selectedDeliveryId) {
        activeDeliveries.firstOrNull { it.id == selectedDeliveryId }
    }
    val waypointsByRider = remember(waypoints) {
        waypoints.groupBy { it.riderId }
    }
    val mapHeight = 340.dp

    ReplyPilotCard(
        accentStripColor = tokens.primaryBrand,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = tokens.primaryBrand)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Live Google Maps Delivery & Rider Radar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${cityFilter.label} · ${riders.size} rider(s) · ${activeDeliveries.size} route(s) · ${waypoints.size} GPS breadcrumb(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText
                    )
                }
            }
            val liveRoadCount = roadRoutesByDeliveryId.values.count { it.isLiveRoadRoute }
            StatusPill(
                label = when {
                    !mapsKeyConfigured -> "Secrets Setup"
                    !playServicesReady -> "Radar Mode"
                    authFallbackTriggered -> "Key Auth Needed"
                    preferCoordinateRadar -> "Radar Mode"
                    liveRoadCount > 0 -> "Maps + Roads Live"
                    else -> "Maps Live"
                },
                containerColor = if (canRenderGoogleMap) StatusSuccessContainer else StatusWarningContainer,
                contentColor = if (canRenderGoogleMap) StatusSuccess else StatusWarning
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = { onFocusCity(DispatchCityFilter.LAGOS) },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("map_focus_lagos_button")
            ) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Fly to Lagos", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = { onFocusCity(DispatchCityFilter.ABUJA) },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("map_focus_abuja_button")
            ) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Fly to Abuja", style = MaterialTheme.typography.labelMedium)
            }
            if (mapsKeyConfigured && playServicesReady) {
                FilterChip(
                    selected = !preferCoordinateRadar && !authFallbackTriggered,
                    onClick = {
                        MapsRuntimeHelper.clearKeyAuthFailure(context)
                        authFallbackTriggered = false
                        preferCoordinateRadar = false
                        mapTilesLoaded = false
                    },
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("map_mode_google_chip"),
                    label = { Text("Google Maps", style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = preferCoordinateRadar || authFallbackTriggered,
                    onClick = { preferCoordinateRadar = true },
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("map_mode_radar_chip"),
                    label = { Text("Radar View", style = MaterialTheme.typography.labelSmall) }
                )
            }
            if (canRenderGoogleMap) {
                MapLayerOption.entries.forEach { layer ->
                    FilterChip(
                        selected = layerOption == layer,
                        onClick = { layerOption = layer },
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        leadingIcon = if (layerOption == layer) {
                            { Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        label = { Text(layer.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (canRenderGoogleMap) {
            val initialLatLng = selectedRider?.let {
                LatLng(it.currentLat ?: cityFilter.centerLat, it.currentLng ?: cityFilter.centerLng)
            } ?: selectedDelivery?.let { del ->
                if (del.deliveryLat != null && del.deliveryLng != null) {
                    LatLng(del.deliveryLat, del.deliveryLng)
                } else null
            } ?: LatLng(cityFilter.centerLat, cityFilter.centerLng)

            val cameraPositionState = rememberCameraPositionState {
                position = CameraPosition.fromLatLngZoom(initialLatLng, cityFilter.defaultZoom)
            }

            LaunchedEffect(cityFilter, focusTrigger, selectedDeliveryId) {
                val targetPos = when {
                    focusTrigger > 0 && selectedRider?.currentLat != null && selectedRider.currentLng != null &&
                        selectedDelivery?.deliveryLat != null && selectedDelivery.deliveryLng != null -> {
                        val midLat = (selectedRider.currentLat + selectedDelivery.deliveryLat) / 2.0
                        val midLng = (selectedRider.currentLng + selectedDelivery.deliveryLng) / 2.0
                        CameraPosition.fromLatLngZoom(LatLng(midLat, midLng), 12.6f)
                    }
                    focusTrigger > 0 && selectedRider?.currentLat != null && selectedRider.currentLng != null -> {
                        CameraPosition.fromLatLngZoom(
                            LatLng(selectedRider.currentLat, selectedRider.currentLng),
                            13.8f
                        )
                    }
                    else -> {
                        CameraPosition.fromLatLngZoom(
                            LatLng(cityFilter.centerLat, cityFilter.centerLng),
                            cityFilter.defaultZoom
                        )
                    }
                }
                cameraPositionState.animate(CameraUpdateFactory.newCameraPosition(targetPos))
            }

            GoogleMap(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(mapHeight)
                    .clip(RoundedCornerShape(20.dp))
                    .testTag("rider_tracking_google_map"),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(mapType = layerOption.mapType),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = true,
                    compassEnabled = true,
                    mapToolbarEnabled = true
                ),
                onMapLoaded = { mapTilesLoaded = true }
            ) {
                // Primary Dispatch Hub Geofence Circles (Lagos & Abuja)
                DispatchGeoEngine.primaryHubZones
                    .filter { zone ->
                        cityFilter.cityValue == null || zone.city == cityFilter.cityValue
                    }
                    .forEach { hub ->
                        val hubCenter = LatLng(hub.lat, hub.lng)
                        val isAbuja = hub.city == "Abuja FCT"
                        Circle(
                            center = hubCenter,
                            radius = hub.radiusMeters,
                            strokeColor = if (isAbuja) StatusPurple else tokens.primaryBrand,
                            fillColor = (if (isAbuja) StatusPurple else tokens.primaryBrand).copy(alpha = 0.08f),
                            strokeWidth = 3f
                        )
                        Marker(
                            state = MarkerState(position = hubCenter),
                            title = "$businessName · ${hub.name}",
                            snippet = "${hub.city} Dispatch Hub",
                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                        )
                    }

                // Rider Breadcrumb Trails recorded in local SQLite database
                waypointsByRider.forEach { (riderId, trail) ->
                    if (trail.size >= 2) {
                        val trailPoints = trail.map { LatLng(it.lat, it.lng) }
                        Polyline(
                            points = trailPoints,
                            color = if (riderId == selectedRiderId) Color(0xFF0D9488) else Color(0xFF0D9488).copy(alpha = 0.45f),
                            width = if (riderId == selectedRiderId) 8f else 5f
                        )
                    }
                }

                // Active Delivery Drop-off Pins, Destination Halos, and Live Route Polylines
                activeDeliveries.forEach { del ->
                    val dropLat = del.deliveryLat
                    val dropLng = del.deliveryLng
                    if (dropLat != null && dropLng != null) {
                        val dropPos = LatLng(dropLat, dropLng)
                        val isFocusedDelivery = del.id == selectedDeliveryId || del.riderId == selectedRiderId
                        Circle(
                            center = dropPos,
                            radius = if (isFocusedDelivery) 550.0 else 350.0,
                            strokeColor = StatusDanger,
                            fillColor = StatusDanger.copy(alpha = if (isFocusedDelivery) 0.14f else 0.06f),
                            strokeWidth = 2.5f
                        )
                        val liveRoute = roadRoutesByDeliveryId[del.id]
                        val etaText = liveRoute?.etaMinutes ?: (del.etaMinutes?.toInt() ?: 0)
                        val routeBadge = if (liveRoute?.isLiveRoadRoute == true) {
                            "${String.format(Locale.US, "%.1f", liveRoute.distanceKm)} km road · ETA ${etaText}m"
                        } else {
                            "ETA ${etaText}m"
                        }
                        key("drop_${del.id}_${dropLat}_${dropLng}") {
                            Marker(
                                state = MarkerState(position = dropPos),
                                title = "Delivery ${del.orderNumber} · ${del.customerName}",
                                snippet = "${del.deliveryZone ?: del.deliveryAddress ?: "Destination"} · $routeBadge · ${del.statusEnum().label}",
                                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ROSE),
                                onClick = {
                                    onSelectDelivery(del)
                                    false
                                }
                            )
                        }
                        val assignedRider = riders.firstOrNull { it.id == del.riderId }
                        val rLat = assignedRider?.currentLat
                        val rLng = assignedRider?.currentLng
                        if (rLat != null && rLng != null) {
                            val roadPoints = liveRoute?.takeIf { it.points.size >= 2 }?.points
                                ?.map { LatLng(it.lat, it.lng) }
                            val routePoints = roadPoints ?: buildList {
                                val riderTrail = waypointsByRider[assignedRider.id].orEmpty()
                                if (riderTrail.isNotEmpty()) {
                                    riderTrail.takeLast(5).forEach { add(LatLng(it.lat, it.lng)) }
                                }
                                add(LatLng(rLat, rLng))
                                add(dropPos)
                            }
                            Polyline(
                                points = routePoints,
                                color = if (isFocusedDelivery) StatusDanger else tokens.primaryBrand,
                                width = if (isFocusedDelivery) 11f else 6f
                            )
                        }
                    }
                }

                // Live Dispatch Rider Pins
                riders.forEach { rider ->
                    val city = DispatchGeoEngine.resolveCityForRider(rider)
                    val fallbackCoords = DispatchGeoEngine.coordinatesForZoneOrCity(rider.currentZone ?: rider.hubArea, city)
                    val rLat = rider.currentLat ?: fallbackCoords.first
                    val rLng = rider.currentLng ?: fallbackCoords.second
                    val status = rider.trackingStatusEnum()
                    val hue = when (status) {
                        RiderTrackingStatus.AVAILABLE -> BitmapDescriptorFactory.HUE_GREEN
                        RiderTrackingStatus.EN_ROUTE -> BitmapDescriptorFactory.HUE_ORANGE
                        RiderTrackingStatus.AT_DROPOFF -> BitmapDescriptorFactory.HUE_YELLOW
                        RiderTrackingStatus.RETURNING -> BitmapDescriptorFactory.HUE_VIOLET
                        RiderTrackingStatus.OFF_DUTY -> BitmapDescriptorFactory.HUE_RED
                    }
                    key("rider_${rider.id}_${rLat}_${rLng}_${rider.trackingStatus}") {
                        Marker(
                            state = MarkerState(position = LatLng(rLat, rLng)),
                            title = "${rider.name} (${rider.riderCode})",
                            snippet = "${status.label} · ${rider.currentZone ?: rider.hubArea ?: city} · ${rider.speedKmh ?: 0} km/h · Cash ${CurrencyFormat.formatNaira(rider.outstandingBalanceKobo, currencySymbol)}",
                            icon = BitmapDescriptorFactory.defaultMarker(hue),
                            onClick = {
                                onSelectRider(rider)
                                false
                            }
                        )
                    }
                }
            }
        } else {
            // Informative Canvas Radar fallback when MAPS_API_KEY is not configured in Secrets panel
            Surface(
                color = tokens.subtleSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rider_tracking_map_fallback")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Route, contentDescription = null, tint = tokens.primaryBrand)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    authFallbackTriggered -> "Google Maps Key Authorization Needed"
                                    !mapsKeyConfigured -> "Google Maps Key Required for Vector Map Tiles"
                                    !playServicesReady -> "Live Coordinate Radar (Play Services Unavailable)"
                                    else -> "Live Coordinate Radar Active"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    authFallbackTriggered -> "Enable \"Maps SDK for Android\" and \"Routes API\" on your MAPS_API_KEY in Google Cloud Console and allow package ${context.packageName} + SHA-1 fingerprint. Using live coordinate radar meanwhile."
                                    !mapsKeyConfigured -> "Add MAPS_API_KEY in the AI Studio Secrets panel for full street/satellite Google Maps tiles & road-snapped ETAs. Below is your live coordinate radar."
                                    else -> "Showing live rider GPS pins, hub geofences, and delivery routes on coordinate radar."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                    }
                    if (authFallbackTriggered && mapsKeyConfigured && playServicesReady) {
                        OutlinedButton(
                            onClick = {
                                MapsRuntimeHelper.clearKeyAuthFailure(context)
                                authFallbackTriggered = false
                                preferCoordinateRadar = false
                                mapTilesLoaded = false
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("map_retry_auth_button")
                        ) {
                            Text("Retry Google Maps", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    LiveCoordinateRadarCanvas(
                        cityFilter = cityFilter,
                        riders = riders,
                        activeDeliveries = activeDeliveries,
                        waypointsByRider = waypointsByRider,
                        selectedRiderId = selectedRiderId,
                        primaryColor = tokens.primaryBrand,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .testTag("rider_tracking_geo_canvas")
                    )

                    if (riders.isEmpty()) {
                        Text(
                            text = "No riders in ${cityFilter.shortLabel} yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    } else {
                        riders.take(4).forEach { r ->
                            val lat = r.currentLat ?: cityFilter.centerLat
                            val lng = r.currentLng ?: cityFilter.centerLng
                            val linkedDel = activeDeliveries.firstOrNull {
                                it.riderId == r.id && it.statusEnum() in setOf(
                                    RiderLedgerStatus.ASSIGNED,
                                    RiderLedgerStatus.DISPATCHED
                                )
                            }
                            Surface(
                                onClick = { onSelectRider(r) },
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${r.name} · ${DispatchGeoEngine.resolveCityForRider(r)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${r.currentZone ?: r.hubArea ?: "Hub"} (${String.format(Locale.US, "%.4f, %.4f", lat, lng)})${linkedDel?.let { " -> ${it.orderNumber} (${it.deliveryZone ?: "Drop-off"})" } ?: ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.mutedText
                                        )
                                    }
                                    StatusPill(
                                        label = r.trackingStatusEnum().label,
                                        containerColor = StatusInfoContainer,
                                        contentColor = StatusInfo
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LegendDot("Available", StatusSuccess)
            LegendDot("En Route", StatusWarning)
            LegendDot("At Drop-off", Color(0xFFEAB308))
            LegendDot("Returning", StatusPurple)
            LegendDot("Drop-off / Off-Duty", StatusDanger)
            LegendDot("Breadcrumb Trail", Color(0xFF0D9488))
            LegendDot("Hub", StatusInfo)
        }
    }
}

@Composable
private fun LiveCoordinateRadarCanvas(
    cityFilter: DispatchCityFilter,
    riders: List<Rider>,
    activeDeliveries: List<DeliveryRecord>,
    waypointsByRider: Map<String, List<RiderGpsWaypointEntity>>,
    selectedRiderId: String?,
    primaryColor: Color,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val bgColor = MaterialTheme.colorScheme.surface

    Canvas(modifier = modifier.background(bgColor)) {
        val hubs = DispatchGeoEngine.primaryHubZones.filter {
            cityFilter.cityValue == null || it.city == cityFilter.cityValue
        }

        val allLats = mutableListOf<Double>()
        val allLngs = mutableListOf<Double>()
        hubs.forEach { allLats.add(it.lat); allLngs.add(it.lng) }
        riders.forEach { r ->
            if (r.currentLat != null && r.currentLng != null) {
                allLats.add(r.currentLat)
                allLngs.add(r.currentLng)
            }
        }
        activeDeliveries.forEach { d ->
            if (d.deliveryLat != null && d.deliveryLng != null) {
                allLats.add(d.deliveryLat)
                allLngs.add(d.deliveryLng)
            }
        }
        if (allLats.isEmpty()) {
            allLats.add(cityFilter.centerLat)
            allLngs.add(cityFilter.centerLng)
        }

        val minLat = (allLats.minOrNull() ?: cityFilter.centerLat) - 0.03
        val maxLat = (allLats.maxOrNull() ?: cityFilter.centerLat) + 0.03
        val minLng = (allLngs.minOrNull() ?: cityFilter.centerLng) - 0.03
        val maxLng = (allLngs.maxOrNull() ?: cityFilter.centerLng) + 0.03
        val latSpan = (maxLat - minLat).coerceAtLeast(0.05)
        val lngSpan = (maxLng - minLng).coerceAtLeast(0.05)

        val pad = 28f
        val plotW = (size.width - pad * 2).coerceAtLeast(10f)
        val plotH = (size.height - pad * 2).coerceAtLeast(10f)

        fun project(lat: Double, lng: Double): Offset {
            val x = pad + (((lng - minLng) / lngSpan).toFloat().coerceIn(0f, 1f)) * plotW
            val y = pad + (1f - ((lat - minLat) / latSpan).toFloat().coerceIn(0f, 1f)) * plotH
            return Offset(x, y)
        }

        // Subtle geo grid
        for (i in 1..4) {
            val gx = size.width * (i / 5f)
            val gy = size.height * (i / 5f)
            drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
        }

        // Hub geofences
        hubs.forEach { hub ->
            val p = project(hub.lat, hub.lng)
            drawCircle(color = StatusInfo.copy(alpha = 0.14f), radius = 26f, center = p)
            drawCircle(color = StatusInfo, radius = 6f, center = p)
        }

        // SQLite breadcrumb trails
        waypointsByRider.forEach { (_, trail) ->
            for (idx in 0 until trail.size - 1) {
                val a = project(trail[idx].lat, trail[idx].lng)
                val b = project(trail[idx + 1].lat, trail[idx + 1].lng)
                drawLine(color = Color(0xFF0D9488), start = a, end = b, strokeWidth = 3f)
            }
        }

        // Delivery route lines & dropoff pins
        val dashed = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        activeDeliveries.forEach { del ->
            val dLat = del.deliveryLat
            val dLng = del.deliveryLng
            if (dLat != null && dLng != null) {
                val dropPt = project(dLat, dLng)
                val assigned = riders.firstOrNull { it.id == del.riderId }
                if (assigned?.currentLat != null && assigned.currentLng != null) {
                    val rPt = project(assigned.currentLat, assigned.currentLng)
                    drawLine(
                        color = if (assigned.id == selectedRiderId) StatusDanger else primaryColor,
                        start = rPt,
                        end = dropPt,
                        strokeWidth = 3.5f,
                        pathEffect = dashed
                    )
                }
                drawCircle(color = StatusDanger.copy(alpha = 0.18f), radius = 16f, center = dropPt)
                drawCircle(color = StatusDanger, radius = 6.5f, center = dropPt)
            }
        }

        // Rider pins
        riders.forEach { r ->
            val city = DispatchGeoEngine.resolveCityForRider(r)
            val fallback = DispatchGeoEngine.coordinatesForZoneOrCity(r.currentZone ?: r.hubArea, city)
            val p = project(r.currentLat ?: fallback.first, r.currentLng ?: fallback.second)
            val dotColor = when (r.trackingStatusEnum()) {
                RiderTrackingStatus.AVAILABLE -> StatusSuccess
                RiderTrackingStatus.EN_ROUTE -> StatusWarning
                RiderTrackingStatus.AT_DROPOFF -> Color(0xFFEAB308)
                RiderTrackingStatus.RETURNING -> StatusPurple
                RiderTrackingStatus.OFF_DUTY -> StatusDanger
            }
            if (r.id == selectedRiderId) {
                drawCircle(color = primaryColor, radius = 14f, center = p, style = Stroke(width = 3f))
            }
            drawCircle(color = dotColor, radius = 8f, center = p)
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalBrandTokens.current.mutedText
        )
    }
}
