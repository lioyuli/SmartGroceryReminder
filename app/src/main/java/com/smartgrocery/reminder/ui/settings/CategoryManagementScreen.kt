package com.smartgrocery.reminder.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smartgrocery.reminder.data.models.ProductCategories
import com.smartgrocery.reminder.data.models.ShopMatcher
import com.smartgrocery.reminder.ui.grocery.GroceryViewModel
import com.smartgrocery.reminder.ui.theme.headingColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoryManagementScreen(
    viewModel: GroceryViewModel,
    onNavigateBack: () -> Unit
) {
    val shopCategories by viewModel.shopCategories.collectAsState()
    val defaultRules by viewModel.defaultRules.collectAsState()
    val unpurchasedItems by viewModel.allUnpurchasedItems.collectAsState()

    var selectedTestShopCategory by remember { mutableStateOf("Pharmacy") }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }

    var showAddRuleDialog by remember { mutableStateOf(false) }
    var ruleKeyword by remember { mutableStateOf("") }
    var ruleProductCategory by remember { mutableStateOf("Food") }
    var ruleShopCategories by remember { mutableStateOf(listOf("Supermarket")) }

    val matchedTestItems = remember(selectedTestShopCategory, unpurchasedItems) {
        ShopMatcher.matchItemsForShop(
            shopName = "",
            shopCategories = listOf(selectedTestShopCategory),
            unpurchasedItems = unpurchasedItems
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Categories & Smart Matching") },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            // 1. Interactive Shop Matching Tester
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Test Smart Matching",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Tap a shop type below to preview which items on your current lists would trigger a reminder:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            shopCategories.forEach { cat ->
                                FilterChip(
                                    selected = selectedTestShopCategory == cat.name,
                                    onClick = { selectedTestShopCategory = cat.name },
                                    label = { Text(cat.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "If you approach a $selectedTestShopCategory:",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.headingColor
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                if (matchedTestItems.isEmpty()) {
                                    Text(
                                        text = "No unpurchased items on your lists match $selectedTestShopCategory right now.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    matchedTestItems.forEach { item ->
                                        val qty = if (item.quantity.isNotBlank()) " (${item.quantity})" else ""
                                        Text(
                                            text = "• ${item.name}$qty",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Shop Categories Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Shop Categories",
                        style = MaterialTheme.typography.titleLarge
                    )
                    AssistChip(
                        onClick = { showAddCategoryDialog = true },
                        leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                        label = { Text("Add Category") }
                    )
                }
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    shopCategories.forEach { cat ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 12.dp, end = if (cat.isDefault) 12.dp else 4.dp, top = 6.dp, bottom = 6.dp)
                            ) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (!cat.isDefault) {
                                    IconButton(
                                        onClick = { viewModel.deleteShopCategory(cat) },
                                        modifier = Modifier.padding(start = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete category",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Default Item-to-Shop Rules
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Smart Auto-Suggest Rules",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Used to pre-select shop types when you add items.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AssistChip(
                        onClick = {
                            ruleKeyword = ""
                            ruleProductCategory = "Food"
                            ruleShopCategories = listOf("Supermarket")
                            showAddRuleDialog = true
                        },
                        leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                        label = { Text("Add Rule") }
                    )
                }
            }

            items(defaultRules, key = { it.itemKeyword }) { rule ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rule.itemKeyword.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${rule.productCategory} → ${rule.shopCategories.joinToString(", ")}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.deleteDefaultRule(rule) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete rule",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("New Shop Category") },
            text = {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = { Text("e.g., Pet Store, Electronics") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.addCustomShopCategory(newCategoryName)
                        newCategoryName = ""
                        showAddCategoryDialog = false
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddRuleDialog) {
        AlertDialog(
            onDismissRequest = { showAddRuleDialog = false },
            title = { Text("Add Auto-Suggest Rule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = ruleKeyword,
                        onValueChange = { ruleKeyword = it },
                        label = { Text("Item keyword (e.g., Dog food)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Product Category:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ProductCategories.ALL.forEach { prodCat ->
                            FilterChip(
                                selected = ruleProductCategory == prodCat,
                                onClick = { ruleProductCategory = prodCat },
                                label = { Text(prodCat) }
                            )
                        }
                    }
                    Text("Relevant Shop Categories:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        shopCategories.forEach { shopCat ->
                            val selected = ruleShopCategories.contains(shopCat.name)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    ruleShopCategories = if (selected) {
                                        (ruleShopCategories - shopCat.name).ifEmpty { listOf(shopCat.name) }
                                    } else {
                                        ruleShopCategories + shopCat.name
                                    }
                                },
                                label = { Text(shopCat.name) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.saveDefaultRule(ruleKeyword, ruleProductCategory, ruleShopCategories)
                        showAddRuleDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddRuleDialog = false }) { Text("Cancel") }
            }
        )
    }
}
