package com.smartgrocery.reminder.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GroceryDao {

    // --- Grocery Lists ---
    @Query("SELECT * FROM grocery_lists ORDER BY createdAt ASC")
    fun observeAllLists(): Flow<List<GroceryListEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertList(list: GroceryListEntity): Long

    @Delete
    suspend fun deleteList(list: GroceryListEntity)

    @Query("SELECT COUNT(*) FROM grocery_lists")
    suspend fun getListCount(): Int

    // --- Grocery Items ---
    @Query("SELECT * FROM grocery_items WHERE listId = :listId ORDER BY isPurchased ASC, createdAt DESC")
    fun observeItemsForList(listId: Long): Flow<List<GroceryItemEntity>>

    @Query("SELECT * FROM grocery_items WHERE isPurchased = 0")
    fun observeAllUnpurchasedItems(): Flow<List<GroceryItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: GroceryItemEntity): Long

    @Update
    suspend fun updateItem(item: GroceryItemEntity)

    @Delete
    suspend fun deleteItem(item: GroceryItemEntity)

    @Query("DELETE FROM grocery_items WHERE listId = :listId AND isPurchased = 1")
    suspend fun clearPurchasedInList(listId: Long)

    // --- Shop Categories ---
    @Query("SELECT * FROM shop_categories ORDER BY isDefault DESC, name ASC")
    fun observeShopCategories(): Flow<List<ShopCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertShopCategory(category: ShopCategoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertShopCategories(categories: List<ShopCategoryEntity>)

    @Delete
    suspend fun deleteShopCategory(category: ShopCategoryEntity)

    // --- Default Item-to-Shop Matching Rules ---
    @Query("SELECT * FROM default_item_rules ORDER BY itemKeyword ASC")
    fun observeDefaultRules(): Flow<List<DefaultItemRuleEntity>>

    @Query("SELECT * FROM default_item_rules")
    suspend fun getAllDefaultRules(): List<DefaultItemRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDefaultRule(rule: DefaultItemRuleEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDefaultRules(rules: List<DefaultItemRuleEntity>)

    @Delete
    suspend fun deleteDefaultRule(rule: DefaultItemRuleEntity)
}
