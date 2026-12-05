package com.smartgrocery.reminder.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.smartgrocery.reminder.MainActivity
import com.smartgrocery.reminder.R

object ReminderNotificationManager {

    private const val CHANNEL_ID = "shop_reminders"
    private const val CHANNEL_NAME = "Nearby Shop Reminders"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts you with matching grocery items when you are near a shop."
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun sendShopReminder(
        context: Context,
        shopId: String,
        shopName: String,
        itemNames: List<String>
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            shopId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bullets = itemNames.take(6).joinToString(separator = "\n") { "• $it" }
        val extraCount = (itemNames.size - 6).coerceAtLeast(0)
        val bodyText = if (extraCount > 0) {
            "Items you might find here:\n$bullets\n+ $extraCount more"
        } else {
            "Items you might find here:\n$bullets"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_map)
            .setContentTitle("You're near $shopName!")
            .setContentText("Don't forget: ${itemNames.take(3).joinToString(", ")}")
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(shopId.hashCode(), notification)
    }

    fun sendPreviewNotification(context: Context) {
        sendShopReminder(
            context = context,
            shopId = "preview_sample",
            shopName = "Lotus's (Sample Preview)",
            itemNames = listOf("Milk", "Eggs", "Bread")
        )
    }
}
