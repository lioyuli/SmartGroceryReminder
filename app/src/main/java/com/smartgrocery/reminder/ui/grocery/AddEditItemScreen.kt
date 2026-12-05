package com.smartgrocery.reminder.ui.grocery

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smartgrocery.reminder.data.database.ShopEntity
import com.smartgrocery.reminder.data.models.ProductCategories
import com.smartgrocery.reminder.ui.nearby.ShopViewModel
import com.smartgrocery.reminder.ui.theme.WarmAmber
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditItemScreen(
    viewModel: GroceryViewModel,
    shopViewModel: ShopViewModel,
    onNavigateBack: () -> Unit
) {
    val editingItem by viewModel.editingItem.collectAsState()
    val availableShopCategories by viewModel.shopCategories.collectAsState()
    val allShops by shopViewModel.allShops.collectAsState()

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
    var selectedShopNames by remember(editingItem) {
        mutableStateOf(editingItem?.shopNames ?: emptyList())
    }
    var notifyEnabled by remember(editingItem) {
        mutableStateOf(editingItem?.notifyEnabled ?: true)
    }

    var showShopPicker by remember { mutableStateOf(false) }
    // Shop display order is frozen while the picker is open, so starring a row
    // never makes it jump to the top under the user's finger. It re-sorts on reopen.
    var shopPickerOrder by remember { mutableStateOf<List<String>>(emptyList()) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }

    // Quick "add a shop that isn't in the list yet" form
    var showAddShopDialog by remember { mutableStateOf(false) }
    var newShopName by remember { mutableStateOf("") }
    var newShopAddress by remember { mutableStateOf("") }
    var newShopLat by remember { mutableStateOf("") }
    var newShopLng by remember { mutableStateOf("") }
    var newShopIsFavourite by remember { mutableStateOf(true) }
    var newShopFeedback by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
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

            // Specific shops (optional) — matched by exact shop name
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Specific shops (optional)",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Pick exact shops — such as your own custom shops — and we'll remind you there by name. Shop types selected above still apply too.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (selectedShopNames.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectedShopNames.forEach { shopName ->
                        InputChip(
                            selected = true,
                            onClick = { selectedShopNames = selectedShopNames - shopName },
                            label = { Text(shopName) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove $shopName",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            AssistChip(
                onClick = {
                    // Freeze the current favourite-first order for this session.
                    shopPickerOrder = allShops
                        .sortedWith(
                            compareByDescending<ShopEntity> { it.isFavourite }
                                .thenByDescending { it.isManual }
                                .thenBy { it.name.lowercase() }
                        )
                        .map { it.id }
                    showShopPicker = true
                },
                label = {
                    Text(
                        if (selectedShopNames.isEmpty()) {
                            "+ Choose shops"
                        } else {
                            "+ Choose shops (${selectedShopNames.size} selected)"
                        }
                    )
                }
            )

            // Per-item notification mute
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Do not notify me about this item",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Your shop choices are kept and the item still shows as a match nearby, but it never triggers a reminder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Switch(
                        checked = !notifyEnabled,
                        onCheckedChange = { muted -> notifyEnabled = !muted }
                    )
                }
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
                        shopCategories = selectedShopCategories,
                        shopNames = selectedShopNames,
                        notifyEnabled = notifyEnabled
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

    if (showShopPicker) {
        val orderedShops = remember(shopPickerOrder, allShops) {
            if (shopPickerOrder.isEmpty()) {
                allShops.sortedWith(
                    compareByDescending<ShopEntity> { it.isFavourite }
                        .thenByDescending { it.isManual }
                        .thenBy { it.name.lowercase() }
                )
            } else {
                // Keep the snapshot order; pick up live favourite state per shop.
                shopPickerOrder.mapNotNull { id -> allShops.firstOrNull { it.id == id } }
            }
        }

        AlertDialog(
            onDismissRequest = { showShopPicker = false },
            title = { Text("Choose shops") },
            text = {
                Column {
                    if (allShops.isEmpty()) {
                        Text("No shops saved yet. Add your first shop below.")
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                            items(
                                items = orderedShops,
                                key = { it.id }
                            ) { shop ->
                                val isChecked = selectedShopNames.any { it.equals(shop.name, ignoreCase = true) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedShopNames = if (isChecked) {
                                                selectedShopNames.filterNot { it.equals(shop.name, ignoreCase = true) }
                                            } else {
                                                selectedShopNames + shop.name
                                            }
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(checked = isChecked, onCheckedChange = null)
                                    Column(
                                        modifier = Modifier
                                            .padding(start = 8.dp)
                                            .weight(1f)
                                    ) {
                                        Text(
                                            text = shop.name,
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Text(
                                            text = when {
                                                shop.isManual && shop.address.isNotBlank() ->
                                                    "Your custom shop • ${shop.address}"
                                                shop.isManual -> "Your custom shop"
                                                shop.address.isNotBlank() -> "Found nearby • ${shop.address}"
                                                else -> "Found nearby (saved automatically)"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clickable { shopViewModel.toggleFavourite(shop) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (shop.isFavourite) {
                                                Icons.Filled.Star
                                            } else {
                                                Icons.Outlined.StarBorder
                                            },
                                            contentDescription = if (shop.isFavourite) {
                                                "Remove ${shop.name} from favourites"
                                            } else {
                                                "Mark ${shop.name} as favourite"
                                            },
                                            tint = if (shop.isFavourite) {
                                                WarmAmber
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = {
                            newShopName = ""
                            newShopAddress = ""
                            newShopLat = shopViewModel.userLat.value?.let { String.format("%.6f", it) } ?: ""
                            newShopLng = shopViewModel.userLng.value?.let { String.format("%.6f", it) } ?: ""
                            newShopIsFavourite = true
                            newShopFeedback = null
                            showShopPicker = false
                            showAddShopDialog = true
                        }
                    ) {
                        Text("+ Add new shop")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showShopPicker = false }) {
                    Text("Done")
                }
            }
        )
    }

    if (showAddShopDialog) {
        val parsedLat = newShopLat.toDoubleOrNull()
        val parsedLng = newShopLng.toDoubleOrNull()
        AlertDialog(
            onDismissRequest = { showAddShopDialog = false },
            title = { Text("Add a shop") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newShopName,
                        onValueChange = { newShopName = it },
                        label = { Text("Shop name * (e.g., 99 Speedmart Taman Melati)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newShopAddress,
                        onValueChange = { newShopAddress = it },
                        label = { Text("Address (optional, helps locate it)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val coords = shopViewModel.fetchCurrentLocationOnce()
                                    if (coords != null) {
                                        newShopLat = String.format("%.6f", coords.first)
                                        newShopLng = String.format("%.6f", coords.second)
                                        newShopFeedback = "Using your current GPS position."
                                    } else {
                                        newShopFeedback = "Could not read GPS. Check Location permission."
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(" Use GPS", modifier = Modifier.padding(start = 4.dp))
                        }

                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val coords = shopViewModel.findShopLocation(newShopName, newShopAddress)
                                    if (coords != null) {
                                        newShopLat = String.format("%.6f", coords.first)
                                        newShopLng = String.format("%.6f", coords.second)
                                        newShopFeedback = "Found the shop's location!"
                                    } else {
                                        newShopFeedback = "Location not found. Add the city/street or use GPS."
                                    }
                                }
                            },
                            enabled = newShopName.isNotBlank() || newShopAddress.isNotBlank(),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(" Find location", modifier = Modifier.padding(start = 4.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newShopLat,
                            onValueChange = { newShopLat = it },
                            label = { Text("Latitude *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newShopLng,
                            onValueChange = { newShopLng = it },
                            label = { Text("Longitude *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (newShopFeedback != null) {
                        Text(
                            text = newShopFeedback!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = newShopIsFavourite,
                            onCheckedChange = { newShopIsFavourite = it }
                        )
                        Text(
                            text = "Pin as favourite shop",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val lat = parsedLat
                        val lng = parsedLng
                        if (lat != null && lng != null) {
                            val cleaned = newShopName.trim()
                            shopViewModel.saveManualShop(
                                existingId = null,
                                name = cleaned,
                                latitude = lat,
                                longitude = lng,
                                categories = selectedShopCategories,
                                address = newShopAddress,
                                isFavourite = newShopIsFavourite
                            )
                            selectedShopNames = (selectedShopNames + cleaned)
                                .distinctBy { it.lowercase() }
                            showAddShopDialog = false
                        }
                    },
                    enabled = newShopName.isNotBlank() &&
                        parsedLat != null && parsedLat in -90.0..90.0 &&
                        parsedLng != null && parsedLng in -180.0..180.0
                ) {
                    Text("Save shop")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddShopDialog = false }) {
                    Text("Cancel")
                }
            }
        )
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
