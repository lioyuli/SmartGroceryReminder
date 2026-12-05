package com.smartgrocery.reminder.location.shops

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
 * Fetches nearby shops from OpenStreetMap using the free community Overpass API.
 * Results are cached locally in Room so we minimize requests and respect fair usage.
 */
object OverpassShopClient {

    private const val OVERPASS_URL = "https://overpass-api.de/api/interpreter"

    suspend fun fetchNearbyShops(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int = 4000
    ): Result<List<ShopEntity>> = withContext(Dispatchers.IO) {
        try {
            val query = """
                [out:json][timeout:15];
                (
                  node["shop"~"supermarket|convenience|grocery|greengrocer|bakery|hardware|doityourself|chemist|department_store|butcher|seafood"](around:$radiusMeters,$latitude,$longitude);
                  way["shop"~"supermarket|convenience|grocery|greengrocer|bakery|hardware|doityourself|chemist|department_store|butcher|seafood"](around:$radiusMeters,$latitude,$longitude);
                  node["amenity"="pharmacy"](around:$radiusMeters,$latitude,$longitude);
                  way["amenity"="pharmacy"](around:$radiusMeters,$latitude,$longitude);
                );
                out center 80;
            """.trimIndent()

            val url = URL(OVERPASS_URL)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12000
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
                return@withContext Result.failure(Exception("Overpass API returned HTTP $responseCode"))
            }

            val body = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
            val json = JSONObject(body)
            val elements = json.optJSONArray("elements") ?: return@withContext Result.success(emptyList())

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

            Result.success(shops.distinctBy { it.id })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
