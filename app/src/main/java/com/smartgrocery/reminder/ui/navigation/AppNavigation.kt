package com.smartgrocery.reminder.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.smartgrocery.reminder.data.repositories.AppPreferences
import com.smartgrocery.reminder.ui.grocery.AddEditItemScreen
import com.smartgrocery.reminder.ui.grocery.GroceryListScreen
import com.smartgrocery.reminder.ui.grocery.GroceryViewModel
import com.smartgrocery.reminder.ui.home.HomeScreen
import com.smartgrocery.reminder.ui.nearby.AddEditShopScreen
import com.smartgrocery.reminder.ui.nearby.NearbyShopsScreen
import com.smartgrocery.reminder.ui.nearby.ShopViewModel
import com.smartgrocery.reminder.ui.settings.CategoryManagementScreen
import com.smartgrocery.reminder.ui.settings.LocationSettingsScreen
import com.smartgrocery.reminder.ui.settings.SettingsScreen
import com.smartgrocery.reminder.ui.theme.SmartGroceryReminderTheme

sealed class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Home : BottomNavTab("home", "Home", Icons.Default.Home)
    data object Lists : BottomNavTab("lists", "Lists", Icons.Default.List)
    data object Nearby : BottomNavTab("nearby", "Nearby", Icons.Default.Place)
    data object Settings : BottomNavTab("settings", "Settings", Icons.Default.Settings)
}

private const val ROUTE_ADD_EDIT_ITEM = "add_edit_item"
private const val ROUTE_ADD_EDIT_SHOP = "add_edit_shop"
private const val ROUTE_CATEGORIES = "categories"
private const val ROUTE_LOCATION_SETTINGS = "location_settings"

@Composable
fun AppNavigation(
    groceryViewModel: GroceryViewModel = viewModel(),
    shopViewModel: ShopViewModel = viewModel()
) {
    val navController = rememberNavController()
    val tabs = listOf(
        BottomNavTab.Home,
        BottomNavTab.Lists,
        BottomNavTab.Nearby,
        BottomNavTab.Settings
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = tabs.any { it.route == currentRoute }
    val themeMode by shopViewModel.themeMode.collectAsState()
    val useDarkTheme = when (themeMode) {
        AppPreferences.THEME_LIGHT -> false
        AppPreferences.THEME_DARK -> true
        else -> isSystemInDarkTheme()
    }

    SmartGroceryReminderTheme(darkTheme = useDarkTheme) {
        Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    val currentDestination = navBackStackEntry?.destination
                    tabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavTab.Home.route,
            modifier = Modifier.padding(innerPadding),
            // Navigation Compose's default is a 700 ms fade, which reads as lag.
            // Tab switches and back navigation get a brief, balanced cross-fade instead.
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 180)) },
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 140)) },
            popEnterTransition = { fadeIn(animationSpec = tween(durationMillis = 180)) },
            popExitTransition = { fadeOut(animationSpec = tween(durationMillis = 140)) }
        ) {
            composable(BottomNavTab.Home.route) {
                HomeScreen(
                    groceryViewModel = groceryViewModel,
                    shopViewModel = shopViewModel,
                    onNavigateToLists = {
                        navController.navigate(BottomNavTab.Lists.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToNearby = {
                        navController.navigate(BottomNavTab.Nearby.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToLocationSettings = {
                        navController.navigate(ROUTE_LOCATION_SETTINGS)
                    }
                )
            }
            composable(BottomNavTab.Lists.route) {
                GroceryListScreen(
                    viewModel = groceryViewModel,
                    onAddItemClick = { navController.navigate(ROUTE_ADD_EDIT_ITEM) },
                    onEditItemClick = { navController.navigate(ROUTE_ADD_EDIT_ITEM) }
                )
            }
            composable(BottomNavTab.Nearby.route) {
                NearbyShopsScreen(
                    shopViewModel = shopViewModel,
                    groceryViewModel = groceryViewModel,
                    onAddManualShop = { navController.navigate(ROUTE_ADD_EDIT_SHOP) },
                    onEditManualShop = { navController.navigate(ROUTE_ADD_EDIT_SHOP) }
                )
            }
            composable(BottomNavTab.Settings.route) {
                SettingsScreen(
                    themeMode = themeMode,
                    onThemeModeChange = { shopViewModel.updateThemeMode(it) },
                    onOpenCategories = { navController.navigate(ROUTE_CATEGORIES) },
                    onOpenLocationSettings = { navController.navigate(ROUTE_LOCATION_SETTINGS) }
                )
            }
            composable(ROUTE_ADD_EDIT_ITEM) {
                AddEditItemScreen(
                    viewModel = groceryViewModel,
                    shopViewModel = shopViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(ROUTE_ADD_EDIT_SHOP) {
                AddEditShopScreen(
                    shopViewModel = shopViewModel,
                    groceryViewModel = groceryViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(ROUTE_CATEGORIES) {
                CategoryManagementScreen(
                    viewModel = groceryViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(ROUTE_LOCATION_SETTINGS) {
                LocationSettingsScreen(
                    shopViewModel = shopViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
    }
}
