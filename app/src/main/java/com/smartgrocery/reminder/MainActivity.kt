package com.smartgrocery.reminder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.smartgrocery.reminder.ui.navigation.AppNavigation
import com.smartgrocery.reminder.ui.theme.SmartGroceryReminderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartGroceryReminderTheme {
                AppNavigation()
            }
        }
    }
}
