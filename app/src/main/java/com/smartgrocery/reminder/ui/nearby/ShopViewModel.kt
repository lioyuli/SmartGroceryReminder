package com.smartgrocery.reminder.ui.nearby

import android.annotation.SuppressLint
import android.util.Log
import android.app.Application
import android.location.Geocoder
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.smartgrocery.reminder.data.database.AppDatabase
import com.smartgrocery.reminder.data.database.NotificationHistoryEntity
import com.smartgrocery.reminder.data.database.ShopEntity
import com.smartgrocery.reminder.data.models.ShopDiscoveryException
import com.smartgrocery.reminder.data.repositories.AppPreferences
import com.smartgrocery.reminder.data.repositories.ShopRepository
import com.smartgrocery.reminder.location.geofencing.GeofenceManager
import com.smartgrocery.reminder.location.geofencing.GeofenceRefreshWorker
import com.smartgrocery.reminder.location.shops.OverpassShopClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

enum class LocationHealthState(val label: String, val detail: String) {
    ACTIVE_MONITORING(
        "Active Monitoring",
        "Monitoring nearby priority shops in the background."
    ),
    PAUSED(
        "Reminders Paused",
        "Location reminders are temporarily paused."
    ),
    PERMISSION_MISSING(
        "Permission Missing",
        "Grant Location permission so we can detect nearby shops."
    ),
    LOCATION_UNAVAILABLE(
        "Location Unavailable",
        "Turn on GPS/Location on your phone or refresh your position."
    ),
    SHOP_DATA_NEEDS_REFRESH(
        "Shop Data Needs Refresh",
        "Tap Refresh Nearby Shops to download stores around you."
    ),
    DISABLED(
        "Reminders Off",
        "Enable location-based reminders in Settings or on Home."
    )
}

class ShopViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    val prefs = AppPreferences(application)
    private val shopRepo = ShopRepository(db.shopDao(), prefs)

    val allShops: StateFlow<List<ShopEntity>> = shopRepo.allShops.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val recentHistory: StateFlow<List<NotificationHistoryEntity>> = shopRepo.recentHistory.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _userLat = MutableStateFlow<Double?>(null)
    val userLat: StateFlow<Double?> = _userLat.asStateFlow()

    private val _userLng = MutableStateFlow<Double?>(null)
    val userLng: StateFlow<Double?> = _userLng.asStateFlow()

    init {
        // Seed the last known position so shop cards can show m/km immediately
        // after launch, before a fresh GPS fix arrives.
        if (prefs.lastRefreshTimeMillis > 0L) {
            _userLat.value = prefs.lastRefreshLat
            _userLng.value = prefs.lastRefreshLng
        }
    }

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _editingShop = MutableStateFlow<ShopEntity?>(null)
    val editingShop: StateFlow<ShopEntity?> = _editingShop.asStateFlow()

    private val _remindersEnabled = MutableStateFlow(prefs.remindersEnabled)
    val remindersEnabled: StateFlow<Boolean> = _remindersEnabled.asStateFlow()

    private val _pausedUntilMillis = MutableStateFlow(prefs.pausedUntilMillis)
    val pausedUntilMillis: StateFlow<Long> = _pausedUntilMillis.asStateFlow()

    private val _triggerRadiusMeters = MutableStateFlow(prefs.triggerRadiusMeters)
    val triggerRadiusMeters: StateFlow<Float> = _triggerRadiusMeters.asStateFlow()

    private val _cooldownHours = MutableStateFlow(prefs.cooldownHours)
    val cooldownHours: StateFlow<Int> = _cooldownHours.asStateFlow()

    private val _activeGeofenceCount = MutableStateFlow(prefs.activeGeofenceCount)
    val activeGeofenceCount: StateFlow<Int> = _activeGeofenceCount.asStateFlow()

    private val _themeMode = MutableStateFlow(prefs.themeMode)
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    fun getLocationHealth(shopsCount: Int): LocationHealthState {
        val context = getApplication<Application>()
        if (!GeofenceManager.hasForegroundLocationPermission(context)) {
            return LocationHealthState.PERMISSION_MISSING
        }
        if (!_remindersEnabled.value) {
            return LocationHealthState.DISABLED
        }
        if (_pausedUntilMillis.value > System.currentTimeMillis()) {
            return LocationHealthState.PAUSED
        }
        if (shopsCount == 0 && prefs.lastRefreshTimeMillis == 0L) {
            return LocationHealthState.SHOP_DATA_NEEDS_REFRESH
        }
        if (_userLat.value == null && prefs.lastRefreshTimeMillis == 0L) {
            return LocationHealthState.LOCATION_UNAVAILABLE
        }
        return LocationHealthState.ACTIVE_MONITORING
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun startAddingShop() {
        _editingShop.value = null
    }

    fun startEditingShop(shop: ShopEntity) {
        _editingShop.value = shop
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocationOnce(): Pair<Double, Double>? {
        val context = getApplication<Application>()
        if (!GeofenceManager.hasForegroundLocationPermission(context)) return null
        val client = LocationServices.getFusedLocationProviderClient(context)
        val location = suspendCancellableCoroutine { cont ->
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener { loc -> cont.resume(loc) }
                .addOnFailureListener { cont.resume(null) }
        }
        if (location != null) {
            _userLat.value = location.latitude
            _userLng.value = location.longitude
            return location.latitude to location.longitude
        }
        return null
    }

    fun refreshLocationAndShops(forceRefresh: Boolean = true) {
        val context = getApplication<Application>()
        if (!GeofenceManager.hasForegroundLocationPermission(context)) {
            _statusMessage.value = "Please grant Location permission first."
            return
        }
        viewModelScope.launch {
            _isRefreshing.value = true
            val coords = fetchCurrentLocationOnce()
            if (coords == null) {
                _statusMessage.value = "Could not get GPS location. Make sure phone Location is turned on."
                _isRefreshing.value = false
                return@launch
            }
            val result = shopRepo.refreshNearbyShopsIfNeeded(coords.first, coords.second, forceRefresh)
            result.onSuccess { count ->
                _statusMessage.value = if (count > 0) {
                    "Found $count nearby shops."
                } else {
                    "Nearby shops are up to date."
                }
                syncGeofencesNow(coords.first, coords.second)
            }.onFailure { err ->
                Log.w("ShopViewModel", "Shop discovery failed", err)
                _statusMessage.value = when (err) {
                    is ShopDiscoveryException.RateLimited ->
                        "The shop service is busy right now. Showing saved and manual shops."
                    is ShopDiscoveryException.NoConnection ->
                        "No internet connection. Showing saved and manual shops."
                    is ShopDiscoveryException.Unavailable ->
                        "The shop service is unavailable right now. Showing saved and manual shops."
                    else ->
                        "Could not refresh shops. Showing saved and manual shops."
                }
            }
            _isRefreshing.value = false
        }
    }

    fun toggleFavourite(shop: ShopEntity) {
        viewModelScope.launch {
            shopRepo.toggleFavourite(shop)
            syncGeofencesNow(_userLat.value, _userLng.value)
        }
    }

    fun saveManualShop(
        existingId: String?,
        name: String,
        latitude: Double,
        longitude: Double,
        categories: List<String>,
        address: String,
        isFavourite: Boolean
    ) {
        viewModelScope.launch {
            shopRepo.saveManualShop(existingId, name, latitude, longitude, categories, address, isFavourite)
            _editingShop.value = null
            syncGeofencesNow(_userLat.value, _userLng.value)
        }
    }

    fun deleteShop(shop: ShopEntity) {
        viewModelScope.launch {
            shopRepo.deleteShop(shop)
            syncGeofencesNow(_userLat.value, _userLng.value)
        }
    }

    suspend fun findShopLocation(name: String, address: String): Pair<Double, Double>? {
        val query = listOf(name.trim(), address.trim()).filter { it.isNotEmpty() }.joinToString(" ")
        if (query.isBlank()) return null

        // 1. Try OpenStreetMap Photon search (great for shop names + local bias)
        val osmCoords = OverpassShopClient.searchShopCoordinates(query, _userLat.value, _userLng.value)
        if (osmCoords != null) return osmCoords

        // 2. Fallback to Android Geocoder (great for street addresses)
        return geocodeAddress(address.ifBlank { name })
    }

    suspend fun geocodeAddress(addressText: String): Pair<Double, Double>? = withContext(Dispatchers.IO) {
        if (addressText.isBlank()) return@withContext null
        try {
            val geocoder = Geocoder(getApplication(), Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocationName(addressText, 1) { list ->
                        val first = list.firstOrNull()
                        cont.resume(first?.let { it.latitude to it.longitude })
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val list = geocoder.getFromLocationName(addressText, 1)
                val first = list?.firstOrNull()
                first?.let { it.latitude to it.longitude }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        prefs.remindersEnabled = enabled
        _remindersEnabled.value = enabled
        val context = getApplication<Application>()
        if (enabled) {
            GeofenceRefreshWorker.schedule(context)
            viewModelScope.launch {
                val coords = fetchCurrentLocationOnce()
                syncGeofencesNow(coords?.first, coords?.second)
            }
        } else {
            GeofenceRefreshWorker.cancel(context)
            GeofenceManager.clearAllGeofences(context, prefs)
            _activeGeofenceCount.value = 0
        }
    }

    fun pauseRemindersForHours(hours: Int) {
        val until = System.currentTimeMillis() + hours * 60L * 60L * 1000L
        prefs.pausedUntilMillis = until
        _pausedUntilMillis.value = until
        GeofenceManager.clearAllGeofences(getApplication(), prefs)
        _activeGeofenceCount.value = 0
    }

    fun resumeReminders() {
        prefs.pausedUntilMillis = 0L
        _pausedUntilMillis.value = 0L
        viewModelScope.launch {
            syncGeofencesNow(_userLat.value, _userLng.value)
        }
    }

    fun updateTriggerRadius(meters: Float) {
        prefs.triggerRadiusMeters = meters
        _triggerRadiusMeters.value = meters
        viewModelScope.launch {
            syncGeofencesNow(_userLat.value, _userLng.value)
        }
    }

    fun updateCooldownHours(hours: Int) {
        prefs.cooldownHours = hours
        _cooldownHours.value = hours
    }

    fun updateThemeMode(mode: String) {
        prefs.themeMode = mode
        _themeMode.value = mode
    }

    fun clearNotificationHistory() {
        viewModelScope.launch {
            shopRepo.clearHistory()
        }
    }

    private suspend fun syncGeofencesNow(lat: Double?, lng: Double?) {
        val shops = shopRepo.getAllShopsOnce()
        val unpurchased = db.groceryDao().observeAllUnpurchasedItems().first()
        GeofenceManager.syncGeofences(
            context = getApplication(),
            shops = shops,
            unpurchasedItems = unpurchased,
            userLat = lat,
            userLng = lng,
            prefs = prefs
        )
        _activeGeofenceCount.value = prefs.activeGeofenceCount
    }
}
