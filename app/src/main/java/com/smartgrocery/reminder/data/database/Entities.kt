package com.smartgrocery.reminder.data.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "grocery_lists")
data class GroceryListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "grocery_items",
    foreignKeys = [
        ForeignKey(
            entity = GroceryListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("listId")]
)
data class GroceryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listId: Long,
    val name: String,
    val quantity: String = "",
    val notes: String = "",
    val productCategory: String = "Food",
    val shopCategories: List<String> = listOf("Supermarket"),
    /** Exact shop names (e.g. custom shops) the user wants to be reminded at. */
    val shopNames: List<String> = emptyList(),
    /** When false the item is never included in a shop reminder, but still shows as a match in the app. */
    val notifyEnabled: Boolean = true,
    val isPurchased: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "shop_categories")
data class ShopCategoryEntity(
    @PrimaryKey val name: String,
    val isDefault: Boolean = true
)

@Entity(tableName = "default_item_rules")
data class DefaultItemRuleEntity(
    @PrimaryKey val itemKeyword: String,
    val productCategory: String,
    val shopCategories: List<String>
)

@Entity(tableName = "shops")
data class ShopEntity(
    @PrimaryKey val id: String, // e.g. "osm_12345" or "manual_<uuid>"
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val shopCategories: List<String>,
    val address: String = "",
    val isFavourite: Boolean = false,
    val isManual: Boolean = false,
    val lastUpdatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notification_history")
data class NotificationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val shopId: String,
    val shopName: String,
    val matchedItemNames: List<String>,
    val triggeredAt: Long = System.currentTimeMillis()
)
