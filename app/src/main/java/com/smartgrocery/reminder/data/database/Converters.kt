package com.smartgrocery.reminder.data.database

import androidx.room.TypeConverter

/**
 * Converts a List<String> (like shop categories) to a single String for SQLite storage and back.
 */
class Converters {
    @TypeConverter
    fun fromStringList(list: List<String>): String {
        return list.joinToString(separator = "||")
    }

    @TypeConverter
    fun toStringList(data: String): List<String> {
        if (data.isBlank()) return emptyList()
        return data.split("||").map { it.trim() }.filter { it.isNotEmpty() }
    }
}
