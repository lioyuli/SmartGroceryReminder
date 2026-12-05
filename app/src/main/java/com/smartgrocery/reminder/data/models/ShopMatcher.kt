package com.smartgrocery.reminder.data.models

import com.smartgrocery.reminder.data.database.GroceryItemEntity

/**
 * Matches unpurchased grocery items against a shop's categories.
 * Used by both the Nearby Shops UI and the Geofence Notification system.
 */
object ShopMatcher {

    /**
     * Returns all unpurchased items that could likely be bought at a shop
     * with the given [shopCategories].
     */
    fun matchItemsForShop(
        shopCategories: List<String>,
        unpurchasedItems: List<GroceryItemEntity>
    ): List<GroceryItemEntity> {
        if (shopCategories.isEmpty() || unpurchasedItems.isEmpty()) return emptyList()
        val normalizedShopCats = shopCategories.map { it.trim().lowercase() }.toSet()
        return unpurchasedItems.filter { item ->
            item.shopCategories.any { itemCat ->
                itemCat.trim().lowercase() in normalizedShopCats
            }
        }
    }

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
