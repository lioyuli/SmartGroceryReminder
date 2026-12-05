package com.smartgrocery.reminder.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ShopDao {

    @Query("SELECT * FROM shops ORDER BY isFavourite DESC, name ASC")
    fun observeAllShops(): Flow<List<ShopEntity>>

    @Query("SELECT * FROM shops")
    suspend fun getAllShops(): List<ShopEntity>

    @Query("SELECT * FROM shops WHERE id = :shopId LIMIT 1")
    suspend fun getShopById(shopId: String): ShopEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShops(shops: List<ShopEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShop(shop: ShopEntity)

    @Query("UPDATE shops SET isFavourite = :isFavourite WHERE id = :shopId")
    suspend fun setFavourite(shopId: String, isFavourite: Boolean)

    @Query("DELETE FROM shops WHERE isManual = 0 AND isFavourite = 0")
    suspend fun clearNonFavouriteOsmShops()

    @Delete
    suspend fun deleteShop(shop: ShopEntity)

    // --- Notification History & Cooldowns ---
    @Query("SELECT * FROM notification_history ORDER BY triggeredAt DESC LIMIT 50")
    fun observeRecentHistory(): Flow<List<NotificationHistoryEntity>>

    @Query("SELECT * FROM notification_history WHERE shopId = :shopId ORDER BY triggeredAt DESC LIMIT 1")
    suspend fun getLastNotificationForShop(shopId: String): NotificationHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: NotificationHistoryEntity)

    @Query("DELETE FROM notification_history")
    suspend fun clearHistory()
}
