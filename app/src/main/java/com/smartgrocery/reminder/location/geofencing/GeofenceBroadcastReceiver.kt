package com.smartgrocery.reminder.location.geofencing

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.smartgrocery.reminder.data.database.AppDatabase
import com.smartgrocery.reminder.data.models.ShopMatcher
import com.smartgrocery.reminder.data.repositories.AppPreferences
import com.smartgrocery.reminder.data.repositories.ShopRepository
import com.smartgrocery.reminder.notifications.ReminderNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Wakes up briefly when Android detects the user entered a monitored shop's geofence.
 * Checks cooldown, active grocery items, and shop categories before sending a notification.
 */
class GeofenceBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val geofencingEvent = GeofencingEvent.fromIntent(intent) ?: return
        if (geofencingEvent.hasError()) return
        if (geofencingEvent.geofenceTransition != Geofence.GEOFENCE_TRANSITION_ENTER) return

        val triggeringGeofences = geofencingEvent.triggeringGeofences ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = AppPreferences(context)
                if (!prefs.remindersEnabled || prefs.isCurrentlyPaused()) return@launch

                val db = AppDatabase.getInstance(context)
                val shopRepo = ShopRepository(db.shopDao(), prefs)
                val unpurchasedItems = db.groceryDao().observeAllUnpurchasedItems().first()
                if (unpurchasedItems.isEmpty()) return@launch

                for (geofence in triggeringGeofences) {
                    val shopId = geofence.requestId
                    val shop = shopRepo.getShopById(shopId) ?: continue

                    val matchingItems = ShopMatcher.matchItemsForShop(
                        shopName = shop.name,
                        shopCategories = shop.shopCategories,
                        unpurchasedItems = unpurchasedItems,
                        includeMuted = false
                    )
                    if (matchingItems.isEmpty()) continue

                    val canNotify = shopRepo.shouldNotifyForShop(shop.id, prefs.cooldownHours)
                    if (!canNotify) continue

                    val itemNames = matchingItems.map { it.name }
                    ReminderNotificationManager.sendShopReminder(
                        context = context,
                        shopId = shop.id,
                        shopName = shop.name,
                        itemNames = itemNames
                    )
                    shopRepo.recordNotification(shop.id, shop.name, itemNames)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
