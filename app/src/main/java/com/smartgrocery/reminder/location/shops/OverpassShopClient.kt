package com.smartgrocery.reminder.location.shops

import android.util.Log
import com.smartgrocery.reminder.data.database.ShopEntity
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
object OverpassShopClient {

    private const val TAG = "OverpassShopClient"

    private val OVERPASS_MIRRORS = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
        "https://maps.mail.ru/osm/tools/overpass/api/interpreter"
    )

    suspend fun fetchNearbyShops(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int = 2000
    ): Result<List<ShopEntity>> = withContext(Dispatchers.IO) {
        // Fast exact-tag Overpass query (avoids slow regex scans)
        val query = """
            [out:json][timeout:15];
            (
              node["shop"="supermarket"](around:$radiusMeters,$latitude,$longitude);
              way["shop"="supermarket"](around:$radiusMeters,$latitude,$longitude);
              node["shop"="convenience"](around:$radiusMeters,$latitude,$longitude);
              node["shop"="grocery"](around:$radiusMeters,$latitude,$longitude);
              node["shop"="greengrocer"](around:$radiusMeters,$latitude,$longitude);
              node["shop"="bakery"](around:$radiusMeters,$latitude,$longitude);
              node["shop"="hardware"](around:$radiusMeters,$latitude,$longitude);
              node["amenity"="pharmacy"](around:$radiusMeters,$latitude,$longitude);
              way["amenity"="pharmacy"](around:$radiusMeters,$latitude,$longitude);
            );
            out center 50;
        """.trimIndent()

        val errors = mutableListOf<String>()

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
                    setRequestProperty("User-Agent", "SmartGroceryReminderAndroid/1.0")
                }

                OutputStreamWriter(connection.outputStream).use { writer ->
                    writer.write("data=" + URLEncoder.encode(query, "UTF-8"))
                    writer.flush()
                }

                val responseCode = connection.responseCode
                if (responseCode !in 200..299) {
                    errors.add("$host: HTTP $responseCode")
                    continue
                }

                val body = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
                if (!body.trimStart().startsWith("{")) {
                    errors.add("$host: non-JSON response")
                    continue
                }

                val shops = parseOverpassShops(body)
                Log.d(TAG, "Overpass success from $host: ${shops.size} shops")
                return@withContext Result.success(shops)
            } catch (e: Exception) {
                errors.add("$host: ${e.javaClass.simpleName}")
            } finally {
                connection?.disconnect()
            }
        }

        // Fallback to Photon (OpenStreetMap POI search) if all Overpass mirrors are down
        val photonResult = fetchFromPhotonFallback(latitude, longitude)
        if (photonResult.isSuccess) {
            return@withContext photonResult
        }

        Result.failure(Exception(errors.joinToString(" | ")))
    }

    private fun fetchFromPhotonFallback(lat: Double, lon: Double): Result<List<ShopEntity>> {
        val queries = listOf(
            "supermarket" to listOf("Supermarket"),
            "pharmacy" to listOf("Pharmacy"),
            "bakery" to listOf("Bakery"),
            "convenience" to listOf("Convenience Store")
        )
        val collected = mutableListOf<ShopEntity>()

        for ((term, fallbackCats) in queries) {
            var connection: HttpURLConnection? = null
            try {
                val urlStr = "https://photon.komoot.io/api/?q=${URLEncoder.encode(term, "UTF-8")}&lat=$lat&lon=$lon&limit=10"
                connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 10000
                    setRequestProperty("User-Agent", "SmartGroceryReminderAndroid/1.0")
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

        return if (collected.isNotEmpty()) {
            Result.success(collected.distinctBy { it.id })
        } else {
            Result.failure(Exception("Photon fallback returned no results"))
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
