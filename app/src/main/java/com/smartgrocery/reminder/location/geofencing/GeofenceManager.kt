package com.smartgrocery.reminder.location.geofencing

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.smartgrocery.reminder.data.database.GroceryItemEntity
import com.smartgrocery.reminder.data.database.ShopEntity
import com.smartgrocery.reminder.data.models.ShopMatcher
import com.smartgrocery.reminder.data.repositories.AppPreferences
import com.smartgrocery.reminder.data.repositories.ShopRepository

/**
 * Registers up to 25 priority shop geofences (Favourites first, then closest matching shops)
 * to stay well below Android's 100-geofence limit and preserve battery life.
 */
object GeofenceManager {

    private const val MAX_GEOFENCES = 25

    fun hasForegroundLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasBackgroundLocationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun getGeofencePendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    @SuppressLint("MissingPermission")
    fun syncGeofences(
        context: Context,
        shops: List<ShopEntity>,
        unpurchasedItems: List<GroceryItemEntity>,
        userLat: Double?,
        userLng: Double?,
        prefs: AppPreferences
    ) {
        val client = LocationServices.getGeofencingClient(context)
        val pendingIntent = getGeofencePendingIntent(context)

        if (!prefs.remindersEnabled ||
            prefs.isCurrentlyPaused() ||
            !hasForegroundLocationPermission(context) ||
            unpurchasedItems.isEmpty()
        ) {
            client.removeGeofences(pendingIntent)
            prefs.activeGeofenceCount = 0
            return
        }

        // Prioritize shops that match at least 1 item on the user's current list
        val matchingShops = shops.filter { shop ->
            ShopMatcher.matchItemsForShop(
                shopName = shop.name,
                shopCategories = shop.shopCategories,
                unpurchasedItems = unpurchasedItems,
                includeMuted = false
            ).isNotEmpty()
        }

        if (matchingShops.isEmpty()) {
            client.removeGeofences(pendingIntent)
            prefs.activeGeofenceCount = 0
            return
        }

        // Sort: Favourite shops first, then closest distance
        val sorted = matchingShops.sortedWith(
            compareByDescending<ShopEntity> { it.isFavourite }
                .thenBy { shop ->
                    if (userLat != null && userLng != null) {
                        ShopRepository.distanceMeters(userLat, userLng, shop.latitude, shop.longitude)
                    } else {
                        0f
                    }
                }
        )

        // Collapse duplicate pins of the same place so one visit can't fire
        // two notifications for the same shop name.
        val deduped = mutableListOf<ShopEntity>()
        sorted.forEach { shop ->
            val isDuplicate = deduped.any { kept ->
                kept.name.trim().equals(shop.name.trim(), ignoreCase = true) &&
                    ShopRepository.distanceMeters(
                        kept.latitude,
                        kept.longitude,
                        shop.latitude,
                        shop.longitude
                    ) <= ShopRepository.DUPLICATE_SHOP_RADIUS_METERS
            }
            if (!isDuplicate) deduped.add(shop)
        }

        val selected = deduped.take(MAX_GEOFENCES)

        val radius = prefs.triggerRadiusMeters.coerceIn(100f, 1000f)
        val geofences = selected.map { shop ->
            Geofence.Builder()
                .setRequestId(shop.id)
                .setCircularRegion(shop.latitude, shop.longitude, radius)
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
                .setNotificationResponsiveness(60_000) // 60s window for better battery life
                .build()
        }

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofences(geofences)
            .build()

        client.removeGeofences(pendingIntent).addOnCompleteListener {
            if (hasForegroundLocationPermission(context)) {
                client.addGeofences(request, pendingIntent)
                    .addOnSuccessListener {
                        prefs.activeGeofenceCount = geofences.size
                    }
                    .addOnFailureListener {
                        prefs.activeGeofenceCount = 0
                    }
            }
        }
    }

    fun clearAllGeofences(context: Context, prefs: AppPreferences) {
        val client = LocationServices.getGeofencingClient(context)
        client.removeGeofences(getGeofencePendingIntent(context))
        prefs.activeGeofenceCount = 0
    }
}
