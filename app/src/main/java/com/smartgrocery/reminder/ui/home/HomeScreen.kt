package com.smartgrocery.reminder.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smartgrocery.reminder.ui.grocery.GroceryViewModel
import com.smartgrocery.reminder.ui.nearby.LocationHealthState
import com.smartgrocery.reminder.ui.nearby.ShopViewModel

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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Smart Grocery Reminder",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Location Health Indicator Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToLocationSettings),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (health == LocationHealthState.ACTIVE_MONITORING) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Location status",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Location Health: ${health.label}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (health == LocationHealthState.ACTIVE_MONITORING) {
                                    "Monitoring $activeGeofenceCount priority shop(s) • $favouriteCount favourite(s)"
                                } else {
                                    health.detail
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (remindersEnabled && !isPaused) {
                            OutlinedButton(
                                onClick = { shopViewModel.pauseRemindersForHours(2) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Pause 2h")
                            }
                        } else if (remindersEnabled && isPaused) {
                            Button(
                                onClick = { shopViewModel.resumeReminders() },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Resume Reminders")
                            }
                        } else {
                            Button(
                                onClick = onNavigateToLocationSettings,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Set Up Reminders")
                            }
                        }
                    }
                }
            }
        }

        // Live Grocery Summary Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToLists),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Shopping Summary",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${unpurchasedItems.size} item(s) to buy across ${lists.size} list(s)",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (neededShopCategories.isNotEmpty()) {
                        Text(
                            text = "Shops to watch for: ${neededShopCategories.joinToString(", ")}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "All caught up! Add items to your list to start matching nearby shops.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onNavigateToLists,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Open Grocery Lists")
                    }
                }
            }
        }

        // Nearby & Favourite Shops Quick Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToNearby),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Store,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nearby & Favourite Shops",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${shops.size} saved shop(s) • $favouriteCount favourite(s). Tap to view or add manually.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tip: Android geofencing is battery-optimized and does not guarantee instant alerts—reminders usually arrive within 1–2 minutes of approaching a shop.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}
