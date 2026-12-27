package com.example.core

import com.example.data.model.DeliveryRecord
import com.example.data.model.Rider
import com.example.data.model.RiderLedgerStatus
import com.example.data.model.RiderTrackingStatus
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class DispatchCityFilter(
    val label: String,
    val shortLabel: String,
    val cityValue: String?,
    val centerLat: Double,
    val centerLng: Double,
    val defaultZoom: Float
) {
    ALL("All Cities (Lagos & Abuja)", "All Fleet", null, 7.8000, 5.3800, 6.2f),
    LAGOS("Lagos Metro", "Lagos", "Lagos", 6.5244, 3.3792, 11.3f),
    ABUJA("Abuja FCT", "Abuja FCT", "Abuja FCT", 9.0765, 7.4500, 11.7f)
}

data class DispatchHubZone(
    val id: String,
    val name: String,
    val city: String,
    val lat: Double,
    val lng: Double,
    val radiusMeters: Double = 3200.0,
    val isPrimaryHub: Boolean = false
)

data class FleetTelemetrySummary(
    val totalRiders: Int,
    val activeOnRoadCount: Int,
    val availableAtHubCount: Int,
    val lagosRidersCount: Int,
    val abujaRidersCount: Int,
    val inTransitDeliveriesCount: Int,
    val completedDeliveriesCount: Int,
    val avgEtaMinutes: Int,
    val cashHeldOnRoadKobo: Long
)

object DispatchGeoEngine {

    val lagosZones: List<DispatchHubZone> = listOf(
        DispatchHubZone("lag_ikeja", "Ikeja Mainland Hub", "Lagos", 6.6018, 3.3515, 3800.0, isPrimaryHub = true),
        DispatchHubZone("lag_vi", "Victoria Island Hub", "Lagos", 6.4281, 3.4219, 3200.0, isPrimaryHub = true),
        DispatchHubZone("lag_lekki1", "Lekki Phase 1", "Lagos", 6.4474, 3.4723, 2800.0),
        DispatchHubZone("lag_yaba", "Yaba / Sabo", "Lagos", 6.5095, 3.3711, 2500.0),
        DispatchHubZone("lag_surulere", "Surulere", "Lagos", 6.5059, 3.3509, 2500.0),
        DispatchHubZone("lag_ikoyi", "Ikoyi", "Lagos", 6.4549, 3.4346, 2200.0),
        DispatchHubZone("lag_ajah", "Ajah / Sangotedo", "Lagos", 6.4698, 3.5852, 3500.0),
        DispatchHubZone("lag_festac", "Festac / Apapa", "Lagos", 6.4694, 3.2856, 3000.0)
    )

    val abujaZones: List<DispatchHubZone> = listOf(
        DispatchHubZone("abj_wuse2", "Wuse II Hub", "Abuja FCT", 9.0765, 7.4760, 3500.0, isPrimaryHub = true),
        DispatchHubZone("abj_garki", "Garki Area 11 Hub", "Abuja FCT", 9.0338, 7.4951, 3200.0, isPrimaryHub = true),
        DispatchHubZone("abj_maitama", "Maitama District", "Abuja FCT", 9.0928, 7.4936, 2800.0),
        DispatchHubZone("abj_cbd", "Central Business District", "Abuja FCT", 9.0579, 7.4951, 2600.0),
        DispatchHubZone("abj_gwarinpa", "Gwarinpa Estate", "Abuja FCT", 9.1099, 7.4042, 3400.0),
        DispatchHubZone("abj_jabi", "Jabi / Utako", "Abuja FCT", 9.0643, 7.4240, 2800.0),
        DispatchHubZone("abj_asokoro", "Asokoro", "Abuja FCT", 9.0472, 7.5247, 2600.0),
        DispatchHubZone("abj_lugbe", "Lugbe Airport Corridor", "Abuja FCT", 8.9854, 7.3752, 3600.0)
    )

    val allZones: List<DispatchHubZone> = lagosZones + abujaZones

    val primaryHubZones: List<DispatchHubZone> = allZones.filter { it.isPrimaryHub }

    fun zonesForCity(cityFilter: DispatchCityFilter): List<DispatchHubZone> = when (cityFilter) {
        DispatchCityFilter.ALL -> allZones
        DispatchCityFilter.LAGOS -> lagosZones
        DispatchCityFilter.ABUJA -> abujaZones
    }

    fun zonesForCityName(city: String?): List<DispatchHubZone> {
        val norm = normalizeCityName(city)
        return if (norm == "Abuja FCT") abujaZones else lagosZones
    }

    fun normalizeCityName(raw: String?): String {
        val lower = raw.orEmpty().trim().lowercase()
        return when {
            lower.contains("abuja") || lower.contains("fct") || lower.contains("wuse") ||
                lower.contains("maitama") || lower.contains("garki") || lower.contains("gwarinpa") ||
                lower.contains("jabi") || lower.contains("asokoro") || lower.contains("lugbe") -> "Abuja FCT"
            else -> "Lagos"
        }
    }

    fun resolveCityForRider(rider: Rider): String {
        val explicit = rider.dispatchCity?.trim()?.takeIf { it.isNotBlank() }
        if (explicit != null) return normalizeCityName(explicit)
        val combinedText = listOfNotNull(rider.hubArea, rider.currentZone).joinToString(" ").lowercase()
        if (
            combinedText.contains("abuja") || combinedText.contains("fct") ||
            combinedText.contains("wuse") || combinedText.contains("maitama") ||
            combinedText.contains("garki") || combinedText.contains("gwarinpa") ||
            combinedText.contains("jabi") || combinedText.contains("asokoro")
        ) {
            return "Abuja FCT"
        }
        val lat = rider.currentLat
        if (lat != null && lat > 8.2) {
            return "Abuja FCT"
        }
        return "Lagos"
    }

    fun resolveCityForDelivery(delivery: DeliveryRecord): String {
        val explicit = delivery.deliveryCity?.trim()?.takeIf { it.isNotBlank() }
        if (explicit != null) return normalizeCityName(explicit)
        val combined = listOfNotNull(delivery.deliveryZone, delivery.deliveryAddress).joinToString(" ").lowercase()
        if (
            combined.contains("abuja") || combined.contains("fct") ||
            combined.contains("wuse") || combined.contains("maitama") ||
            combined.contains("garki") || combined.contains("gwarinpa") ||
            combined.contains("jabi") || combined.contains("asokoro")
        ) {
            return "Abuja FCT"
        }
        val lat = delivery.deliveryLat
        if (lat != null && lat > 8.2) {
            return "Abuja FCT"
        }
        return "Lagos"
    }

    fun coordinatesForZoneOrCity(zoneOrHub: String?, city: String?): Pair<Double, Double> {
        val query = zoneOrHub.orEmpty().trim().lowercase()
        val matched = allZones.firstOrNull { zone ->
            val zLower = zone.name.lowercase()
            query.isNotBlank() && (zLower.contains(query) || query.contains(zLower.substringBefore(" hub").substringBefore(" /")))
        }
        if (matched != null) return matched.lat to matched.lng
        return NigerianGeo.coordinatesForState(normalizeCityName(city))
    }

    fun resolveCoordinatesForAddress(address: String?, city: String?): Triple<Double, Double, String> {
        val lower = address.orEmpty().lowercase()
        val cityNormalized = if (
            lower.contains("abuja") || lower.contains("wuse") || lower.contains("maitama") ||
            lower.contains("garki") || lower.contains("gwarinpa") || lower.contains("jabi") ||
            lower.contains("asokoro") || lower.contains("lugbe")
        ) {
            "Abuja FCT"
        } else {
            normalizeCityName(city)
        }
        val pool = zonesForCityName(cityNormalized)
        val zone = pool.firstOrNull { candidate ->
            val keywords = candidate.name.lowercase()
                .replace(" hub", "")
                .replace(" estate", "")
                .replace(" district", "")
                .split("/", " ")
                .filter { it.length >= 4 }
            keywords.any { kw -> lower.contains(kw) }
        } ?: pool.first()
        return Triple(zone.lat, zone.lng, zone.name)
    }

    fun haversineDistanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2.0) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2.0)
        val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        return earthRadiusKm * c
    }

    fun estimateEtaMinutes(distanceKm: Double, speedKmh: Long?, city: String?): Int {
        if (distanceKm <= 0.15) return 2
        val effectiveSpeed = when {
            speedKmh != null && speedKmh >= 10L -> speedKmh.toDouble()
            normalizeCityName(city) == "Abuja FCT" -> 38.0
            else -> 26.0 // Lagos corridor average speed
        }
        val rawMinutes = (distanceKm / effectiveSpeed) * 60.0
        return rawMinutes.roundToInt().coerceIn(3, 180)
    }

    fun formatLastPingAgo(lastPingMillis: Long?, nowMillis: Long = System.currentTimeMillis()): String {
        val ping = lastPingMillis ?: return "Awaiting GPS ping"
        val diffSec = ((nowMillis - ping) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 60L -> "Live · just now"
            diffSec < 3600L -> "${diffSec / 60L}m ago"
            diffSec < 86_400L -> "${diffSec / 3600L}h ago"
            else -> "${diffSec / 86_400L}d ago"
        }
    }

    fun buildGoogleMapsPinUrl(lat: Double, lng: Double): String {
        return "https://maps.google.com/?q=${String.format(java.util.Locale.US, "%.5f,%.5f", lat, lng)}"
    }

    fun buildGoogleMapsDirectionsUrl(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double
    ): String {
        val origin = String.format(java.util.Locale.US, "%.5f,%.5f", originLat, originLng)
        val dest = String.format(java.util.Locale.US, "%.5f,%.5f", destLat, destLng)
        return "https://www.google.com/maps/dir/?api=1&origin=$origin&destination=$dest&travelmode=driving"
    }

    fun interpolateRouteCoordinates(
        fromLat: Double,
        fromLng: Double,
        toLat: Double,
        toLng: Double,
        fraction: Double
    ): Pair<Double, Double> {
        val f = fraction.coerceIn(0.0, 1.0)
        return (fromLat + (toLat - fromLat) * f) to (fromLng + (toLng - fromLng) * f)
    }

    fun computeDeliveryProgressPercent(
        status: RiderLedgerStatus,
        remainingKm: Double?
    ): Int = when (status) {
        RiderLedgerStatus.ASSIGNED -> 20
        RiderLedgerStatus.DISPATCHED -> when {
            remainingKm == null -> 55
            remainingKm <= 0.4 -> 92
            remainingKm <= 2.0 -> 78
            remainingKm <= 6.0 -> 60
            else -> 40
        }
        RiderLedgerStatus.DELIVERED,
        RiderLedgerStatus.CASH_COLLECTED,
        RiderLedgerStatus.PARTIALLY_REMITTED,
        RiderLedgerStatus.FULLY_REMITTED -> 100
    }

    fun buildWhatsAppRiderShareText(
        businessName: String,
        rider: Rider,
        delivery: DeliveryRecord?
    ): String {
        val lat = rider.currentLat ?: 6.5244
        val lng = rider.currentLng ?: 3.3792
        val mapUrl = buildGoogleMapsPinUrl(lat, lng)
        val zone = rider.currentZone ?: rider.hubArea ?: resolveCityForRider(rider)
        val orderPart = delivery?.let {
            "Order ${it.orderNumber} (${it.customerName}) -> ${it.deliveryAddress ?: it.deliveryZone ?: "Drop-off"}"
        } ?: "Dispatch status: ${rider.trackingStatusEnum().label}"
        return "$businessName Dispatch Update: Rider ${rider.name} (${rider.riderCode}, ${rider.phone}) is currently at $zone (${rider.trackingStatusEnum().label}). $orderPart. Live Google Maps Pin: $mapUrl"
    }

    fun computeFleetTelemetrySummary(
        riders: List<Rider>,
        deliveries: List<DeliveryRecord>,
        cityFilter: DispatchCityFilter = DispatchCityFilter.ALL
    ): FleetTelemetrySummary {
        val lagosRiders = riders.count { resolveCityForRider(it) == "Lagos" }
        val abujaRiders = riders.count { resolveCityForRider(it) == "Abuja FCT" }

        val scopedRiders = when (cityFilter) {
            DispatchCityFilter.ALL -> riders
            DispatchCityFilter.LAGOS -> riders.filter { resolveCityForRider(it) == "Lagos" }
            DispatchCityFilter.ABUJA -> riders.filter { resolveCityForRider(it) == "Abuja FCT" }
        }
        val scopedRiderIds = scopedRiders.map { it.id }.toSet()
        val scopedDeliveries = when (cityFilter) {
            DispatchCityFilter.ALL -> deliveries
            DispatchCityFilter.LAGOS -> deliveries.filter {
                resolveCityForDelivery(it) == "Lagos" || it.riderId in scopedRiderIds
            }
            DispatchCityFilter.ABUJA -> deliveries.filter {
                resolveCityForDelivery(it) == "Abuja FCT" || it.riderId in scopedRiderIds
            }
        }

        val activeOnRoad = scopedRiders.count { r ->
            r.active && r.trackingStatusEnum() in setOf(
                RiderTrackingStatus.EN_ROUTE,
                RiderTrackingStatus.AT_DROPOFF,
                RiderTrackingStatus.RETURNING
            )
        }
        val availableAtHub = scopedRiders.count { r ->
            r.active && r.trackingStatusEnum() == RiderTrackingStatus.AVAILABLE
        }
        val inTransitDeliveries = scopedDeliveries.filter { del ->
            del.statusEnum() == RiderLedgerStatus.ASSIGNED || del.statusEnum() == RiderLedgerStatus.DISPATCHED
        }
        val completedDeliveries = scopedDeliveries.count { del ->
            del.statusEnum() in setOf(
                RiderLedgerStatus.DELIVERED,
                RiderLedgerStatus.CASH_COLLECTED,
                RiderLedgerStatus.PARTIALLY_REMITTED,
                RiderLedgerStatus.FULLY_REMITTED
            )
        }

        val etaValues = inTransitDeliveries.mapNotNull { del ->
            val explicitEta = del.etaMinutes?.toInt()?.takeIf { it > 0 }
            if (explicitEta != null) {
                explicitEta
            } else {
                val rider = scopedRiders.firstOrNull { it.id == del.riderId }
                val rLat = rider?.currentLat
                val rLng = rider?.currentLng
                val dLat = del.deliveryLat
                val dLng = del.deliveryLng
                if (rLat != null && rLng != null && dLat != null && dLng != null) {
                    val dist = haversineDistanceKm(rLat, rLng, dLat, dLng)
                    estimateEtaMinutes(dist, rider.speedKmh, resolveCityForDelivery(del))
                } else null
            }
        }
        val avgEta = if (etaValues.isEmpty()) 0 else etaValues.average().roundToInt()

        return FleetTelemetrySummary(
            totalRiders = scopedRiders.size,
            activeOnRoadCount = activeOnRoad,
            availableAtHubCount = availableAtHub,
            lagosRidersCount = lagosRiders,
            abujaRidersCount = abujaRiders,
            inTransitDeliveriesCount = inTransitDeliveries.size,
            completedDeliveriesCount = completedDeliveries,
            avgEtaMinutes = avgEta,
            cashHeldOnRoadKobo = scopedRiders.sumOf { it.outstandingBalanceKobo }
        )
    }
}
