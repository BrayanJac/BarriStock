package com.example.report

import com.example.model.MovementType
import com.example.model.Product
import com.example.model.StockMovement
import java.util.Calendar
import java.util.TimeZone

enum class ReportPeriod(val label: String) {
    TODAY("Hoy"),
    WEEK("7 días"),
    MONTH("30 días"),
    ALL("Todo");

    /** The daily report has no "all time" view; it falls back to the last 30 days. */
    val forSummary: ReportPeriod get() = if (this == ALL) MONTH else this
}

data class ChartBucket(val label: String, val value: Double)

data class CategorySlice(
    val name: String,
    val amount: Double,
    val fraction: Float,
    val isOthers: Boolean = false,
    /** How many categories were merged into this slice (only for "Otros"). */
    val groupedCount: Int = 0
)

data class ReportSummary(
    val period: ReportPeriod,
    val sales: Double,
    val profit: Double,
    val purchasesCost: Double,
    val purchasesUnits: Long,
    val unitsSold: Long,
    /** Null when the previous equivalent period had no sales, so no comparison can be made. */
    val salesVariationPercent: Int?,
    val profitVariationPercent: Int?,
    val buckets: List<ChartBucket>,
    val categories: List<CategorySlice>
)

data class ProductReportRow(
    val product: Product,
    val unitsSold: Long,
    val revenue: Double,
    val profit: Double,
    val isBestSeller: Boolean
)

data class ReportData(
    val period: ReportPeriod,
    val summary: ReportSummary,
    val productRows: List<ProductReportRow>
)

/**
 * Builds every report figure from the movement history. Pure and clock-free: callers pass `now`
 * and the time zone, so it is easy to test. Uses [Calendar] because minSdk 24 has no java.time.
 */
object ReportCalculator {

    const val MAX_CATEGORY_SLICES = 7
    const val UNCATEGORIZED = "Sin categoría"
    const val OTHERS = "Otros"

    private val HOUR_SLOTS = listOf(
        0 to "<9",
        9 to "9–12",
        12 to "12–15",
        15 to "15–18",
        18 to "18+"
    )
    private val WEEKDAY_INITIALS = mapOf(
        Calendar.MONDAY to "L", Calendar.TUESDAY to "M", Calendar.WEDNESDAY to "X",
        Calendar.THURSDAY to "J", Calendar.FRIDAY to "V", Calendar.SATURDAY to "S",
        Calendar.SUNDAY to "D"
    )

    private fun days(period: ReportPeriod): Int = when (period) {
        ReportPeriod.TODAY -> 1
        ReportPeriod.WEEK -> 7
        ReportPeriod.MONTH, ReportPeriod.ALL -> 30
    }

    fun startOfDay(millis: Long, zone: TimeZone, daysBack: Int = 0): Long {
        val c = Calendar.getInstance(zone)
        c.timeInMillis = millis
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        c.add(Calendar.DAY_OF_YEAR, -daysBack)
        return c.timeInMillis
    }

    /** Start (inclusive) of the current range of [period]. */
    fun currentStart(period: ReportPeriod, now: Long, zone: TimeZone): Long =
        startOfDay(now, zone, days(period.forSummary) - 1)

    /** Earliest timestamp needed to compute [period] plus its previous equivalent period. */
    fun queryStart(period: ReportPeriod, now: Long, zone: TimeZone): Long =
        startOfDay(now, zone, days(period.forSummary) * 2 - 1)

    fun build(
        period: ReportPeriod,
        movements: List<StockMovement>,
        products: List<Product>,
        now: Long,
        zone: TimeZone
    ): ReportData = ReportData(
        period = period,
        summary = summarize(period.forSummary, movements, products, now, zone),
        productRows = productRows(period, movements, products, now, zone)
    )

    fun summarize(
        period: ReportPeriod,
        movements: List<StockMovement>,
        products: List<Product>,
        now: Long,
        zone: TimeZone
    ): ReportSummary {
        val period = period.forSummary
        val n = days(period)
        val start = currentStart(period, now, zone)
        val end = startOfDay(now, zone, -1) // start of tomorrow (exclusive)
        val prevStart = startOfDay(now, zone, n * 2 - 1)

        val current = movements.filter { it.createdAtMillis in start until end }
        val previous = movements.filter { it.createdAtMillis in prevStart until start }

        val currentSales = current.filter { it.isSale() }
        val previousSales = previous.filter { it.isSale() }
        val sales = currentSales.sumOf { it.amount }
        val profit = currentSales.sumOf { it.profit }
        val purchases = current.filter { it.movementType == MovementType.PURCHASE }

        return ReportSummary(
            period = period,
            sales = sales,
            profit = profit,
            purchasesCost = purchases.sumOf { it.amount },
            purchasesUnits = purchases.sumOf { it.quantityDelta },
            unitsSold = currentSales.sumOf { -it.quantityDelta },
            salesVariationPercent = variationPercent(sales, previousSales.sumOf { it.amount }),
            profitVariationPercent = variationPercent(profit, previousSales.sumOf { it.profit }),
            buckets = if (period == ReportPeriod.TODAY) {
                hourBuckets(currentSales, zone)
            } else {
                dayBuckets(currentSales, n, now, zone)
            },
            categories = categorySlices(currentSales, products)
        )
    }

    fun productRows(
        period: ReportPeriod,
        movements: List<StockMovement>,
        products: List<Product>,
        now: Long,
        zone: TimeZone
    ): List<ProductReportRow> {
        val rows = if (period == ReportPeriod.ALL) {
            products.map {
                ProductReportRow(it, it.soldUnits, it.revenueTotal, it.profitTotal, false)
            }
        } else {
            val start = currentStart(period, now, zone)
            val end = startOfDay(now, zone, -1)
            val sales = movements
                .filter { it.isSale() && it.createdAtMillis in start until end }
                .groupBy { it.productId }
            products.map { p ->
                val list = sales[p.id].orEmpty()
                ProductReportRow(
                    product = p,
                    unitsSold = list.sumOf { -it.quantityDelta },
                    revenue = list.sumOf { it.amount },
                    profit = list.sumOf { it.profit },
                    isBestSeller = false
                )
            }
        }
        val sorted = rows.sortedWith(
            compareByDescending<ProductReportRow> { it.unitsSold }
                .thenByDescending { it.revenue }
                .thenBy { it.product.fullName.lowercase() }
        )
        return sorted.mapIndexed { index, row ->
            row.copy(isBestSeller = index == 0 && row.unitsSold > 0)
        }
    }

    fun variationPercent(current: Double, previous: Double): Int? =
        if (previous <= 0.0) null else Math.round((current - previous) / previous * 100.0).toInt()

    private fun StockMovement.isSale() =
        movementType == MovementType.VOICE_SALE || movementType == MovementType.COUNTER_SALE

    private fun hourBuckets(sales: List<StockMovement>, zone: TimeZone): List<ChartBucket> {
        val totals = DoubleArray(HOUR_SLOTS.size)
        val c = Calendar.getInstance(zone)
        for (m in sales) {
            c.timeInMillis = m.createdAtMillis
            val hour = c.get(Calendar.HOUR_OF_DAY)
            val slot = HOUR_SLOTS.indexOfLast { hour >= it.first }
            totals[slot] += m.amount
        }
        return HOUR_SLOTS.mapIndexed { i, (_, label) -> ChartBucket(label, totals[i]) }
    }

    private fun dayBuckets(
        sales: List<StockMovement>,
        n: Int,
        now: Long,
        zone: TimeZone
    ): List<ChartBucket> {
        val starts = (0 until n).map { startOfDay(now, zone, n - 1 - it) }
        val totals = DoubleArray(n)
        for (m in sales) {
            val idx = starts.indexOfLast { m.createdAtMillis >= it }
            if (idx >= 0) totals[idx] += m.amount
        }
        val c = Calendar.getInstance(zone)
        return starts.mapIndexed { i, s ->
            c.timeInMillis = s
            val label = if (n <= 7) {
                WEEKDAY_INITIALS.getValue(c.get(Calendar.DAY_OF_WEEK))
            } else {
                c.get(Calendar.DAY_OF_MONTH).toString()
            }
            ChartBucket(label, totals[i])
        }
    }

    private fun categorySlices(sales: List<StockMovement>, products: List<Product>): List<CategorySlice> {
        val categoryById = products.associate { it.id to it.category.ifBlank { UNCATEGORIZED } }
        val byCategory = sales
            .groupBy { categoryById[it.productId] ?: UNCATEGORIZED }
            .map { (name, list) -> name to list.sumOf { it.amount } }
            .filter { it.second > 0.0 }
            .sortedByDescending { it.second }
        val total = byCategory.sumOf { it.second }
        if (total <= 0.0) return emptyList()

        fun slice(name: String, amount: Double, others: Boolean = false, grouped: Int = 0) =
            CategorySlice(name, amount, (amount / total).toFloat(), others, grouped)

        if (byCategory.size <= MAX_CATEGORY_SLICES) {
            return byCategory.map { slice(it.first, it.second) }
        }
        val visible = byCategory.take(MAX_CATEGORY_SLICES - 1)
        val rest = byCategory.drop(MAX_CATEGORY_SLICES - 1)
        return visible.map { slice(it.first, it.second) } +
            slice(OTHERS, rest.sumOf { it.second }, others = true, grouped = rest.size)
    }
}
