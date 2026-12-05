package com.smartgrocery.reminder.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.smartgrocery.reminder.location.geofencing.GeofenceManager
import com.smartgrocery.reminder.notifications.ReminderNotificationManager
import com.smartgrocery.reminder.ui.nearby.ShopViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LocationSettingsScreen(
    shopViewModel: ShopViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val shops by shopViewModel.allShops.collectAsState()
    val remindersEnabled by shopViewModel.remindersEnabled.collectAsState()
    val pausedUntilMillis by shopViewModel.pausedUntilMillis.collectAsState()
    val radiusMeters by shopViewModel.triggerRadiusMeters.collectAsState()
    val cooldownHours by shopViewModel.cooldownHours.collectAsState()
    val activeGeofenceCount by shopViewModel.activeGeofenceCount.collectAsState()
    val recentHistory by shopViewModel.recentHistory.collectAsState()

    var showBackgroundDisclosure by remember { mutableStateOf(false) }

    val fgLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            if (!GeofenceManager.hasBackgroundLocationPermission(context)) {
                showBackgroundDisclosure = true
            } else {
                shopViewModel.setRemindersEnabled(true)
            }
        }
    }

    val bgLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        shopViewModel.setRemindersEnabled(true)
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ReminderNotificationManager.sendPreviewNotification(context)
        }
    }

    val health = shopViewModel.getLocationHealth(shops.size)
    val isPaused = pausedUntilMillis > System.currentTimeMillis()
    val dateFormatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Location & Notifications") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            // 1. Health & Master Toggle
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Location-Based Reminders",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${health.label} • Monitoring $activeGeofenceCount shop(s)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = remindersEnabled,
                                onCheckedChange = { enable ->
                                    if (!enable) {
                                        shopViewModel.setRemindersEnabled(false)
                                    } else if (!GeofenceManager.hasForegroundLocationPermission(context)) {
                                        fgLocationLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    } else if (!GeofenceManager.hasBackgroundLocationPermission(context)) {
                                        showBackgroundDisclosure = true
                                    } else {
                                        shopViewModel.setRemindersEnabled(true)
                                    }
                                }
                            )
                        }

                        if (remindersEnabled) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (isPaused) {
                                    Button(
                                        onClick = { shopViewModel.resumeReminders() },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Resume Reminders")
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { shopViewModel.pauseRemindersForHours(2) },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Pause 2h")
                                    }
                                    OutlinedButton(
                                        onClick = { shopViewModel.pauseRemindersForHours(8) },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Pause 8h")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Radius & Cooldown
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Trigger Distance", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(100f, 200f, 300f, 500f).forEach { meters ->
                                FilterChip(
                                    selected = radiusMeters == meters,
                                    onClick = { shopViewModel.updateTriggerRadius(meters) },
                                    label = { Text("${meters.toInt()} m") }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Repeat Cooldown (Same Shop)", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 6, 12, 24).forEach { hours ->
                                FilterChip(
                                    selected = cooldownHours == hours,
                                    onClick = { shopViewModel.updateCooldownHours(hours) },
                                    label = { Text("${hours}h") }
                                )
                            }
                        }
                    }
                }
            }

            // 3. Notification Preview
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Notification Preview", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Test how a nearby shop reminder looks on your phone.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                if (ReminderNotificationManager.hasNotificationPermission(context)) {
                                    ReminderNotificationManager.sendPreviewNotification(context)
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null)
                            Text(" Send Sample Notification", modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }

            // 4. Honest Geofencing Note
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Battery & Privacy Note: All matching runs locally on your phone using Android Geofencing (max 25 priority shops). To save battery, alerts may take 1–2 minutes when entering a shop area.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // 5. Recent Notification History
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Shop Reminders", style = MaterialTheme.typography.titleLarge)
                    if (recentHistory.isNotEmpty()) {
                        TextButton(onClick = { shopViewModel.clearNotificationHistory() }) {
                            Text("Clear")
                        }
                    }
                }
            }

            if (recentHistory.isEmpty()) {
                item {
                    Text(
                        text = "No reminders triggered yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(recentHistory, key = { it.id }) { entry ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(entry.shopName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Items: ${entry.matchedItemNames.joinToString(", ")}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = dateFormatter.format(Date(entry.triggeredAt)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // Google Play Prominent Background Location Disclosure
    if (showBackgroundDisclosure) {
        AlertDialog(
            onDismissRequest = { showBackgroundDisclosure = false },
            title = { Text("Background location") },
            text = {
                Text(
                    "CartWayfinder uses your location, including while the app is closed, to notice when you arrive at a supermarket, pharmacy or favourite shop and to remind you about matching items on your list.\n\n" +
                        "Coordinates are sent to OpenStreetMap services to look up shops near you. Your location is not stored on our servers, sold, or used for advertising."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBackgroundDisclosure = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            bgLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                        } else {
                            shopViewModel.setRemindersEnabled(true)
                        }
                    }
                ) {
                    Text("Allow All The Time")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showBackgroundDisclosure = false
                        // Still allow foreground-only usage if user prefers
                        shopViewModel.setRemindersEnabled(true)
                    }
                ) {
                    Text("Only While Using App")
                }
            }
        )
    }
}
