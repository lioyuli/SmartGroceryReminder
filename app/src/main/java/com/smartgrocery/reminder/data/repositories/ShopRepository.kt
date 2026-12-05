package com.smartgrocery.reminder.data.repositories

import android.location.Location
import com.smartgrocery.reminder.data.database.NotificationHistoryEntity
import com.smartgrocery.reminder.data.database.ShopDao
import com.smartgrocery.reminder.data.database.ShopEntity
import com.smartgrocery.reminder.data.models.ShopDiscoverySource
import com.smartgrocery.reminder.location.shops.OverpassShopClient
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ShopRepository(
    private val shopDao: ShopDao,
    private val prefs: AppPreferences,
    /** Swap this for a commercial provider or self-hosted instance without touching callers. */
    private val discovery: ShopDiscoverySource = OverpassShopClient
) {
    val allShops: Flow<List<ShopEntity>> = shopDao.observeAllShops()
    val recentHistory: Flow<List<NotificationHistoryEntity>> = shopDao.observeRecentHistory()

    suspend fun getAllShopsOnce(): List<ShopEntity> = shopDao.getAllShops()

    suspend fun getShopById(shopId: String): ShopEntity? = shopDao.getShopById(shopId)

    /**
     * Refreshes nearby OpenStreetMap shops if forced, or if the user moved > 2 km
     * or the cache is older than 24 hours. Preserves all Favourite & Manual shops.
     */
    suspend fun refreshNearbyShopsIfNeeded(
        latitude: Double,
        longitude: Double,
        forceRefresh: Boolean = false
    ): Result<Int> {
        val now = System.currentTimeMillis()
        val cacheAgeMs = now - prefs.lastRefreshTimeMillis
        val movedMeters = if (prefs.lastRefreshTimeMillis > 0L) {
            distanceMeters(prefs.lastRefreshLat, prefs.lastRefreshLng, latitude, longitude)
        } else {
            Float.MAX_VALUE
        }

        if (!forceRefresh && cacheAgeMs < CACHE_MAX_AGE_MS && movedMeters < MIN_MOVE_METERS) {
            return Result.success(0)
        }

        val result = discovery.findNearbyShops(latitude, longitude)
        return result.map { fetched ->
            val existingById = shopDao.getAllShops().associateBy { it.id }
            shopDao.clearNonFavouriteOsmShops()

            val merged = fetched.map { osmShop ->
                val existing = existingById[osmShop.id]
                if (existing != null) {
                    osmShop.copy(isFavourite = existing.isFavourite)
                } else {
                    osmShop
                }
            }
            shopDao.upsertShops(merged)
            prefs.lastRefreshLat = latitude
            prefs.lastRefreshLng = longitude
            prefs.lastRefreshTimeMillis = now
            merged.size
        }
    }

    suspend fun toggleFavourite(shop: ShopEntity) {
        shopDao.setFavourite(shop.id, !shop.isFavourite)
    }

    suspend fun saveManualShop(
        existingId: String?,
        name: String,
        latitude: Double,
        longitude: Double,
        categories: List<String>,
        address: String,
        isFavourite: Boolean
    ) {
        val shop = ShopEntity(
            id = existingId ?: "manual_${UUID.randomUUID()}",
            name = name.trim(),
            latitude = latitude,
            longitude = longitude,
            shopCategories = categories.ifEmpty { listOf("Supermarket") },
            address = address.trim(),
            isFavourite = isFavourite,
            isManual = true
        )
        shopDao.upsertShop(shop)
    }

    suspend fun deleteShop(shop: ShopEntity) {
        shopDao.deleteShop(shop)
    }

    suspend fun shouldNotifyForShop(shopId: String, cooldownHours: Int): Boolean {
        val last = shopDao.getLastNotificationForShop(shopId) ?: return true
        val elapsedMs = System.currentTimeMillis() - last.triggeredAt
        return elapsedMs >= cooldownHours * 60L * 60L * 1000L
    }

    suspend fun recordNotification(shopId: String, shopName: String, itemNames: List<String>) {
        shopDao.insertHistory(
            NotificationHistoryEntity(
                shopId = shopId,
                shopName = shopName,
                matchedItemNames = itemNames
            )
        )
    }

    suspend fun clearHistory() {
        shopDao.clearHistory()
    }

    companion object {
        /**
         * Two shops with the same name closer than this are treated as duplicate
         * map pins for the same place (collapsed into one card and one geofence).
         * Real branches are almost never this close, so they stay independent.
         */
        const val DUPLICATE_SHOP_RADIUS_METERS = 50f

        private const val CACHE_MAX_AGE_MS = 24L * 60L * 60L * 1000L
        private const val MIN_MOVE_METERS = 2000f

        fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
            val results = FloatArray(1)
            Location.distanceBetween(lat1, lon1, lat2, lon2, results)
            return results[0]
        }
    }
}
