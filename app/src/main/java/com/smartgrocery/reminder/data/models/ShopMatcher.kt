package com.smartgrocery.reminder.data.models

import com.smartgrocery.reminder.data.database.GroceryItemEntity

/**
 * Matches unpurchased grocery items against a shop's categories and name.
 * Used by both the Nearby Shops UI and the Geofence Notification system.
 */
object ShopMatcher {

    /**
     * Returns all unpurchased items that could likely be bought at the shop.
     *
     * An item matches when either:
     *  - one of its shop categories matches one of the shop's categories, or
     *  - the item names this exact shop (e.g. a custom shop the user picked).
     *
     * Set [includeMuted] to false for notifications: items the user marked
     * "Do not notify" are then skipped, while they still show as matches in the app.
     */
    fun matchItemsForShop(
        shopName: String,
        shopCategories: List<String>,
        unpurchasedItems: List<GroceryItemEntity>,
        includeMuted: Boolean = true
    ): List<GroceryItemEntity> {
        if (unpurchasedItems.isEmpty()) return emptyList()
        val normalizedShopCats = shopCategories.map { it.trim().lowercase() }.toSet()
        val normalizedShopName = normalize(shopName)

        return unpurchasedItems.filter { item ->
            if (!includeMuted && !item.notifyEnabled) return@filter false

            val matchesCategory = item.shopCategories.any { itemCat ->
                itemCat.trim().lowercase() in normalizedShopCats
            }
            val matchesName = normalizedShopName.isNotEmpty() &&
                item.shopNames.any { normalize(it) == normalizedShopName }

            matchesCategory || matchesName
        }
    }

    private fun normalize(value: String): String = value.trim().lowercase()

    /**
     * Maps OpenStreetMap tags (e.g., "supermarket", "pharmacy") to our app's Shop Categories.
     */
    fun mapOsmTagToCategories(shopTag: String?, amenityTag: String?): List<String> {
        val tag = (shopTag ?: amenityTag ?: "").lowercase().trim()
        return when (tag) {
            "supermarket", "department_store", "wholesale" -> listOf("Supermarket")
            "grocery", "general", "greengrocer" -> listOf("Grocery Store", "Fresh Market")
            "convenience", "kiosk" -> listOf("Convenience Store")
            "pharmacy", "chemist" -> listOf("Pharmacy")
            "bakery", "pastry" -> listOf("Bakery")
            "butcher", "seafood", "farm" -> listOf("Fresh Market")
            "hardware", "doityourself", "home_improvement" -> listOf("Hardware Store")
            else -> emptyList()
        }
    }
}
