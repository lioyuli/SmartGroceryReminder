package com.smartgrocery.reminder.data.models

import com.smartgrocery.reminder.data.database.ShopEntity

/**
 * The one thing the app needs from a shop-data provider: given a position,
 * return shops around it. Implementations can be swapped without touching the
 * repository, view model or UI — today [com.smartgrocery.reminder.location.shops.OverpassShopClient],
 * later a commercial provider or a self-hosted instance.
 */
interface ShopDiscoverySource {
    suspend fun findNearbyShops(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int = 4000
    ): Result<List<ShopEntity>>
}

/**
 * Why a discovery attempt failed, kept separate from GPS failures so the UI can
 * tell "you have no signal" apart from "the provider refused us".
 */
sealed class ShopDiscoveryException(message: String, cause: Throwable? = null) :
    Exception(message, cause) {

    /** The device could not reach the network at all. */
    class NoConnection(cause: Throwable? = null) :
        ShopDiscoveryException("No internet connection", cause)

    /** The provider answered with 429 (or similar) because we asked too often. */
    class RateLimited(val host: String, val statusCode: Int = 429) :
        ShopDiscoveryException("Rate limited by $host ($statusCode)")

    /** Reachable, but every endpoint failed with a server-side or malformed response. */
    class Unavailable(val detail: String) :
        ShopDiscoveryException("Shop service unavailable: $detail")
}
