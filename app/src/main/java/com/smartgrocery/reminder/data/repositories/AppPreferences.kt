package com.smartgrocery.reminder.data.repositories

import android.content.Context
import android.content.SharedPreferences

/**
 * Lightweight on-device settings storage for reminders, radius, cooldown, and cache timestamps.
 */
class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("smart_grocery_prefs", Context.MODE_PRIVATE)

    var remindersEnabled: Boolean
        get() = prefs.getBoolean(KEY_REMINDERS_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_REMINDERS_ENABLED, value).apply()

    var pausedUntilMillis: Long
        get() = prefs.getLong(KEY_PAUSED_UNTIL, 0L)
        set(value) = prefs.edit().putLong(KEY_PAUSED_UNTIL, value).apply()

    var triggerRadiusMeters: Float
        get() = prefs.getFloat(KEY_RADIUS_METERS, 200f)
        set(value) = prefs.edit().putFloat(KEY_RADIUS_METERS, value).apply()

    var cooldownHours: Int
        get() = prefs.getInt(KEY_COOLDOWN_HOURS, 6)
        set(value) = prefs.edit().putInt(KEY_COOLDOWN_HOURS, value).apply()

    var lastRefreshLat: Double
        get() = Double.fromBits(prefs.getLong(KEY_LAST_LAT, java.lang.Double.doubleToRawLongBits(0.0)))
        set(value) = prefs.edit().putLong(KEY_LAST_LAT, java.lang.Double.doubleToRawLongBits(value)).apply()

    var lastRefreshLng: Double
        get() = Double.fromBits(prefs.getLong(KEY_LAST_LNG, java.lang.Double.doubleToRawLongBits(0.0)))
        set(value) = prefs.edit().putLong(KEY_LAST_LNG, java.lang.Double.doubleToRawLongBits(value)).apply()

    var lastRefreshTimeMillis: Long
        get() = prefs.getLong(KEY_LAST_REFRESH_TIME, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_REFRESH_TIME, value).apply()

    var activeGeofenceCount: Int
        get() = prefs.getInt(KEY_ACTIVE_GEOFENCES, 0)
        set(value) = prefs.edit().putInt(KEY_ACTIVE_GEOFENCES, value).apply()

    var themeMode: String
        get() = prefs.getString(KEY_THEME_MODE, THEME_SYSTEM) ?: THEME_SYSTEM
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value).apply()

    fun isCurrentlyPaused(): Boolean {
        return pausedUntilMillis > System.currentTimeMillis()
    }

    companion object {
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"

        private const val KEY_REMINDERS_ENABLED = "reminders_enabled"
        private const val KEY_PAUSED_UNTIL = "paused_until"
        private const val KEY_RADIUS_METERS = "radius_meters"
        private const val KEY_COOLDOWN_HOURS = "cooldown_hours"
        private const val KEY_LAST_LAT = "last_lat"
        private const val KEY_LAST_LNG = "last_lng"
        private const val KEY_LAST_REFRESH_TIME = "last_refresh_time"
        private const val KEY_ACTIVE_GEOFENCES = "active_geofences"
        private const val KEY_THEME_MODE = "theme_mode"
    }
}
