package com.smartgrocery.reminder.data.repositories

import com.smartgrocery.reminder.data.database.DefaultItemRuleEntity
import com.smartgrocery.reminder.data.database.GroceryDao
import com.smartgrocery.reminder.data.database.GroceryItemEntity
import com.smartgrocery.reminder.data.database.GroceryListEntity
import com.smartgrocery.reminder.data.database.ShopCategoryEntity
import com.smartgrocery.reminder.data.models.DefaultShopData
import kotlinx.coroutines.flow.Flow

class GroceryRepository(private val dao: GroceryDao) {

    val allLists: Flow<List<GroceryListEntity>> = dao.observeAllLists()
    val allUnpurchasedItems: Flow<List<GroceryItemEntity>> = dao.observeAllUnpurchasedItems()
    val shopCategories: Flow<List<ShopCategoryEntity>> = dao.observeShopCategories()
    val defaultRules: Flow<List<DefaultItemRuleEntity>> = dao.observeDefaultRules()

    fun observeItems(listId: Long): Flow<List<GroceryItemEntity>> = dao.observeItemsForList(listId)

    /**
     * Seeds default shop categories, starter matching rules, and an initial list on first launch.
     */
    suspend fun ensureSeedData() {
        dao.insertShopCategories(
            DefaultShopData.DEFAULT_SHOP_CATEGORIES.map { ShopCategoryEntity(name = it, isDefault = true) }
        )
        dao.insertDefaultRules(
            DefaultShopData.STARTER_RULES.map {
                DefaultItemRuleEntity(
                    itemKeyword = it.keyword,
                    productCategory = it.productCategory,
                    shopCategories = it.shopCategories
                )
            }
        )
        if (dao.getListCount() == 0) {
            dao.insertList(GroceryListEntity(name = "Weekly Groceries"))
        }
    }

    suspend fun createList(name: String): Long = dao.insertList(GroceryListEntity(name = name.trim()))

    suspend fun deleteList(list: GroceryListEntity) = dao.deleteList(list)

    suspend fun saveItem(item: GroceryItemEntity) {
        if (item.id == 0L) {
            dao.insertItem(item)
        } else {
            dao.updateItem(item)
        }
    }

    suspend fun togglePurchased(item: GroceryItemEntity) {
        dao.updateItem(item.copy(isPurchased = !item.isPurchased))
    }

    suspend fun deleteItem(item: GroceryItemEntity) = dao.deleteItem(item)

    suspend fun clearPurchased(listId: Long) = dao.clearPurchasedInList(listId)

    suspend fun addCustomShopCategory(name: String) {
        val cleaned = name.trim()
        if (cleaned.isNotEmpty()) {
            dao.insertShopCategory(ShopCategoryEntity(name = cleaned, isDefault = false))
        }
    }

    suspend fun deleteShopCategory(category: ShopCategoryEntity) {
        if (!category.isDefault) {
            dao.deleteShopCategory(category)
        }
    }

    suspend fun saveDefaultRule(keyword: String, productCategory: String, shopCategories: List<String>) {
        val cleaned = keyword.trim().lowercase()
        if (cleaned.isNotEmpty() && shopCategories.isNotEmpty()) {
            dao.insertDefaultRule(
                DefaultItemRuleEntity(
                    itemKeyword = cleaned,
                    productCategory = productCategory,
                    shopCategories = shopCategories
                )
            )
        }
    }

    suspend fun deleteDefaultRule(rule: DefaultItemRuleEntity) {
        dao.deleteDefaultRule(rule)
    }

    /**
     * Suggests product category and shop categories based on the item's name.
     */
    suspend fun suggestCategoriesForName(itemName: String): Pair<String, List<String>>? {
        val lower = itemName.trim().lowercase()
        if (lower.isEmpty()) return null
        val rules = dao.getAllDefaultRules()
        val match = rules.firstOrNull { lower.contains(it.itemKeyword.lowercase()) }
        return match?.let { it.productCategory to it.shopCategories }
    }
}
