package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.DailyStats
import com.example.model.Product
import com.example.model.StockMovement

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val sku: String,
    val shortName: String,
    val fullName: String,
    val category: String,
    val iconKey: String,
    val stock: Long,
    val minStock: Long,
    val maxCapacity: Long,
    val salePrice: Double,
    val costPrice: Double,
    val soldUnits: Long,
    val revenueTotal: Double,
    val profitTotal: Double
) {
    fun toDomain(): Product = Product(
        id = id,
        sku = sku,
        shortName = shortName,
        fullName = fullName,
        category = category,
        iconKey = iconKey,
        stock = stock,
        minStock = minStock,
        maxCapacity = maxCapacity,
        salePrice = salePrice,
        costPrice = costPrice,
        soldUnits = soldUnits,
        revenueTotal = revenueTotal,
        profitTotal = profitTotal
    )
}

@Entity(tableName = "movements")
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val productId: String,
    val productName: String,
    val type: String,
    val label: String,
    val timeLabel: String,
    val quantityDelta: Long,
    val amount: Double,
    val profit: Double,
    val createdAtMillis: Long
) {
    fun toDomain(): StockMovement = StockMovement(
        id = id.toString(),
        productId = productId,
        productName = productName,
        type = type,
        label = label,
        timeLabel = timeLabel,
        quantityDelta = quantityDelta,
        amount = amount,
        profit = profit,
        createdAtMillis = createdAtMillis
    )
}

@Entity(tableName = "daily_stats")
data class DailyStatsEntity(
    @PrimaryKey val id: String = "today",
    val salesTotal: Double,
    val profitTotal: Double,
    val purchaseOrdersCount: Long,
    val purchasesTotal: Double,
    val slot9: Double,
    val slot12: Double,
    val slot15: Double,
    val slot18: Double
) {
    fun toDomain(): DailyStats = DailyStats(
        id = id,
        salesTotal = salesTotal,
        profitTotal = profitTotal,
        purchaseOrdersCount = purchaseOrdersCount,
        purchasesTotal = purchasesTotal,
        slot9 = slot9,
        slot12 = slot12,
        slot15 = slot15,
        slot18 = slot18
    )
}
