package com.smartgrocery.reminder.ui.nearby

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.smartgrocery.reminder.data.database.ShopEntity
import com.smartgrocery.reminder.data.models.ShopMatcher
import com.smartgrocery.reminder.data.repositories.ShopRepository
import com.smartgrocery.reminder.location.geofencing.GeofenceManager
import com.smartgrocery.reminder.ui.grocery.GroceryViewModel
import com.smartgrocery.reminder.ui.theme.WarmAmber
import kotlin.math.roundToInt

@Composable
fun NearbyShopsScreen(
    shopViewModel: ShopViewModel,
    groceryViewModel: GroceryViewModel,
    onAddManualShop: () -> Unit,
    onEditManualShop: (ShopEntity) -> Unit
) {
    val context = LocalContext.current
    val shops by shopViewModel.allShops.collectAsState()
    val unpurchasedItems by groceryViewModel.allUnpurchasedItems.collectAsState()
    val userLat by shopViewModel.userLat.collectAsState()
    val userLng by shopViewModel.userLng.collectAsState()
    val isRefreshing by shopViewModel.isRefreshing.collectAsState()
    val statusMessage by shopViewModel.statusMessage.collectAsState()

    var showFavouritesOnly by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (granted) {
            shopViewModel.refreshLocationAndShops(forceRefresh = true)
        }
    }

    val displayedShops = remember(shops, showFavouritesOnly, userLat, userLng) {
        val filtered = if (showFavouritesOnly) shops.filter { it.isFavourite } else shops
        filtered.sortedWith(
            compareByDescending<ShopEntity> { it.isFavourite }
                .thenBy { shop ->
                    if (userLat != null && userLng != null) {
                        ShopRepository.distanceMeters(userLat!!, userLng!!, shop.latitude, shop.longitude)
                    } else {
                        0f
                    }
                }
        )
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    shopViewModel.startAddingShop()
                    onAddManualShop()
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add manual shop")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Nearby & Favourites",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedButton(
                    onClick = {
                        if (GeofenceManager.hasForegroundLocationPermission(context)) {
                            shopViewModel.refreshLocationAndShops(forceRefresh = true)
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    enabled = !isRefreshing,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(modifier = Modifier.height(18.dp))
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Text(" Refresh", modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }

            if (statusMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusMessage!!,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showFavouritesOnly,
                    onClick = { showFavouritesOnly = false },
                    label = { Text("All Shops (${shops.size})") }
                )
                FilterChip(
                    selected = showFavouritesOnly,
                    onClick = { showFavouritesOnly = true },
                    label = { Text("Favourites (${shops.count { it.isFavourite }})") }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (displayedShops.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (showFavouritesOnly) "No favourite shops yet" else "No shops loaded yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tap Refresh above to find nearby supermarkets, pharmacies, and bakeries via OpenStreetMap—or tap + to add a shop manually.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!showFavouritesOnly && !GeofenceManager.hasForegroundLocationPermission(context)) {
                            Button(
                                onClick = {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Allow Location & Find Shops")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(displayedShops, key = { it.id }) { shop ->
                        val distance = if (userLat != null && userLng != null) {
                            ShopRepository.distanceMeters(userLat!!, userLng!!, shop.latitude, shop.longitude)
                        } else {
                            null
                        }
                        val matchingItems = ShopMatcher.matchItemsForShop(shop.shopCategories, unpurchasedItems)
                        ShopCard(
                            shop = shop,
                            distanceMeters = distance,
                            matchingItemNames = matchingItems.map { it.name },
                            onToggleFavourite = { shopViewModel.toggleFavourite(shop) },
                            onEdit = {
                                if (shop.isManual) {
                                    shopViewModel.startEditingShop(shop)
                                    onEditManualShop(shop)
                                }
                            },
                            onDelete = { shopViewModel.deleteShop(shop) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShopCard(
    shop: ShopEntity,
    distanceMeters: Float?,
    matchingItemNames: List<String>,
    onToggleFavourite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shop.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                    val distText = distanceMeters?.let {
                        if (it < 1000f) "${it.roundToInt()} m away" else String.format("%.1f km away", it / 1000f)
                    } ?: if (shop.isManual) "Manual shop" else "Saved shop"

                    Text(
                        text = if (shop.address.isNotBlank()) "$distText • ${shop.address}" else distText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onToggleFavourite) {
                    Icon(
                        imageVector = if (shop.isFavourite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Toggle favourite",
                        tint = if (shop.isFavourite) WarmAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (shop.isManual) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete manual shop",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                shop.shopCategories.forEach { cat ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (matchingItemNames.isEmpty()) {
                    "No matching items on your current lists"
                } else {
                    "${matchingItemNames.size} matching item(s) — tap to view"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (matchingItemNames.isEmpty()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )

            if (expanded && matchingItemNames.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Items you might find here:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        matchingItemNames.forEach { itemName ->
                            Text(text = "• $itemName", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (shop.isManual) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(onClick = onEdit, shape = RoundedCornerShape(10.dp)) {
                                Text("Edit Manual Shop")
                            }
                        }
                    }
                }
            }
        }
    }
}
