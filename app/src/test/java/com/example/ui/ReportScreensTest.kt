package com.example.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.assertIsDisplayed
import com.example.model.MovementType
import com.example.model.Product
import com.example.model.StockMovement
import com.example.model.UiState
import com.example.report.ReportCalculator
import com.example.report.ReportData
import com.example.report.ReportPeriod
import com.example.ui.screens.DailyReportScreen
import com.example.ui.screens.ProductReportScreen
import com.example.ui.theme.BarriStockTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
// Tall screen so LazyColumn composes every item.
@Config(sdk = [36], qualifiers = "w411dp-h4000dp")
class ReportScreensTest {

    @get:Rule
    val rule = createComposeRule()

    private val zone = TimeZone.getDefault()
    private val now = System.currentTimeMillis()

    private val products = (1..9).map {
        Product(
            id = "p$it", fullName = "Producto $it", shortName = "P$it", category = "Cat$it",
            stock = if (it == 9) 1 else 20, minStock = 5, salePrice = 2.0, costPrice = 1.0
        )
    }

    private fun sale(productId: String, qty: Long) = StockMovement(
        productId = productId, type = MovementType.COUNTER_SALE.name, quantityDelta = -qty,
        amount = qty * 2.0, profit = qty * 1.0, createdAtMillis = now
    )

    private fun data(period: ReportPeriod): UiState<ReportData> {
        // p9 (low stock) is the best seller; every product sells at least 1 unit.
        val movements = products.mapIndexed { i, p -> sale(p.id, (i + 1).toLong()) }
        return UiState.Success(ReportCalculator.build(period, movements, products, now, zone))
    }

    @Test
    fun `daily report shows the three KPIs, charts and groups extra categories`() {
        rule.setContent {
            BarriStockTheme {
                DailyReportScreen(
                    state = data(ReportPeriod.TODAY),
                    onPeriodChange = {},
                    onOpenProductReport = {}
                )
            }
        }
        rule.onAllNodesWithText("Ventas").assertCountEquals(2) // KPI title + donut center
        rule.onNodeWithText("Ganancias").assertIsDisplayed()
        rule.onNodeWithText("Compras registradas").assertIsDisplayed()
        rule.onNodeWithText("Ventas por franja horaria").assertExists()
        rule.onNodeWithText("Ventas por categoría").assertExists()
        rule.onNodeWithText("Otros (3)").assertExists() // 9 categories -> 6 + Otros(3)
        rule.onNodeWithText("9 categorías").assertExists()
        rule.onNodeWithText("Top 5 productos").assertDoesNotExist()
    }

    @Test
    fun `week period uses the per day chart title`() {
        rule.setContent {
            BarriStockTheme {
                DailyReportScreen(
                    state = data(ReportPeriod.WEEK),
                    onPeriodChange = {},
                    onOpenProductReport = {}
                )
            }
        }
        rule.onNodeWithText("Ventas por día").assertExists()
    }

    @Test
    fun `product report puts the best seller first with a single badge`() {
        rule.setContent {
            BarriStockTheme {
                ProductReportScreen(
                    state = data(ReportPeriod.TODAY),
                    onPeriodChange = {},
                    onBackToSummary = {},
                    onProductClick = {}
                )
            }
        }
        // The card is clickable, which merges child semantics, so read the unmerged tree.
        rule.onAllNodesWithTag("best_seller_badge", useUnmergedTree = true).assertCountEquals(1)
        rule.onNodeWithText("Más vendido").assertExists()
    }

    @Test
    fun `product search filters the list`() {
        rule.setContent {
            BarriStockTheme {
                ProductReportScreen(
                    state = data(ReportPeriod.TODAY),
                    onPeriodChange = {},
                    onBackToSummary = {},
                    onProductClick = {}
                )
            }
        }
        rule.onNodeWithTag("report_product_search").performTextInput("producto 3")
        rule.onNodeWithTag("report_product_p3").assertExists()
        rule.onNodeWithTag("report_product_p4").assertDoesNotExist()
        rule.onNodeWithTag("report_product_search").performTextInput(" zzz")
        rule.onNode(hasText("Sin resultados", substring = true)).assertExists()
    }
}
