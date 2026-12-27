package com.example.core

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class RoadRoutePoint(
    val lat: Double,
    val lng: Double
)

data class RoadRouteResult(
    val points: List<RoadRoutePoint>,
    val distanceMeters: Long,
    val durationSeconds: Long,
    val isLiveRoadRoute: Boolean,
    val statusNote: String
) {
    val distanceKm: Double
        get() = distanceMeters.coerceAtLeast(0L) / 1000.0

    val etaMinutes: Int
        get() = if (durationSeconds <= 0L) 2 else (durationSeconds / 60.0).roundToInt().coerceIn(2, 240)
}

object GoogleRoutesClient {
    private const val ROUTES_ENDPOINT = "https://routes.googleapis.com/directions/v2:computeRoutes"
    private const val FIELD_MASK = "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline"
    private const val CACHE_TTL_MS = 5 * 60 * 1000L
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private data class CachedRoute(
        val fetchedAtMillis: Long,
        val result: RoadRouteResult
    )

    private val routeCache = ConcurrentHashMap<String, CachedRoute>()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Standard Google Encoded Polyline Algorithm Format decoder (pure JVM-safe).
     */
    fun decodeEncodedPolyline(encoded: String): List<RoadRoutePoint> {
        if (encoded.isBlank()) return emptyList()
        val poly = mutableListOf<RoadRoutePoint>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                if (index >= len) return poly
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLat = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lat += dLat

            shift = 0
            result = 0
            do {
                if (index >= len) return poly
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLng = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lng += dLng

            poly.add(RoadRoutePoint(lat / 1E5, lng / 1E5))
        }
        return poly
    }

    fun parseDurationSeconds(rawDuration: String?): Long {
        if (rawDuration.isNullOrBlank()) return 0L
        val cleaned = rawDuration.trim().removeSuffix("s").trim()
        return cleaned.toDoubleOrNull()?.roundToInt()?.toLong()?.coerceAtLeast(0L) ?: 0L
    }

    fun buildComputeRoutesRequestJson(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double
    ): String {
        return JSONObject()
            .put(
                "origin",
                JSONObject().put(
                    "location",
                    JSONObject().put(
                        "latLng",
                        JSONObject().put("latitude", originLat).put("longitude", originLng)
                    )
                )
            )
            .put(
                "destination",
                JSONObject().put(
                    "location",
                    JSONObject().put(
                        "latLng",
                        JSONObject().put("latitude", destLat).put("longitude", destLng)
                    )
                )
            )
            .put("travelMode", "DRIVE")
            .put("routingPreference", "TRAFFIC_AWARE")
            .put("computeAlternativeRoutes", false)
            .put("languageCode", "en-US")
            .put("units", "METRIC")
            .toString()
    }

    fun parseComputeRoutesResponse(rawJson: String): RoadRouteResult? {
        return runCatching {
            val root = JSONObject(rawJson)
            val routes: JSONArray = root.optJSONArray("routes") ?: return null
            if (routes.length() == 0) return null
            val first = routes.getJSONObject(0)
            val distanceMeters = first.optLong("distanceMeters", -1L).coerceAtLeast(0L)
            val durationSeconds = parseDurationSeconds(first.optString("duration", ""))
            val encoded = first.optJSONObject("polyline")?.optString("encodedPolyline").orEmpty()
            val decoded = decodeEncodedPolyline(encoded)
            if (decoded.isEmpty() && distanceMeters <= 0L) return null
            RoadRouteResult(
                points = decoded,
                distanceMeters = distanceMeters,
                durationSeconds = durationSeconds,
                isLiveRoadRoute = true,
                statusNote = "Google Road Route · traffic-aware"
            )
        }.getOrNull()
    }

    fun buildFallbackRoute(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double,
        speedKmh: Long?,
        city: String?,
        reason: String
    ): RoadRouteResult {
        val distKm = DispatchGeoEngine.haversineDistanceKm(originLat, originLng, destLat, destLng)
        val etaMin = DispatchGeoEngine.estimateEtaMinutes(distKm, speedKmh, city)
        return RoadRouteResult(
            points = listOf(RoadRoutePoint(originLat, originLng), RoadRoutePoint(destLat, destLng)),
            distanceMeters = (distKm * 1000.0).roundToInt().toLong().coerceAtLeast(50L),
            durationSeconds = (etaMin * 60L).coerceAtLeast(60L),
            isLiveRoadRoute = false,
            statusNote = reason
        )
    }

    private fun cacheKey(oLat: Double, oLng: Double, dLat: Double, dLng: Double): String {
        fun q(v: Double) = (v * 1000.0).roundToInt()
        return "${q(oLat)},${q(oLng)}->${q(dLat)},${q(dLng)}"
    }

    fun clearCache() {
        routeCache.clear()
    }

    suspend fun fetchRoadRoute(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double,
        speedKmh: Long? = null,
        city: String? = null
    ): RoadRouteResult = withContext(Dispatchers.IO) {
        val key = cacheKey(originLat, originLng, destLat, destLng)
        val now = System.currentTimeMillis()
        routeCache[key]?.let { cached ->
            if ((now - cached.fetchedAtMillis) < CACHE_TTL_MS) {
                return@withContext cached.result
            }
        }

        if (!MapsRuntimeHelper.isApiKeyConfigured()) {
            return@withContext buildFallbackRoute(
                originLat, originLng, destLat, destLng, speedKmh, city,
                "GPS estimate (configure MAPS_API_KEY in Secrets for road polylines)"
            )
        }

        val apiKey = BuildConfig.MAPS_API_KEY.trim()
        val payload = buildComputeRoutesRequestJson(originLat, originLng, destLat, destLng)
        val request = Request.Builder()
            .url(ROUTES_ENDPOINT)
            .addHeader("Content-Type", "application/json")
            .addHeader("X-Goog-Api-Key", apiKey)
            .addHeader("X-Goog-FieldMask", FIELD_MASK)
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val result = runCatching {
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    parseComputeRoutesResponse(body)
                        ?: buildFallbackRoute(
                            originLat, originLng, destLat, destLng, speedKmh, city,
                            "GPS estimate (no road route returned)"
                        )
                } else {
                    val errMsg = runCatching {
                        JSONObject(body).optJSONObject("error")?.optString("message")
                    }.getOrNull()?.takeIf { it.isNotBlank() }
                    val note = if (response.code == 403 || response.code == 401) {
                        "GPS estimate (enable Routes API on MAPS_API_KEY)"
                    } else {
                        "GPS estimate (${errMsg ?: "Routes HTTP ${response.code}"})"
                    }
                    buildFallbackRoute(originLat, originLng, destLat, destLng, speedKmh, city, note)
                }
            }
        }.getOrElse {
            buildFallbackRoute(
                originLat, originLng, destLat, destLng, speedKmh, city,
                "GPS estimate (offline fallback)"
            )
        }

        if (result.isLiveRoadRoute) {
            routeCache[key] = CachedRoute(now, result)
        }
        result
    }
}
