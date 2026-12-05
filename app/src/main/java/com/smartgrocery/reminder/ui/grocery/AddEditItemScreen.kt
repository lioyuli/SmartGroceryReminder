package com.smartgrocery.reminder.ui.grocery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smartgrocery.reminder.data.models.ProductCategories

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditItemScreen(
    viewModel: GroceryViewModel,
    onNavigateBack: () -> Unit
) {
    val editingItem by viewModel.editingItem.collectAsState()
    val availableShopCategories by viewModel.shopCategories.collectAsState()

    var name by remember(editingItem) { mutableStateOf(editingItem?.name ?: "") }
    var quantity by remember(editingItem) { mutableStateOf(editingItem?.quantity ?: "") }
    var notes by remember(editingItem) { mutableStateOf(editingItem?.notes ?: "") }
    var selectedProductCategory by remember(editingItem) {
        mutableStateOf(editingItem?.productCategory ?: "Food")
    }
    var selectedShopCategories by remember(editingItem) {
        mutableStateOf(editingItem?.shopCategories ?: listOf("Supermarket"))
    }
    var userManuallyEditedShopCats by remember(editingItem) {
        mutableStateOf(editingItem != null)
    }

    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }

    // Auto-suggest product & shop categories as user types a new item
    LaunchedEffect(name) {
        if (!userManuallyEditedShopCats && name.trim().length >= 2) {
            val suggestion = viewModel.suggestCategories(name)
            if (suggestion != null) {
                selectedProductCategory = suggestion.first
                selectedShopCategories = suggestion.second
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (editingItem == null) "Add Grocery Item" else "Edit Grocery Item")
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Item name * (e.g., Milk, Shampoo, Bread)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Quantity (optional)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional, e.g., Low fat)") },
                modifier = Modifier.fillMaxWidth()
            )

            // Product Category
            Text(
                text = "Product Category",
                style = MaterialTheme.typography.titleMedium
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ProductCategories.ALL.forEach { category ->
                    FilterChip(
                        selected = selectedProductCategory == category,
                        onClick = { selectedProductCategory = category },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            // Relevant Shop Categories (multi-select)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Where can you buy this? (Select all that apply)",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "When you pass any selected shop type, we'll remind you about this item.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableShopCategories.forEach { shopCat ->
                    val isSelected = selectedShopCategories.contains(shopCat.name)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            userManuallyEditedShopCats = true
                            selectedShopCategories = if (isSelected) {
                                (selectedShopCategories - shopCat.name).ifEmpty { listOf(shopCat.name) }
                            } else {
                                selectedShopCategories + shopCat.name
                            }
                        },
                        label = { Text(shopCat.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
                AssistChip(
                    onClick = { showAddCategoryDialog = true },
                    label = { Text("+ Custom Shop") }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    viewModel.saveItem(
                        id = editingItem?.id ?: 0L,
                        name = name,
                        quantity = quantity,
                        notes = notes,
                        productCategory = selectedProductCategory,
                        shopCategories = selectedShopCategories
                    )
                    onNavigateBack()
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(if (editingItem == null) "Save Item" else "Update Item")
            }
        }
    }

    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("Add Custom Shop Category") },
            text = {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = { Text("e.g., Pet Store, Organic Market") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleaned = newCategoryName.trim()
                        if (cleaned.isNotEmpty()) {
                            viewModel.addCustomShopCategory(cleaned)
                            userManuallyEditedShopCats = true
                            if (!selectedShopCategories.contains(cleaned)) {
                                selectedShopCategories = selectedShopCategories + cleaned
                            }
                        }
                        newCategoryName = ""
                        showAddCategoryDialog = false
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
