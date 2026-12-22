package com.example.data

import com.example.model.MovementType
import com.example.report.ReportCalculator
import com.example.report.ReportPeriod
import com.example.model.Product
import com.example.model.StockMovement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class SeedDataTest {

    private val zone = TimeZone.getTimeZone("America/Guayaquil")

    /** A Wednesday at 15:00 local time, so "today" has a realistic partial day. */
    private val now = Calendar.getInstance(zone).apply {
        clear(); set(2026, Calendar.MARCH, 11, 15, 0, 0)
    }.timeInMillis

    private val bundle = SeedData.build(now, zone)

    @Test
    fun `has a rich catalog with unique ids and skus`() {
        val products = bundle.products
        assertTrue(products.size >= 25)
        assertEquals(products.size, products.map { it.id }.toSet().size)
        assertEquals(products.size, products.map { it.sku }.toSet().size)
        assertTrue(products.map { it.category }.toSet().size >= 10)
        assertTrue(products.all { it.salePrice > it.costPrice && it.costPrice > 0.0 })
    }

    @Test
    fun `stock and sales totals agree with the movement history`() {
        val byProduct = bundle.movements.groupBy { it.productId }
        bundle.products.forEach { p ->
            val list = byProduct[p.id].orEmpty()
            assertEquals("stock of ${p.id}", list.sumOf { it.quantityDelta }, p.stock)
            assertTrue("negative stock for ${p.id}", p.stock >= 0)
            val sales = list.filter {
                it.type == MovementType.VOICE_SALE.name || it.type == MovementType.COUNTER_SALE.name
            }
            assertEquals("sold units of ${p.id}", sales.sumOf { -it.quantityDelta }, p.soldUnits)
            assertEquals("revenue of ${p.id}", sales.sumOf { it.amount }, p.revenueTotal, 0.05)
            assertEquals("profit of ${p.id}", sales.sumOf { it.profit }, p.profitTotal, 0.05)
        }
    }

    @Test
    fun `history spans two months and never reaches into the future`() {
        val times = bundle.movements.map { it.createdAtMillis }
        assertTrue(times.all { it <= now })
        val spanDays = (times.max() - times.min()) / 86_400_000L
        assertTrue("span was $spanDays days", spanDays >= 59)
        assertEquals(times.sorted(), times)
    }

    @Test
    fun `alerts have content and some products are well stocked`() {
        val low = bundle.products.filter { it.stock <= it.minStock }
        assertTrue("low stock count ${low.size}", low.size in 4..12)
        assertTrue(bundle.products.any { it.stock == 0L })
        assertTrue(bundle.products.count { it.stock > it.minStock } >= 15)
    }

    @Test
    fun `reports have data in every period and enough categories to group`() {
        val products = bundle.products.map {
            Product(id = it.id, fullName = it.fullName, category = it.category, stock = it.stock, minStock = it.minStock)
        }
        val movements = bundle.movements.map {
            StockMovement(
                productId = it.productId, type = it.type, quantityDelta = it.quantityDelta,
                amount = it.amount, profit = it.profit, createdAtMillis = it.createdAtMillis
            )
        }
        ReportPeriod.entries.filter { it != ReportPeriod.ALL }.forEach { period ->
            val s = ReportCalculator.summarize(period, movements, products, now, zone)
            assertTrue("no sales in $period", s.sales > 0.0)
            assertTrue("no profit in $period", s.profit > 0.0)
            assertTrue("no comparison for $period", s.salesVariationPercent != null)
        }
        val month = ReportCalculator.summarize(ReportPeriod.MONTH, movements, products, now, zone)
        assertEquals(7, month.categories.size)
        assertTrue(month.categories.last().isOthers)
        val rows = ReportCalculator.productRows(ReportPeriod.WEEK, movements, products, now, zone)
        assertTrue(rows.first().isBestSeller)
    }

    @Test
    fun `daily stats match today's movements`() {
        val todayStart = ReportCalculator.startOfDay(now, zone)
        val sales = bundle.movements.filter {
            it.createdAtMillis >= todayStart &&
                (it.type == MovementType.VOICE_SALE.name || it.type == MovementType.COUNTER_SALE.name)
        }
        assertTrue(sales.isNotEmpty())
        assertEquals(sales.sumOf { it.amount }, bundle.stats.salesTotal, 0.05)
        assertEquals(
            bundle.stats.salesTotal,
            bundle.stats.slot9 + bundle.stats.slot12 + bundle.stats.slot15 + bundle.stats.slot18,
            0.05
        )
    }

    @Test
    fun `generation is deterministic`() {
        assertEquals(bundle, SeedData.build(now, zone))
    }
}
