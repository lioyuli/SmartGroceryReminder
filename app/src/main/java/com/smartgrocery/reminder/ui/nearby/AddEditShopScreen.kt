package com.smartgrocery.reminder.ui.nearby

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
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smartgrocery.reminder.ui.grocery.GroceryViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditShopScreen(
    shopViewModel: ShopViewModel,
    groceryViewModel: GroceryViewModel,
    onNavigateBack: () -> Unit
) {
    val editingShop by shopViewModel.editingShop.collectAsState()
    val availableCategories by groceryViewModel.shopCategories.collectAsState()
    val scope = rememberCoroutineScope()

    var name by remember(editingShop) { mutableStateOf(editingShop?.name ?: "") }
    var address by remember(editingShop) { mutableStateOf(editingShop?.address ?: "") }
    var latText by remember(editingShop) {
        mutableStateOf(editingShop?.latitude?.toString() ?: "")
    }
    var lngText by remember(editingShop) {
        mutableStateOf(editingShop?.longitude?.toString() ?: "")
    }
    var selectedCategories by remember(editingShop) {
        mutableStateOf(editingShop?.shopCategories ?: listOf("Supermarket"))
    }
    var isFavourite by remember(editingShop) {
        mutableStateOf(editingShop?.isFavourite ?: true)
    }
    var locationFeedback by remember { mutableStateOf<String?>(null) }

    val parsedLat = latText.toDoubleOrNull()
    val parsedLng = lngText.toDoubleOrNull()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (editingShop == null) "Add Manual Shop" else "Edit Manual Shop") },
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Shop name * (e.g., Corner Fresh Market)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Shop address (optional)") },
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
                                latText = String.format("%.6f", coords.first)
                                lngText = String.format("%.6f", coords.second)
                                locationFeedback = "Updated to your current GPS position."
                            } else {
                                locationFeedback = "Could not read GPS. Check Location permission."
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = null)
                    Text(" Use GPS", modifier = Modifier.padding(start = 4.dp))
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val coords = shopViewModel.findShopLocation(name, address)
                            if (coords != null) {
                                latText = String.format("%.6f", coords.first)
                                lngText = String.format("%.6f", coords.second)
                                locationFeedback = "Found real shop coordinates!"
                            } else {
                                locationFeedback = "Shop location not found. Try adding the city/street or Use GPS."
                            }
                        }
                    },
                    enabled = name.isNotBlank() || address.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Search, contentDescription = null)
                    Text(" Find Real Loc", modifier = Modifier.padding(start = 4.dp))
                }
            }

            if (locationFeedback != null) {
                Text(
                    text = locationFeedback!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = latText,
                    onValueChange = { latText = it },
                    label = { Text("Latitude *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lngText,
                    onValueChange = { lngText = it },
                    label = { Text("Longitude *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Shop Categories",
                style = MaterialTheme.typography.titleMedium
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableCategories.forEach { cat ->
                    val selected = selectedCategories.contains(cat.name)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedCategories = if (selected) {
                                (selectedCategories - cat.name).ifEmpty { listOf(cat.name) }
                            } else {
                                selectedCategories + cat.name
                            }
                        },
                        label = { Text(cat.name) }
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = isFavourite,
                    onCheckedChange = { isFavourite = it }
                )
                Text(
                    text = "Pin as Favourite shop (prioritised for reminders)",
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    if (parsedLat != null && parsedLng != null) {
                        shopViewModel.saveManualShop(
                            existingId = if (editingShop?.isManual == true) editingShop?.id else null,
                            name = name,
                            latitude = parsedLat,
                            longitude = parsedLng,
                            categories = selectedCategories,
                            address = address,
                            isFavourite = isFavourite
                        )
                        onNavigateBack()
                    }
                },
                enabled = name.isNotBlank() && parsedLat != null && parsedLng != null,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(if (editingShop == null) "Save Shop" else "Update Shop")
            }
        }
    }
}
