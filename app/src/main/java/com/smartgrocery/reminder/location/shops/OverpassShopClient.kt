package com.smartgrocery.reminder.location.shops

import android.location.Location
import android.util.Log
import com.smartgrocery.reminder.data.database.ShopEntity
import com.smartgrocery.reminder.data.models.ShopDiscoveryException
import com.smartgrocery.reminder.data.models.ShopDiscoverySource
import com.smartgrocery.reminder.data.models.ShopMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Fetches nearby shops from OpenStreetMap using fast indexed Overpass queries,
 * with automatic fallback to multiple mirrors and Photon OSM search if Overpass is busy.
 */
object OverpassShopClient : ShopDiscoverySource {

    private const val TAG = "OverpassShopClient"
    private const val MAX_NEARBY_DISTANCE_METERS = 10000f

    private val OVERPASS_MIRRORS = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
        "https://maps.mail.ru/osm/tools/overpass/api/interpreter"
    )

    /**
     * FOSSGIS/Overpass policy requires a descriptive, non-library User-Agent
     * that identifies the app; library defaults are blocked. Keep this in sync
     * with the contact URL published in the privacy policy.
     */
    private const val APP_USER_AGENT = "CartWayfinder/1.0 (Android; +https://github.com/elevateha360-ai/CartWayfinder)"
    private const val APP_HOME_URL = "https://github.com/elevateha360-ai/CartWayfinder"

    override suspend fun findNearbyShops(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int
    ): Result<List<ShopEntity>> = withContext(Dispatchers.IO) {
        // Fast exact-tag Overpass query (avoids slow regex scans)
        val query = """
            [out:json][timeout:15];
            (
              node["shop"="supermarket"](around:$radiusMeters,$latitude,$longitude);
              way["shop"="supermarket"](around:$radiusMeters,$latitude,$longitude);
              node["shop"="department_store"](around:$radiusMeters,$latitude,$longitude);
              way["shop"="department_store"](around:$radiusMeters,$latitude,$longitude);
              node["shop"="convenience"](around:$radiusMeters,$latitude,$longitude);
              way["shop"="convenience"](around:$radiusMeters,$latitude,$longitude);
              node["shop"="grocery"](around:$radiusMeters,$latitude,$longitude);
              node["shop"="greengrocer"](around:$radiusMeters,$latitude,$longitude);
              node["shop"="bakery"](around:$radiusMeters,$latitude,$longitude);
              node["shop"="hardware"](around:$radiusMeters,$latitude,$longitude);
              node["amenity"="pharmacy"](around:$radiusMeters,$latitude,$longitude);
              way["amenity"="pharmacy"](around:$radiusMeters,$latitude,$longitude);
            );
            out center 60;
        """.trimIndent()

        val errors = mutableListOf<String>()
        var rateLimitedHost: String? = null
        var sawNetworkFailure = false

        for (mirrorUrl in OVERPASS_MIRRORS) {
            val host = URL(mirrorUrl).host
            var connection: HttpURLConnection? = null
            try {
                val url = URL(mirrorUrl)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8000
                    readTimeout = 15000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                    setRequestProperty("User-Agent", APP_USER_AGENT)
                    setRequestProperty("Referer", APP_HOME_URL)
                }

                OutputStreamWriter(connection.outputStream).use { writer ->
                    writer.write("data=" + URLEncoder.encode(query, "UTF-8"))
                    writer.flush()
                }

                val responseCode = connection.responseCode
                if (responseCode !in 200..299) {
                    errors.add("$host: HTTP $responseCode")
                    Log.w(TAG, "Overpass $host answered HTTP $responseCode")
                    if (responseCode == 429 || responseCode == 503) {
                        rateLimitedHost = host
                    }
                    continue
                }

                val body = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
                if (!body.trimStart().startsWith("{")) {
                    errors.add("$host: non-JSON response")
                    Log.w(TAG, "Overpass $host returned a non-JSON body")
                    continue
                }

                val shops = filterWithinRadius(parseOverpassShops(body), latitude, longitude)
                Log.d(TAG, "Overpass success from $host: ${shops.size} shops")
                return@withContext Result.success(shops)
            } catch (e: Exception) {
                errors.add("$host: ${e.javaClass.simpleName}")
                if (e is java.io.IOException) sawNetworkFailure = true
                Log.w(TAG, "Overpass $host failed: ${e.javaClass.simpleName}", e)
            } finally {
                connection?.disconnect()
            }
        }

        // Fallback to Photon (OpenStreetMap POI search) if all Overpass mirrors are down
        val photonResult = fetchFromPhotonFallback(latitude, longitude)
        if (photonResult.isSuccess) {
            return@withContext photonResult
        }

        val detail = errors.joinToString(" | ")
        Result.failure(
            when {
                rateLimitedHost != null -> ShopDiscoveryException.RateLimited(rateLimitedHost!!)
                sawNetworkFailure -> ShopDiscoveryException.NoConnection()
                else -> ShopDiscoveryException.Unavailable(detail)
            }
        )
    }

    /**
     * Looks up a shop's real coordinates by name/address using Photon OSM search,
     * biased near the user's current location if available.
     */
    suspend fun searchShopCoordinates(
        query: String,
        biasLat: Double?,
        biasLon: Double?
    ): Pair<Double, Double>? = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext null
        var connection: HttpURLConnection? = null
        try {
            val biasParams = if (biasLat != null && biasLon != null) "&lat=$biasLat&lon=$biasLon" else ""
            val urlStr = "https://photon.komoot.io/api/?q=${URLEncoder.encode(query.trim(), "UTF-8")}$biasParams&limit=1"
            connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 10000
                setRequestProperty("User-Agent", APP_USER_AGENT)
            }
            if (connection.responseCode !in 200..299) return@withContext null
            val body = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
            val features = JSONObject(body).optJSONArray("features") ?: return@withContext null
            if (features.length() == 0) return@withContext null
            val coords = features.getJSONObject(0).optJSONObject("geometry")?.optJSONArray("coordinates")
                ?: return@withContext null
            val lon = coords.optDouble(0)
            val lat = coords.optDouble(1)
            lat to lon
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun fetchFromPhotonFallback(lat: Double, lon: Double): Result<List<ShopEntity>> {
        val queries = listOf(
            "supermarket" to listOf("Supermarket"),
            "grocery" to listOf("Grocery Store"),
            "pharmacy" to listOf("Pharmacy"),
            "bakery" to listOf("Bakery"),
            "convenience" to listOf("Convenience Store")
        )
        val collected = mutableListOf<ShopEntity>()

        for ((term, fallbackCats) in queries) {
            var connection: HttpURLConnection? = null
            try {
                val urlStr = "https://photon.komoot.io/api/?q=${URLEncoder.encode(term, "UTF-8")}&lat=$lat&lon=$lon&limit=25"
                connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 10000
                    setRequestProperty("User-Agent", APP_USER_AGENT)
                }
                if (connection.responseCode !in 200..299) continue
                val body = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
                val root = JSONObject(body)
                val features = root.optJSONArray("features") ?: continue
                for (i in 0 until features.length()) {
                    val feat = features.getJSONObject(i)
                    val coords = feat.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
                    val fLon = coords.optDouble(0)
                    val fLat = coords.optDouble(1)
                    val props = feat.optJSONObject("properties") ?: continue
                    val name = props.optString("name").trim()
                    if (name.isEmpty()) continue

                    val osmKey = props.optString("osm_key", "")
                    val osmValue = props.optString("osm_value", "")
                    val mapped = if (osmKey == "shop") {
                        ShopMatcher.mapOsmTagToCategories(osmValue, null)
                    } else if (osmKey == "amenity") {
                        ShopMatcher.mapOsmTagToCategories(null, osmValue)
                    } else {
                        emptyList()
                    }
                    val categories = mapped.ifEmpty { fallbackCats }
                    val street = props.optString("street", "")
                    val osmId = props.optLong("osm_id", (name + fLat).hashCode().toLong())

                    collected.add(
                        ShopEntity(
                            id = "osm_$osmId",
                            name = name,
                            latitude = fLat,
                            longitude = fLon,
                            shopCategories = categories,
                            address = street,
                            isFavourite = false,
                            isManual = false
                        )
                    )
                }
            } catch (_: Exception) {
                // Continue trying remaining terms
            } finally {
                connection?.disconnect()
            }
        }

        val nearbyOnly = filterWithinRadius(collected.distinctBy { it.id }, lat, lon)
        return if (nearbyOnly.isNotEmpty()) {
            Result.success(nearbyOnly)
        } else {
            Result.failure(Exception("No nearby shops found within 10 km"))
        }
    }

    private fun filterWithinRadius(
        shops: List<ShopEntity>,
        userLat: Double,
        userLon: Double
    ): List<ShopEntity> {
        val result = FloatArray(1)
        return shops.filter { shop ->
            Location.distanceBetween(userLat, userLon, shop.latitude, shop.longitude, result)
            result[0] <= MAX_NEARBY_DISTANCE_METERS
        }
    }

    private fun parseOverpassShops(body: String): List<ShopEntity> {
        val json = JSONObject(body)
        val elements = json.optJSONArray("elements") ?: return emptyList()

        val shops = mutableListOf<ShopEntity>()
        for (i in 0 until elements.length()) {
            val obj = elements.getJSONObject(i)
            val tags = obj.optJSONObject("tags") ?: continue
            val name = tags.optString("name").trim()
            if (name.isEmpty()) continue

            val center = obj.optJSONObject("center")
            val lat = if (obj.has("lat")) obj.getDouble("lat") else center?.optDouble("lat") ?: continue
            val lon = if (obj.has("lon")) obj.getDouble("lon") else center?.optDouble("lon") ?: continue

            val shopTag = tags.optString("shop", "")
            val amenityTag = tags.optString("amenity", "")
            val categories = ShopMatcher.mapOsmTagToCategories(shopTag, amenityTag)
            if (categories.isEmpty()) continue

            val street = tags.optString("addr:street", "")
            val house = tags.optString("addr:housenumber", "")
            val address = listOf(house, street).filter { it.isNotBlank() }.joinToString(" ")

            shops.add(
                ShopEntity(
                    id = "osm_${obj.optLong("id")}",
                    name = name,
                    latitude = lat,
                    longitude = lon,
                    shopCategories = categories,
                    address = address,
                    isFavourite = false,
                    isManual = false
                )
            )
        }
        return shops.distinctBy { it.id }
    }
}
