package com.smartgrocery.reminder.ui.nearby

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartgrocery.reminder.data.database.ShopEntity
import com.smartgrocery.reminder.data.models.ShopMatcher
import com.smartgrocery.reminder.data.repositories.ShopRepository
import com.smartgrocery.reminder.location.geofencing.GeofenceManager
import com.smartgrocery.reminder.ui.grocery.GroceryViewModel
import kotlin.math.roundToInt
import com.smartgrocery.reminder.ui.theme.headingColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NearbyShopsScreen(
    shopViewModel: ShopViewModel,
    groceryViewModel: GroceryViewModel,
    onAddManualShop: () -> Unit,
    onEditManualShop: (ShopEntity) -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val shops by shopViewModel.allShops.collectAsState()
    val unpurchasedItems by groceryViewModel.allUnpurchasedItems.collectAsState()
    val userLat by shopViewModel.userLat.collectAsState()
    val userLng by shopViewModel.userLng.collectAsState()
    val isRefreshing by shopViewModel.isRefreshing.collectAsState()
    val statusMessage by shopViewModel.statusMessage.collectAsState()

    var filterMode by remember { mutableStateOf(0) } // 0 = All, 1 = Favourites, 2 = Custom

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (granted) {
            shopViewModel.refreshLocationAndShops(forceRefresh = true)
        }
    }

    val displayedShops = remember(shops, filterMode, userLat, userLng) {
        val filtered = when (filterMode) {
            1 -> shops.filter { it.isFavourite }
            2 -> shops.filter { it.isManual }
            else -> shops
        }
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

    // Collapse duplicate map pins (same name, same spot) into single cards.
    val groupedShops = remember(displayedShops) { groupNearbyShops(displayedShops) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    shopViewModel.startAddingShop()
                    onAddManualShop()
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Custom Shop") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(start = 24.dp, end = 24.dp, top = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SHOPS",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Nearby",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.headingColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalIconButton(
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
                    modifier = Modifier.size(40.dp)
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh nearby shops"
                        )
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
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = filterMode == 0,
                    onClick = { filterMode = 0 },
                    label = { Text("All (${shops.size})") }
                )
                FilterChip(
                    selected = filterMode == 1,
                    onClick = { filterMode = 1 },
                    label = { Text("Favourites (${shops.count { it.isFavourite }})") }
                )
                FilterChip(
                    selected = filterMode == 2,
                    onClick = { filterMode = 2 },
                    label = { Text("Custom (${shops.count { it.isManual }})") }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (displayedShops.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = when (filterMode) {
                                1 -> "No favourite shops yet"
                                2 -> "No custom shops yet"
                                else -> "No shops loaded yet"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tap the refresh button above to find nearby supermarkets, pharmacies and bakeries, or use + Custom Shop to add any shop by name.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (filterMode == 0 && !GeofenceManager.hasForegroundLocationPermission(context)) {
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
                    items(groupedShops, key = { group -> group.minOf { it.id } }) { group ->
                        val primary = group.first()
                        val branches = group.map { branch ->
                            val distance = if (userLat != null && userLng != null) {
                                ShopRepository.distanceMeters(
                                    userLat!!,
                                    userLng!!,
                                    branch.latitude,
                                    branch.longitude
                                )
                            } else {
                                null
                            }
                            branch to distance
                        }
                        val matchingItems = group
                            .flatMap { branch ->
                                ShopMatcher.matchItemsForShop(
                                    shopName = branch.name,
                                    shopCategories = branch.shopCategories,
                                    unpurchasedItems = unpurchasedItems
                                )
                            }
                            .distinctBy { it.id }

                        ShopCard(
                            shop = primary,
                            branches = branches,
                            matchingItemNames = matchingItems.map { it.name },
                            onToggleFavourite = { target -> shopViewModel.toggleFavourite(target) },
                            onEdit = { target ->
                                shopViewModel.startEditingShop(target)
                                onEditManualShop(target)
                            },
                            onOpenInMap = { target -> openShopInMap(context, target) },
                            onGoogleSearch = { target -> searchShopOnGoogle(context, target) },
                            onDelete = { target -> shopViewModel.deleteShop(target) }
                        )
                    }

                    item {
                        Text(
                            text = "Shop data © OpenStreetMap contributors",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    uriHandler.openUri("https://www.openstreetmap.org/copyright")
                                }
                                .padding(vertical = 8.dp)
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
    /** Every shop merged into this card, nearest-ready distance included. First entry is the primary. */
    branches: List<Pair<ShopEntity, Float?>>,
    matchingItemNames: List<String>,
    onToggleFavourite: (ShopEntity) -> Unit,
    onEdit: (ShopEntity) -> Unit,
    onOpenInMap: (ShopEntity) -> Unit,
    onGoogleSearch: (ShopEntity) -> Unit,
    onDelete: (ShopEntity) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shop.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                    val nearestDistance = branches.mapNotNull { it.second }.minOrNull()
                    val distText = if (branches.size > 1) {
                        buildString {
                            append("${branches.size} branches")
                            nearestDistance?.let { append(" • nearest ${formatDistance(it)}") }
                        }
                    } else {
                        formatDistance(nearestDistance)
                            ?: if (shop.isManual) "Your custom shop" else "Distance unavailable"
                    }

                    Text(
                        text = if (branches.size == 1 && shop.address.isNotBlank()) {
                            "$distText • ${shop.address}"
                        } else {
                            distText
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = { onToggleFavourite(shop) }) {
                    Icon(
                        imageVector = if (shop.isFavourite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Toggle favourite",
                        tint = if (shop.isFavourite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (branches.size == 1 && shop.isManual) {
                    IconButton(onClick = { onDelete(shop) }) {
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
                branches.flatMap { it.first.shopCategories }.distinct().forEach { cat ->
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
                    "${matchingItemNames.size} matching ${
                        if (matchingItemNames.size == 1) "item" else "items"
                    } — tap to view"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (matchingItemNames.isEmpty()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )

            if (expanded) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        if (branches.size > 1) {
                            Text(
                                text = "Branches nearby — open the one you want:",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            branches.forEach { (branch, distance) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = formatDistance(distance) ?: "Location saved",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (branch.address.isNotBlank()) {
                                            Text(
                                                text = branch.address,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onOpenInMap(branch) }) {
                                        Icon(
                                            imageVector = Icons.Default.Map,
                                            contentDescription = "Open ${branch.name} in Map"
                                        )
                                    }
                                    IconButton(onClick = { onToggleFavourite(branch) }) {
                                        Icon(
                                            imageVector = if (branch.isFavourite) {
                                                Icons.Filled.Star
                                            } else {
                                                Icons.Outlined.StarBorder
                                            },
                                            contentDescription = if (branch.isFavourite) {
                                                "Remove branch from favourites"
                                            } else {
                                                "Mark branch as favourite"
                                            },
                                            tint = if (branch.isFavourite) {
                                                MaterialTheme.colorScheme.tertiary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                    if (branch.isManual) {
                                        IconButton(onClick = { onDelete(branch) }) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete branch",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        if (matchingItemNames.isNotEmpty()) {
                            Text(
                                text = "Items you might find here:",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            matchingItemNames.forEach { itemName ->
                                Text(text = "• $itemName", style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(onClick = { onOpenInMap(shop) }) {
                                Icon(Icons.Default.Map, contentDescription = "Open in Map")
                            }
                            FilledTonalIconButton(onClick = { onGoogleSearch(shop) }) {
                                Icon(Icons.Default.Search, contentDescription = "Search on Google")
                            }
                            OutlinedButton(onClick = { onEdit(shop) }, shape = RoundedCornerShape(10.dp)) {
                                Text(if (shop.isManual) "Edit Custom" else "Save Custom")
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Merges shops with the same name that sit within
 * [ShopRepository.DUPLICATE_SHOP_RADIUS_METERS] of each other (usually duplicate
 * OpenStreetMap nodes) into one card group. Order is preserved, so the first
 * entry is the highest-priority shop (favourite first, then nearest).
 */
private fun groupNearbyShops(shops: List<ShopEntity>): List<List<ShopEntity>> {
    val groups = mutableListOf<MutableList<ShopEntity>>()
    shops.forEach { shop ->
        val nameKey = shop.name.trim().lowercase()
        val existing = groups.firstOrNull { candidate ->
            candidate.first().name.trim().lowercase() == nameKey &&
                candidate.any { member ->
                    ShopRepository.distanceMeters(
                        member.latitude,
                        member.longitude,
                        shop.latitude,
                        shop.longitude
                    ) <= ShopRepository.DUPLICATE_SHOP_RADIUS_METERS
                }
        }
        if (existing != null) {
            existing.add(shop)
        } else {
            groups.add(mutableListOf(shop))
        }
    }
    return groups
}

private fun formatDistance(meters: Float?): String? = meters?.let {
    if (it < 1000f) "${it.roundToInt()} m away" else String.format("%.1f km away", it / 1000f)
}

private fun openShopInMap(context: Context, shop: ShopEntity) {
    val label = Uri.encode(shop.name)
    val geoUri = Uri.parse("geo:${shop.latitude},${shop.longitude}?q=${shop.latitude},${shop.longitude}($label)")
    val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
    try {
        context.startActivity(mapIntent)
    } catch (_: Exception) {
        val webUri = Uri.parse(
            "https://www.openstreetmap.org/?mlat=${shop.latitude}&mlon=${shop.longitude}#map=18/${shop.latitude}/${shop.longitude}"
        )
        context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
    }
}

private fun searchShopOnGoogle(context: Context, shop: ShopEntity) {
    val query = listOf(shop.name, shop.address).filter { it.isNotBlank() }.joinToString(" ")
    val searchUri = Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
    context.startActivity(Intent(Intent.ACTION_VIEW, searchUri))
}
