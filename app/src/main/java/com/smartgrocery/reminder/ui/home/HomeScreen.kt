package com.smartgrocery.reminder.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartgrocery.reminder.ui.grocery.GroceryViewModel
import com.smartgrocery.reminder.ui.nearby.LocationHealthState
import com.smartgrocery.reminder.ui.nearby.ShopViewModel
import com.smartgrocery.reminder.ui.theme.headingColor

@Composable
fun HomeScreen(
    groceryViewModel: GroceryViewModel,
    shopViewModel: ShopViewModel,
    onNavigateToLists: () -> Unit,
    onNavigateToNearby: () -> Unit,
    onNavigateToLocationSettings: () -> Unit
) {
    val lists by groceryViewModel.allLists.collectAsState()
    val unpurchasedItems by groceryViewModel.allUnpurchasedItems.collectAsState()
    val shops by shopViewModel.allShops.collectAsState()
    val activeGeofenceCount by shopViewModel.activeGeofenceCount.collectAsState()
    val pausedUntilMillis by shopViewModel.pausedUntilMillis.collectAsState()
    val remindersEnabled by shopViewModel.remindersEnabled.collectAsState()

    val health = shopViewModel.getLocationHealth(shops.size)
    val isPaused = pausedUntilMillis > System.currentTimeMillis()
    val favouriteCount = shops.count { it.isFavourite }
    val neededShopCategories = unpurchasedItems.flatMap { it.shopCategories }.distinct()

    val statusIsActive = health == LocationHealthState.ACTIVE_MONITORING
    val statusOnContainer = if (statusIsActive) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    val itemCount = unpurchasedItems.size
    val itemWord = if (itemCount == 1) "item" else "items"
    val listWord = if (lists.size == 1) "list" else "lists"
    val shopWord = if (shops.size == 1) "shop" else "shops"
    val favouriteWord = if (favouriteCount == 1) "favourite" else "favourites"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Masthead keeps the editorial voice
        item {
            Column {
                Eyebrow("Smart grocery")
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "CartWayfinder",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.headingColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Grocery reminders when you're near a shop.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Status sheet
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToLocationSettings),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = if (statusIsActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = statusOnContainer
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = health.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = statusOnContainer
                            )
                            Text(
                                text = if (statusIsActive) {
                                    val monitored = if (activeGeofenceCount == 1) "shop" else "shops"
                                    "Monitoring $activeGeofenceCount priority $monitored · $favouriteCount $favouriteWord"
                                } else {
                                    health.detail
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = statusOnContainer
                            )
                        }
                    }

                    // Explain the delay next to the status it affects, in plain words.
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Android may hold an alert for a minute or two to save battery, so reminders can arrive just after you pass the shop.",
                        style = MaterialTheme.typography.bodySmall,
                        color = statusOnContainer
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    when {
                        remindersEnabled && !isPaused -> OutlinedButton(
                            onClick = { shopViewModel.pauseRemindersForHours(2) },
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("Pause for 2 hours")
                        }

                        remindersEnabled && isPaused -> Button(
                            onClick = { shopViewModel.resumeReminders() },
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("Resume reminders")
                        }

                        else -> Button(
                            onClick = onNavigateToLocationSettings,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("Set up reminders")
                        }
                    }
                }
            }
        }

        // Shopping sheet
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToLists),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Eyebrow("Shopping")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "$itemCount $itemWord to buy",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (neededShopCategories.isEmpty()) {
                            "Across ${lists.size} $listWord. Add items to start matching shops."
                        } else {
                            "Across ${lists.size} $listWord · ${neededShopCategories.joinToString(", ")}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onNavigateToLists,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text("Open lists")
                    }
                }
            }
        }

        // Nearby sheet
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToNearby),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Store,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nearby",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${shops.size} $shopWord · $favouriteCount $favouriteWord",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

    }
}

@Composable
private fun Eyebrow(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
