package com.smartgrocery.reminder.ui.grocery

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartgrocery.reminder.data.database.AppDatabase
import com.smartgrocery.reminder.data.database.DefaultItemRuleEntity
import com.smartgrocery.reminder.data.database.GroceryItemEntity
import com.smartgrocery.reminder.data.database.GroceryListEntity
import com.smartgrocery.reminder.data.database.ShopCategoryEntity
import com.smartgrocery.reminder.data.repositories.GroceryRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class GroceryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: GroceryRepository

    val allLists: StateFlow<List<GroceryListEntity>>
    val shopCategories: StateFlow<List<ShopCategoryEntity>>
    val allUnpurchasedItems: StateFlow<List<GroceryItemEntity>>
    val defaultRules: StateFlow<List<DefaultItemRuleEntity>>

    private val _selectedListId = MutableStateFlow<Long?>(null)
    val selectedListId: StateFlow<Long?> = _selectedListId.asStateFlow()

    val currentItems: StateFlow<List<GroceryItemEntity>>

    private val _editingItem = MutableStateFlow<GroceryItemEntity?>(null)
    val editingItem: StateFlow<GroceryItemEntity?> = _editingItem.asStateFlow()

    init {
        val dao = AppDatabase.getInstance(application).groceryDao()
        repository = GroceryRepository(dao)

        allLists = repository.allLists.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )
        shopCategories = repository.shopCategories.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )
        allUnpurchasedItems = repository.allUnpurchasedItems.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )
        defaultRules = repository.defaultRules.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        currentItems = _selectedListId.flatMapLatest { listId ->
            if (listId == null) flowOf(emptyList())
            else repository.observeItems(listId)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        viewModelScope.launch {
            repository.ensureSeedData()
        }

        // Automatically select the first list when lists load
        viewModelScope.launch {
            allLists.collect { lists ->
                if (lists.isNotEmpty() && (_selectedListId.value == null || lists.none { it.id == _selectedListId.value })) {
                    _selectedListId.value = lists.first().id
                }
            }
        }
    }

    fun selectList(listId: Long) {
        _selectedListId.value = listId
    }

    fun createList(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newId = repository.createList(name)
            _selectedListId.value = newId
        }
    }

    fun deleteList(list: GroceryListEntity) {
        viewModelScope.launch {
            repository.deleteList(list)
        }
    }

    fun startAddingItem() {
        _editingItem.value = null
    }

    fun startEditingItem(item: GroceryItemEntity) {
        _editingItem.value = item
    }

    fun saveItem(
        id: Long,
        name: String,
        quantity: String,
        notes: String,
        productCategory: String,
        shopCategories: List<String>,
        shopNames: List<String> = emptyList(),
        notifyEnabled: Boolean = true
    ) {
        val listId = _selectedListId.value ?: return
        if (name.isBlank()) return
        val existingPurchased = _editingItem.value?.isPurchased ?: false
        val existingCreatedAt = _editingItem.value?.createdAt ?: System.currentTimeMillis()
        viewModelScope.launch {
            repository.saveItem(
                GroceryItemEntity(
                    id = id,
                    listId = listId,
                    name = name.trim(),
                    quantity = quantity.trim(),
                    notes = notes.trim(),
                    productCategory = productCategory,
                    shopCategories = shopCategories.ifEmpty { listOf("Supermarket") },
                    shopNames = shopNames.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
                    notifyEnabled = notifyEnabled,
                    isPurchased = existingPurchased,
                    createdAt = existingCreatedAt
                )
            )
            _editingItem.value = null
        }
    }

    fun togglePurchased(item: GroceryItemEntity) {
        viewModelScope.launch {
            repository.togglePurchased(item)
        }
    }

    fun deleteItem(item: GroceryItemEntity) {
        viewModelScope.launch {
            repository.deleteItem(item)
        }
    }

    fun clearPurchased() {
        val listId = _selectedListId.value ?: return
        viewModelScope.launch {
            repository.clearPurchased(listId)
        }
    }

    fun addCustomShopCategory(name: String) {
        viewModelScope.launch {
            repository.addCustomShopCategory(name)
        }
    }

    fun deleteShopCategory(category: ShopCategoryEntity) {
        viewModelScope.launch {
            repository.deleteShopCategory(category)
        }
    }

    fun saveDefaultRule(keyword: String, productCategory: String, shopCategories: List<String>) {
        viewModelScope.launch {
            repository.saveDefaultRule(keyword, productCategory, shopCategories)
        }
    }

    fun deleteDefaultRule(rule: DefaultItemRuleEntity) {
        viewModelScope.launch {
            repository.deleteDefaultRule(rule)
        }
    }

    suspend fun suggestCategories(itemName: String): Pair<String, List<String>>? {
        return repository.suggestCategoriesForName(itemName)
    }
}
