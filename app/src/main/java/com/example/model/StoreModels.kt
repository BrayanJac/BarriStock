package com.example.model

data class Product(
    val id: String = "",
    val sku: String = "",
    val shortName: String = "",
    val fullName: String = "",
    val category: String = "",
    val iconKey: String = "store",
    val stock: Long = 0L,
    val minStock: Long = 6L,
    val maxCapacity: Long = 25L,
    val salePrice: Double = 0.0,
    val costPrice: Double = 0.0,
    val soldUnits: Long = 0L,
    val revenueTotal: Double = 0.0,
    val profitTotal: Double = 0.0
) {
    val isLowStock: Boolean
        get() = stock <= minStock

    val statusLabel: String
        get() = when {
            stock <= minStock -> "Bajo"
            stock >= maxCapacity * 0.7 -> "Óptimo"
            else -> "Bien"
        }

    val stockFraction: Float
        get() = if (maxCapacity <= 0L) 0f else (stock.toFloat() / maxCapacity.toFloat()).coerceIn(0.05f, 1f)

    val marginPercent: Int
        get() = if (salePrice <= 0.0) 0 else (((salePrice - costPrice) / salePrice) * 100.0).toInt()
}

data class StockMovement(
    val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val type: String = MovementType.COUNTER_SALE.name,
    val label: String = "",
    val timeLabel: String = "",
    val quantityDelta: Long = 0L,
    val amount: Double = 0.0,
    val profit: Double = 0.0,
    val createdAtMillis: Long = 0L
) {
    val movementType: MovementType
        get() = MovementType.fromRaw(type)
}

enum class MovementType {
    PURCHASE,
    VOICE_SALE,
    COUNTER_SALE,
    ADJUSTMENT;

    companion object {
        fun fromRaw(raw: String): MovementType =
            entries.firstOrNull { it.name == raw } ?: COUNTER_SALE
    }
}

data class DailyStats(
    val id: String = "today",
    val salesTotal: Double = 120.0,
    val profitTotal: Double = 35.0,
    val purchaseOrdersCount: Long = 3L,
    val purchasesTotal: Double = 85.0,
    val slot9: Double = 22.0,
    val slot12: Double = 30.0,
    val slot15: Double = 32.0,
    val slot18: Double = 36.0
)

data class DraftLineItem(
    val productId: String,
    val shortName: String,
    val iconKey: String,
    val unitPrice: Double,
    val unitCost: Double,
    val quantity: Int,
    val maxAvailable: Int
) {
    val lineTotal: Double get() = unitPrice * quantity
    val lineProfit: Double get() = (unitPrice - unitCost).coerceAtLeast(0.0) * quantity
}

data class PurchaseLineItem(
    val productId: String,
    val shortName: String,
    val iconKey: String,
    val unitCost: Double,
    val quantity: Int
) {
    val lineCost: Double get() = unitCost * quantity
}

enum class InventoryFilter {
    ALL,
    LOW_STOCK
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
