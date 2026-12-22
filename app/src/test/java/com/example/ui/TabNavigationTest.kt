package com.example.ui

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.NavTab
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TabNavigationTest {

    @get:Rule
    val rule = createComposeRule()

    private lateinit var nav: NavHostController

    @Before
    fun setUp() {
        rule.setContent {
            nav = rememberNavController()
            NavHost(nav, startDestination = BarriStockRoutes.INVENTORY) {
                composable(BarriStockRoutes.INVENTORY) { Text("inventory") }
                composable(BarriStockRoutes.ACCOUNT) { Text("account") }
                composable(BarriStockRoutes.PRODUCT_DETAIL) { Text("detail") }
                composable(BarriStockRoutes.VOICE_SALE) { Text("voice") }
                composable(BarriStockRoutes.PURCHASES) { Text("purchases") }
                composable(BarriStockRoutes.ALERTS) { Text("alerts") }
                composable(BarriStockRoutes.DAILY_REPORT) { Text("daily") }
                composable(BarriStockRoutes.PRODUCT_REPORT) { Text("product report") }
            }
        }
    }

    private fun tab(tab: NavTab) {
        rule.runOnUiThread { nav.navigateToTab(tab) }
        rule.waitForIdle()
    }

    private fun go(route: String) {
        rule.runOnUiThread { nav.navigate(route) }
        rule.waitForIdle()
    }

    private fun route() = nav.currentRoute()
    private fun stack() = nav.currentBackStack.value.mapNotNull { it.destination.route }
        .filterNot { it.startsWith("graph") }

    @Test
    fun `inventory to purchases and back to inventory`() {
        tab(NavTab.PURCHASES)
        assertEquals(BarriStockRoutes.PURCHASES, route())
        tab(NavTab.INVENTORY)
        assertEquals(BarriStockRoutes.INVENTORY, route())
        assertEquals(listOf(BarriStockRoutes.INVENTORY), stack())
    }

    @Test
    fun `cycling through every tab always reaches the tapped one`() {
        val sequence = listOf(
            NavTab.PURCHASES to BarriStockRoutes.PURCHASES,
            NavTab.REPORTS to BarriStockRoutes.DAILY_REPORT,
            NavTab.INVENTORY to BarriStockRoutes.INVENTORY,
            NavTab.REPORTS to BarriStockRoutes.DAILY_REPORT,
            NavTab.PURCHASES to BarriStockRoutes.PURCHASES,
            NavTab.INVENTORY to BarriStockRoutes.INVENTORY,
            NavTab.PURCHASES to BarriStockRoutes.PURCHASES,
            NavTab.REPORTS to BarriStockRoutes.DAILY_REPORT,
            NavTab.INVENTORY to BarriStockRoutes.INVENTORY
        )
        sequence.forEach { (t, expected) ->
            tab(t)
            assertEquals(expected, route())
        }
    }

    @Test
    fun `tab stack never grows beyond inventory plus one`() {
        tab(NavTab.PURCHASES)
        tab(NavTab.REPORTS)
        tab(NavTab.PURCHASES)
        assertEquals(listOf(BarriStockRoutes.INVENTORY, BarriStockRoutes.PURCHASES), stack())
    }

    @Test
    fun `inventory tab from product detail returns to inventory list`() {
        go(BarriStockRoutes.productDetail("p1"))
        tab(NavTab.PURCHASES) // "Reabastecer" flow
        tab(NavTab.INVENTORY)
        assertEquals(BarriStockRoutes.INVENTORY, route())
        assertEquals(listOf(BarriStockRoutes.INVENTORY), stack())
    }

    @Test
    fun `reports tab from product report goes to daily report`() {
        tab(NavTab.REPORTS)
        go(BarriStockRoutes.PRODUCT_REPORT)
        tab(NavTab.REPORTS)
        assertEquals(BarriStockRoutes.DAILY_REPORT, route())
    }

    @Test
    fun `tabs work from alerts and voice sale`() {
        go(BarriStockRoutes.ALERTS)
        tab(NavTab.PURCHASES)
        assertEquals(BarriStockRoutes.PURCHASES, route())
        tab(NavTab.VOICE_SALE)
        assertEquals(BarriStockRoutes.VOICE_SALE, route())
        rule.runOnUiThread { nav.popBackStack() }
        rule.waitForIdle()
        assertEquals(BarriStockRoutes.PURCHASES, route())
        tab(NavTab.INVENTORY)
        assertEquals(BarriStockRoutes.INVENTORY, route())
    }

    @Test
    fun `account tab is reachable from every tab and returns to inventory`() {
        listOf(NavTab.PURCHASES, NavTab.REPORTS, NavTab.INVENTORY).forEach { from ->
            tab(from)
            tab(NavTab.ACCOUNT)
            assertEquals(BarriStockRoutes.ACCOUNT, route())
            assertEquals(listOf(BarriStockRoutes.INVENTORY, BarriStockRoutes.ACCOUNT), stack())
            tab(NavTab.INVENTORY)
            assertEquals(BarriStockRoutes.INVENTORY, route())
        }
    }
}
