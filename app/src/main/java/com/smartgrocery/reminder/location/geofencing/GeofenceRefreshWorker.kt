package com.smartgrocery.reminder.location.geofencing

import android.annotation.SuppressLint
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.android.gms.location.LocationServices
import com.smartgrocery.reminder.data.database.AppDatabase
import com.smartgrocery.reminder.data.repositories.AppPreferences
import com.smartgrocery.reminder.data.repositories.ShopRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * Periodically refreshes nearby OpenStreetMap shops (only if moved >2 km or cache expired)
 * and re-syncs the top 25 priority geofences.
 */
class GeofenceRefreshWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    @SuppressLint("MissingPermission")
    override suspend fun doWork(): Result {
        val context = applicationContext
        val prefs = AppPreferences(context)
        if (!prefs.remindersEnabled || prefs.isCurrentlyPaused()) {
            return Result.success()
        }
        if (!GeofenceManager.hasForegroundLocationPermission(context)) {
            return Result.success()
        }

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val location = suspendCancellableCoroutine { cont ->
            fusedClient.lastLocation
                .addOnSuccessListener { loc -> cont.resume(loc) }
                .addOnFailureListener { cont.resume(null) }
        }

        val db = AppDatabase.getInstance(context)
        val shopRepo = ShopRepository(db.shopDao(), prefs)

        if (location != null) {
            shopRepo.refreshNearbyShopsIfNeeded(location.latitude, location.longitude, forceRefresh = false)
        }

        val shops = shopRepo.getAllShopsOnce()
        val unpurchased = db.groceryDao().observeAllUnpurchasedItems().first()
        GeofenceManager.syncGeofences(
            context = context,
            shops = shops,
            unpurchasedItems = unpurchased,
            userLat = location?.latitude,
            userLng = location?.longitude,
            prefs = prefs
        )

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "geofence_periodic_refresh"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<GeofenceRefreshWorker>(
                6, TimeUnit.HOURS
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
