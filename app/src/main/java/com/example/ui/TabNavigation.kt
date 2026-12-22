package com.example.ui

import androidx.navigation.NavController
import com.example.ui.components.NavTab

/**
 * Navigates to a bottom-bar tab.
 *
 * The current route is read from the [NavController] at call time (never from a value captured
 * during composition) so a stale click handler cannot make us think we are already on the target.
 *
 * Inventory is the start destination, so the stack is always `[inventory]` or `[inventory, tab]`:
 * switching to Inventory pops back to it, and any other tab replaces whatever sits above it.
 */
fun NavController.navigateToTab(tab: NavTab) {
    when (tab) {
        NavTab.VOICE_SALE -> {
            if (currentRoute() != BarriStockRoutes.VOICE_SALE) {
                navigate(BarriStockRoutes.VOICE_SALE) { launchSingleTop = true }
            }
        }
        NavTab.ACCOUNT -> navigateToTabRoot(BarriStockRoutes.ACCOUNT)
        NavTab.INVENTORY -> {
            if (currentRoute() != BarriStockRoutes.INVENTORY &&
                !popBackStack(BarriStockRoutes.INVENTORY, inclusive = false)
            ) {
                navigate(BarriStockRoutes.INVENTORY) { launchSingleTop = true }
            }
        }
        NavTab.PURCHASES -> navigateToTabRoot(BarriStockRoutes.PURCHASES)
        NavTab.REPORTS -> navigateToTabRoot(BarriStockRoutes.DAILY_REPORT)
    }
}

private fun NavController.navigateToTabRoot(route: String) {
    if (currentRoute() == route) return
    navigate(route) {
        popUpTo(BarriStockRoutes.INVENTORY) { inclusive = false }
        launchSingleTop = true
    }
}

fun NavController.currentRoute(): String? = currentBackStackEntry?.destination?.route
