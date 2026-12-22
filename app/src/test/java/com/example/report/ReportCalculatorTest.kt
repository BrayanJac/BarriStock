package com.example.report

import com.example.model.MovementType
import com.example.model.Product
import com.example.model.StockMovement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReportCalculatorTest {

    private val zone = TimeZone.getTimeZone("UTC")

    /** 2026-03-15 (Sunday) 14:00 UTC */
    private val now = at(2026, Calendar.MARCH, 15, 14)

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long {
        val c = Calendar.getInstance(zone)
        c.clear()
        c.set(year, month, day, hour, minute, 0)
        return c.timeInMillis
    }

    private fun daysAgo(days: Int, hour: Int) = at(2026, Calendar.MARCH, 15 - days, hour)

    private fun sale(
        productId: String,
        qty: Long,
        amount: Double,
        profit: Double,
        millis: Long,
        type: MovementType = MovementType.COUNTER_SALE
    ) = StockMovement(
        productId = productId, type = type.name, quantityDelta = -qty,
        amount = amount, profit = profit, createdAtMillis = millis
    )

    private fun purchase(productId: String, qty: Long, cost: Double, millis: Long) = StockMovement(
        productId = productId, type = MovementType.PURCHASE.name, quantityDelta = qty,
        amount = cost, createdAtMillis = millis
    )

    private val leche = Product(id = "leche", fullName = "Leche", category = "Lácteos", stock = 10, minStock = 5,
        soldUnits = 100, revenueTotal = 150.0, profitTotal = 45.0)
    private val pan = Product(id = "pan", fullName = "Pan", category = "Panadería", stock = 2, minStock = 6,
        soldUnits = 40, revenueTotal = 20.0, profitTotal = 6.0)

    @Test
    fun `today sums only today and ignores adjustments`() {
        val movements = listOf(
            sale("leche", 2, 3.0, 0.9, daysAgo(0, 10), MovementType.VOICE_SALE),
            sale("pan", 4, 2.0, 0.6, daysAgo(0, 19)),
            sale("leche", 9, 13.5, 4.0, daysAgo(1, 10)), // yesterday
            purchase("leche", 20, 21.0, daysAgo(0, 8)),
            StockMovement(productId = "leche", type = MovementType.ADJUSTMENT.name, quantityDelta = 5,
                createdAtMillis = daysAgo(0, 9))
        )
        val s = ReportCalculator.summarize(ReportPeriod.TODAY, movements, listOf(leche, pan), now, zone)

        assertEquals(5.0, s.sales, 0.001)
        assertEquals(1.5, s.profit, 0.001)
        assertEquals(6L, s.unitsSold)
        assertEquals(21.0, s.purchasesCost, 0.001)
        assertEquals(20L, s.purchasesUnits)
    }

    @Test
    fun `period boundaries are midnight local time`() {
        val justBeforeMidnight = at(2026, Calendar.MARCH, 14, 23, 59)
        val midnight = at(2026, Calendar.MARCH, 15, 0, 0)
        val movements = listOf(
            sale("leche", 1, 1.0, 0.3, justBeforeMidnight),
            sale("leche", 1, 2.0, 0.6, midnight)
        )
        val s = ReportCalculator.summarize(ReportPeriod.TODAY, movements, listOf(leche), now, zone)
        assertEquals(2.0, s.sales, 0.001)
        assertEquals(100, s.salesVariationPercent) // 2.0 today vs 1.0 yesterday
    }

    @Test
    fun `week covers 7 days including today and compares with previous 7`() {
        val movements = listOf(
            sale("leche", 1, 10.0, 3.0, daysAgo(0, 9)),
            sale("leche", 1, 10.0, 3.0, daysAgo(6, 9)),   // oldest day inside the week
            sale("leche", 1, 99.0, 9.0, daysAgo(7, 9)),   // previous week
            sale("leche", 1, 10.0, 2.0, daysAgo(13, 9)),  // previous week
            sale("leche", 1, 500.0, 50.0, daysAgo(14, 9)) // outside both ranges
        )
        val s = ReportCalculator.summarize(ReportPeriod.WEEK, movements, listOf(leche), now, zone)

        assertEquals(20.0, s.sales, 0.001)
        assertEquals(7, s.buckets.size)
        assertEquals("D", s.buckets.last().label) // 2026-03-15 is a Sunday
        assertEquals(10.0, s.buckets.first().value, 0.001)
        assertEquals(10.0, s.buckets.last().value, 0.001)
        // previous sales = 99 + 10 = 109 -> (20-109)/109 = -82%
        assertEquals(-82, s.salesVariationPercent)
    }

    @Test
    fun `month has 30 daily buckets`() {
        val s = ReportCalculator.summarize(ReportPeriod.MONTH, emptyList(), listOf(leche), now, zone)
        assertEquals(30, s.buckets.size)
        assertEquals("15", s.buckets.last().label)
    }

    @Test
    fun `today buckets group sales by hour slot`() {
        val movements = listOf(
            sale("leche", 1, 1.0, 0.1, daysAgo(0, 6)),   // <9
            sale("leche", 1, 2.0, 0.1, daysAgo(0, 9)),   // 9-12
            sale("leche", 1, 4.0, 0.1, daysAgo(0, 11)),  // 9-12
            sale("leche", 1, 8.0, 0.1, daysAgo(0, 13)),  // 12-15
            sale("leche", 1, 16.0, 0.1, daysAgo(0, 23))  // 18+
        )
        val b = ReportCalculator.summarize(ReportPeriod.TODAY, movements, listOf(leche), now, zone).buckets
        assertEquals(listOf("<9", "9–12", "12–15", "15–18", "18+"), b.map { it.label })
        assertEquals(listOf(1.0, 6.0, 8.0, 0.0, 16.0), b.map { it.value })
    }

    @Test
    fun `variation is null without previous sales`() {
        val s = ReportCalculator.summarize(
            ReportPeriod.TODAY, listOf(sale("leche", 1, 5.0, 1.0, daysAgo(0, 10))), listOf(leche), now, zone
        )
        assertNull(s.salesVariationPercent)
        assertNull(ReportCalculator.variationPercent(5.0, 0.0))
    }

    @Test
    fun `categories keep up to 7 and merge the rest into Otros`() {
        val products = (1..9).map { Product(id = "p$it", fullName = "P$it", category = "Cat$it") }
        val movements = (1..9).map { sale("p$it", 1, it.toDouble(), 0.0, daysAgo(0, 10)) }
        val slices = ReportCalculator.summarize(ReportPeriod.TODAY, movements, products, now, zone).categories

        assertEquals(7, slices.size)
        assertEquals(listOf("Cat9", "Cat8", "Cat7", "Cat6", "Cat5", "Cat4"), slices.take(6).map { it.name })
        val others = slices.last()
        assertTrue(others.isOthers)
        assertEquals("Otros", others.name)
        assertEquals(3, others.groupedCount)
        assertEquals(1.0 + 2.0 + 3.0, others.amount, 0.001)
        assertEquals(1.0, slices.sumOf { it.fraction.toDouble() }, 0.001)
    }

    @Test
    fun `seven or fewer categories are all shown`() {
        val products = (1..7).map { Product(id = "p$it", fullName = "P$it", category = "Cat$it") }
        val movements = (1..7).map { sale("p$it", 1, it.toDouble(), 0.0, daysAgo(0, 10)) }
        val slices = ReportCalculator.summarize(ReportPeriod.TODAY, movements, products, now, zone).categories
        assertEquals(7, slices.size)
        assertFalse(slices.any { it.isOthers })
    }

    @Test
    fun `sales of deleted products go to Sin categoria`() {
        val movements = listOf(sale("ghost", 1, 4.0, 1.0, daysAgo(0, 10)))
        val slices = ReportCalculator.summarize(ReportPeriod.TODAY, movements, listOf(leche), now, zone).categories
        assertEquals(listOf("Sin categoría"), slices.map { it.name })
    }

    @Test
    fun `product rows rank by units and flag only the best seller`() {
        val movements = listOf(
            sale("leche", 2, 3.0, 0.9, daysAgo(0, 10)),
            sale("pan", 6, 3.0, 0.9, daysAgo(0, 11)),
            sale("leche", 50, 75.0, 20.0, daysAgo(3, 10)) // not today
        )
        val rows = ReportCalculator.productRows(ReportPeriod.TODAY, movements, listOf(leche, pan), now, zone)
        assertEquals(listOf("pan", "leche"), rows.map { it.product.id })
        assertEquals(listOf(true, false), rows.map { it.isBestSeller })
        assertTrue(rows.first().product.isLowStock)
    }

    @Test
    fun `all period uses product accumulators and no best seller without sales`() {
        val rows = ReportCalculator.productRows(ReportPeriod.ALL, emptyList(), listOf(pan, leche), now, zone)
        assertEquals(listOf("leche", "pan"), rows.map { it.product.id })
        assertEquals(100L, rows.first().unitsSold)
        assertTrue(rows.first().isBestSeller)

        val none = ReportCalculator.productRows(ReportPeriod.TODAY, emptyList(), listOf(pan, leche), now, zone)
        assertFalse(none.any { it.isBestSeller })
    }

    @Test
    fun `query start reaches the previous equivalent period`() {
        assertEquals(daysAgo(1, 0), ReportCalculator.queryStart(ReportPeriod.TODAY, now, zone))
        assertEquals(daysAgo(13, 0), ReportCalculator.queryStart(ReportPeriod.WEEK, now, zone))
        assertEquals(daysAgo(59, 0), ReportCalculator.queryStart(ReportPeriod.MONTH, now, zone))
        assertEquals(daysAgo(59, 0), ReportCalculator.queryStart(ReportPeriod.ALL, now, zone))
    }
}
