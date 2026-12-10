package com.example.app_tienda_conveniencia

import android.content.Context
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class GeoPoint(
    val lat: Double,
    val lng: Double
)

data class RouteResult(
    val points: List<GeoPoint>,
    val distanceKm: Double,
    val durationMin: Double
)

object AddressUtils {

    // Ubicación base de la sucursal: Zona Centro / Plaza de Armas, Tampico, Tamaulipas
    val STORE_LOCATION = GeoPoint(22.233100, -97.861100)

    private val COORD_REGEX = Regex("""\[(-?\d+(?:\.\d+)?),\s*(-?\d+(?:\.\d+)?)\]""")
    private val PAYMENT_REGEX = Regex("""\[Pago:\s*([^\]]+)\]""", RegexOption.IGNORE_CASE)
    private val GPS_REGEX = Regex("""^GPS:(-?\d+(?:\.\d+)?),(-?\d+(?:\.\d+)?)""")

    fun formatAddressWithCoords(address: String, lat: Double?, lng: Double?): String {
        return formatAddressFull(address, lat, lng, null)
    }

    fun formatAddressFull(
        address: String,
        lat: Double?,
        lng: Double?,
        metodoPago: String? = null
    ): String {
        val clean = stripCoords(address)
        val parts = mutableListOf(clean)
        if (lat != null && lng != null) {
            val latStr = String.format(Locale.US, "%.6f", lat)
            val lngStr = String.format(Locale.US, "%.6f", lng)
            parts.add("[$latStr,$lngStr]")
        }
        if (!metodoPago.isNullOrBlank()) {
            parts.add("[Pago: ${metodoPago.trim()}]")
        }
        return parts.filter { it.isNotBlank() }.joinToString(" ")
    }

    fun stripCoords(address: String?): String {
        if (address.isNullOrBlank()) return ""
        return address
            .replace(PAYMENT_REGEX, "")
            .replace(COORD_REGEX, "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
    }

    fun extractPaymentMethod(address: String?): String? {
        if (address.isNullOrBlank()) return null
        return PAYMENT_REGEX.find(address)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun extractCoords(address: String?): GeoPoint? {
        if (address.isNullOrBlank()) return null
        val gpsMatch = GPS_REGEX.find(address.trim())
        if (gpsMatch != null) {
            val lat = gpsMatch.groupValues[1].toDoubleOrNull()
            val lng = gpsMatch.groupValues[2].toDoubleOrNull()
            if (lat != null && lng != null) return GeoPoint(lat, lng)
        }
        val match = COORD_REGEX.find(address.trim()) ?: return null
        val lat = match.groupValues[1].toDoubleOrNull()
        val lng = match.groupValues[2].toDoubleOrNull()
        return if (lat != null && lng != null) GeoPoint(lat, lng) else null
    }

    fun encodeDriverGps(lat: Double, lng: Double): String {
        return String.format(Locale.US, "GPS:%.6f,%.6f", lat, lng)
    }

    fun getBranchOriginForDestination(dest: GeoPoint): GeoPoint {
        return if (haversineKm(STORE_LOCATION, dest) <= 35.0) {
            STORE_LOCATION
        } else {
            GeoPoint(dest.lat - 0.012, dest.lng - 0.010)
        }
    }

    suspend fun geocodeAddress(context: Context, rawAddress: String): GeoPoint? = withContext(Dispatchers.IO) {
        extractCoords(rawAddress)?.let { return@withContext it }
        val clean = stripCoords(rawAddress)
        if (clean.isBlank()) return@withContext null

        val lower = clean.lowercase(Locale.getDefault())
        val hasLocalContext = lower.contains("tampico") ||
            lower.contains("madero") ||
            lower.contains("altamira") ||
            lower.contains("tamaulipas")

        val queries = if (hasLocalContext) {
            listOf(clean, "$clean, México")
        } else {
            listOf("$clean, Tampico, Tamaulipas, México", "$clean, México", clean)
        }

        for (query in queries) {
            // Nivel 1: Photon API (Komoot) - sin parámetro lang=es para evitar HTTP 400
            geocodeWithPhoton(query)?.let { return@withContext it }

            // Nivel 2: Geocoder nativo de Android
            geocodeWithAndroid(context, query)?.let { return@withContext it }

            // Nivel 3: Nominatim
            geocodeWithNominatim(query)?.let { return@withContext it }
        }
        null
    }

    private fun geocodeWithPhoton(query: String): GeoPoint? {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = URL(
                String.format(
                    Locale.US,
                    "https://photon.komoot.io/api/?q=%s&lat=%.4f&lon=%.4f&limit=1",
                    encoded,
                    STORE_LOCATION.lat,
                    STORE_LOCATION.lng
                )
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "AppTiendaConveniencia/1.0 (Android; Tampico)")
                connectTimeout = 5000
                readTimeout = 5000
            }
            if (conn.responseCode == 200) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val features = JSONObject(body).optJSONArray("features")
                if (features != null && features.length() > 0) {
                    val coords = features.getJSONObject(0)
                        .getJSONObject("geometry")
                        .getJSONArray("coordinates")
                    val lng = coords.getDouble(0)
                    val lat = coords.getDouble(1)
                    return GeoPoint(lat, lng)
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun geocodeWithAndroid(context: Context, query: String): GeoPoint? {
        return try {
            @Suppress("DEPRECATION")
            val geocoder = Geocoder(context, Locale("es", "MX"))
            @Suppress("DEPRECATION")
            val localResults = geocoder.getFromLocationName(query, 1, 22.15, -97.98, 22.45, -97.75)
            if (!localResults.isNullOrEmpty()) {
                return GeoPoint(localResults[0].latitude, localResults[0].longitude)
            }
            @Suppress("DEPRECATION")
            val generalResults = geocoder.getFromLocationName(query, 1)
            if (!generalResults.isNullOrEmpty()) {
                return GeoPoint(generalResults[0].latitude, generalResults[0].longitude)
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun geocodeWithNominatim(query: String): GeoPoint? {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = URL("https://nominatim.openstreetmap.org/search?format=json&countrycodes=mx&limit=1&q=$encoded")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "AppTiendaConveniencia/1.0 (Android; Tampico)")
                connectTimeout = 5000
                readTimeout = 5000
            }
            if (conn.responseCode == 200) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONArray(body)
                if (arr.length() > 0) {
                    val obj = arr.getJSONObject(0)
                    return GeoPoint(obj.getString("lat").toDouble(), obj.getString("lon").toDouble())
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun reverseGeocode(context: Context, lat: Double, lng: Double): String = withContext(Dispatchers.IO) {
        // Nivel 1: Photon Reverse
        reverseWithPhoton(lat, lng)?.let { if (it.isNotBlank()) return@withContext it }

        // Nivel 2: Geocoder nativo Android
        try {
            @Suppress("DEPRECATION")
            val list = Geocoder(context, Locale("es", "MX")).getFromLocation(lat, lng, 1)
            if (!list.isNullOrEmpty()) {
                val line = list[0].getAddressLine(0)
                if (!line.isNullOrBlank()) return@withContext line
            }
        } catch (_: Exception) {
        }

        // Nivel 3: Nominatim Reverse
        try {
            val urlStr = String.format(
                Locale.US,
                "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=%.6f&lon=%.6f&accept-language=es",
                lat, lng
            )
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "AppTiendaConveniencia/1.0 (Android; Tampico)")
                connectTimeout = 5000
                readTimeout = 5000
            }
            if (conn.responseCode == 200) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val displayName = JSONObject(body).optString("display_name", "")
                if (displayName.isNotBlank()) return@withContext displayName
            }
        } catch (_: Exception) {
        }

        String.format(Locale.US, "Tampico, Tamps. (%.5f, %.5f)", lat, lng)
    }

    private fun reverseWithPhoton(lat: Double, lng: Double): String? {
        return try {
            val urlStr = String.format(
                Locale.US,
                "https://photon.komoot.io/reverse?lat=%.6f&lon=%.6f",
                lat, lng
            )
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "AppTiendaConveniencia/1.0 (Android; Tampico)")
                connectTimeout = 5000
                readTimeout = 5000
            }
            if (conn.responseCode == 200) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val features = JSONObject(body).optJSONArray("features")
                if (features != null && features.length() > 0) {
                    val props = features.getJSONObject(0).optJSONObject("properties") ?: return null
                    val street = props.optString("street", "").ifBlank { props.optString("name", "") }
                    val houseNumber = props.optString("housenumber", "")
                    val streetFull = listOf(street, houseNumber).filter { it.isNotBlank() }.joinToString(" ")
                    val district = props.optString("district", "").ifBlank { props.optString("locality", "") }
                    val city = props.optString("city", "")
                    val state = props.optString("state", "")
                    val postcode = props.optString("postcode", "")
                    val formatted = listOf(streetFull, district, city, state, postcode)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(", ")
                    if (formatted.isNotBlank()) return formatted
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchDrivingRoute(origin: GeoPoint, destination: GeoPoint): RouteResult = withContext(Dispatchers.IO) {
        val routeEndpoints = listOf(
            "https://routing.openstreetmap.de/routed-car/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson",
            "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson"
        )

        for (template in routeEndpoints) {
            try {
                val urlStr = String.format(
                    Locale.US,
                    template,
                    origin.lng, origin.lat, destination.lng, destination.lat
                )
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "AppTiendaConveniencia/1.0 (Android; Tampico)")
                    connectTimeout = 6000
                    readTimeout = 6000
                }
                if (conn.responseCode == 200) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val routes = json.optJSONArray("routes")
                    if (routes != null && routes.length() > 0) {
                        val route = routes.getJSONObject(0)
                        val distanceMeters = route.optDouble("distance", 0.0)
                        val durationSeconds = route.optDouble("duration", 0.0)
                        val coords = route.getJSONObject("geometry").getJSONArray("coordinates")
                        val points = ArrayList<GeoPoint>(coords.length())
                        for (i in 0 until coords.length()) {
                            val pt = coords.getJSONArray(i)
                            points.add(GeoPoint(pt.getDouble(1), pt.getDouble(0)))
                        }
                        if (points.isNotEmpty()) {
                            return@withContext RouteResult(
                                points = points,
                                distanceKm = distanceMeters / 1000.0,
                                durationMin = durationSeconds / 60.0
                            )
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        // Nivel 3: Interpolación suave si los servidores de rutas no responden
        val steps = 14
        val fallbackPoints = (0..steps).map { i ->
            val t = i.toDouble() / steps
            GeoPoint(
                origin.lat + (destination.lat - origin.lat) * t,
                origin.lng + (destination.lng - origin.lng) * t
            )
        }
        val distKm = haversineKm(origin, destination) * 1.25
        RouteResult(fallbackPoints, distKm, (distKm / 28.0) * 60.0)
    }

    fun haversineKm(a: GeoPoint, b: GeoPoint): Double {
        val r = 6371.0
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLon = Math.toRadians(b.lng - a.lng)
        val sinLat = Math.sin(dLat / 2)
        val sinLon = Math.sin(dLon / 2)
        val h = sinLat * sinLat + Math.cos(Math.toRadians(a.lat)) * Math.cos(Math.toRadians(b.lat)) * sinLon * sinLon
        return 2 * r * Math.asin(Math.sqrt(h))
    }
}
