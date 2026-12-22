package com.example.data

import android.content.Context
import com.example.data.local.BarriStockDatabase
import com.example.data.local.DailyStatsEntity
import com.example.data.local.ProductEntity
import com.example.data.local.StockMovementEntity
import com.example.data.local.StoreDao
import com.example.model.DailyStats
import com.example.model.DraftLineItem
import com.example.model.MovementType
import com.example.model.Product
import com.example.model.PurchaseLineItem
import com.example.model.StockMovement
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

class BarriStockRepository(
    private val dao: StoreDao
) {
    constructor(context: Context) : this(
        BarriStockDatabase.getInstance(context.applicationContext).storeDao()
    )

    fun observeProducts(): Flow<List<Product>> =
        dao.observeProducts().map { list -> list.map { it.toDomain() } }

    fun observeMovements(): Flow<List<StockMovement>> =
        dao.observeMovements().map { list -> list.map { it.toDomain() } }

    fun observeMovementsSince(sinceMillis: Long): Flow<List<StockMovement>> =
        dao.observeMovementsSince(sinceMillis).map { list -> list.map { it.toDomain() } }

    fun observeDailyStats(): Flow<DailyStats?> =
        dao.observeDailyStats().map { it?.toDomain() }

    suspend fun ensureSeeded(): Result<Unit> = try {
        val now = System.currentTimeMillis()
        val seedProducts = listOf(
            ProductEntity(
                id = "prod_leche",
                sku = "SKU-001",
                shortName = "Leche",
                fullName = "Leche entera 1L",
                category = "Lácteos",
                iconKey = "milk",
                stock = 20L,
                minStock = 6L,
                maxCapacity = 25L,
                salePrice = 1.50,
                costPrice = 1.05,
                soldUnits = 32L,
                revenueTotal = 48.00,
                profitTotal = 14.40
            ),
            ProductEntity(
                id = "prod_arroz",
                sku = "SKU-002",
                shortName = "Arroz",
                fullName = "Arroz 1kg",
                category = "Granos",
                iconKey = "rice",
                stock = 10L,
                minStock = 5L,
                maxCapacity = 20L,
                salePrice = 2.00,
                costPrice = 1.40,
                soldUnits = 18L,
                revenueTotal = 36.00,
                profitTotal = 10.80
            ),
            ProductEntity(
                id = "prod_aceite",
                sku = "SKU-003",
                shortName = "Aceite",
                fullName = "Aceite 1L",
                category = "Despensa",
                iconKey = "oil",
                stock = 10L,
                minStock = 4L,
                maxCapacity = 20L,
                salePrice = 3.00,
                costPrice = 2.20,
                soldUnits = 8L,
                revenueTotal = 24.00,
                profitTotal = 6.40
            ),
            ProductEntity(
                id = "prod_pan",
                sku = "SKU-004",
                shortName = "Pan",
                fullName = "Pan francés",
                category = "Panadería",
                iconKey = "bread",
                stock = 2L,
                minStock = 6L,
                maxCapacity = 16L,
                salePrice = 0.50,
                costPrice = 0.36,
                soldUnits = 24L,
                revenueTotal = 12.00,
                profitTotal = 3.40
            )
        )

        val seedMovements = listOf(
            StockMovementEntity(
                productId = "prod_leche",
                productName = "Leche entera 1L",
                type = MovementType.PURCHASE.name,
                label = "Compra registrada",
                timeLabel = "Hoy · 08:15",
                quantityDelta = 20L,
                amount = 21.00,
                profit = 0.0,
                createdAtMillis = now - 3000L
            ),
            StockMovementEntity(
                productId = "prod_leche",
                productName = "Leche entera 1L",
                type = MovementType.VOICE_SALE.name,
                label = "Venta por voz",
                timeLabel = "Hoy · 10:24",
                quantityDelta = -2L,
                amount = 3.00,
                profit = 0.90,
                createdAtMillis = now - 2000L
            ),
            StockMovementEntity(
                productId = "prod_leche",
                productName = "Leche entera 1L",
                type = MovementType.COUNTER_SALE.name,
                label = "Venta en mostrador",
                timeLabel = "Ayer · 18:40",
                quantityDelta = -4L,
                amount = 6.00,
                profit = 1.80,
                createdAtMillis = now - 1000L
            )
        )

        val seedStats = DailyStatsEntity(
            id = "today",
            salesTotal = 120.0,
            profitTotal = 35.0,
            purchaseOrdersCount = 3L,
            purchasesTotal = 85.0,
            slot9 = 22.0,
            slot12 = 30.0,
            slot15 = 32.0,
            slot18 = 36.0
        )

        dao.seedInitialData(seedProducts, seedMovements, seedStats)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun confirmSale(
        items: List<DraftLineItem>,
        currentProducts: List<Product>,
        currentStats: DailyStats,
        isVoice: Boolean = true
    ): Result<Unit> = try {
        val activeItems = items.filter { it.quantity > 0 }
        require(activeItems.isNotEmpty()) { "Agrega al menos un producto para confirmar la venta." }

        val nowMillis = System.currentTimeMillis()
        val nowLabel = "Hoy · ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))}"
        val movementType = if (isVoice) MovementType.VOICE_SALE else MovementType.COUNTER_SALE
        val movementLabel = if (isVoice) "Venta por voz" else "Venta en mostrador"

        var totalSaleRevenue = 0.0
        var totalSaleProfit = 0.0
        val updatedProducts = mutableListOf<ProductEntity>()
        val newMovements = mutableListOf<StockMovementEntity>()

        for ((index, item) in activeItems.withIndex()) {
            val product = currentProducts.firstOrNull { it.id == item.productId }
                ?: error("Producto no encontrado: ${item.shortName}")
            val newStock = (product.stock - item.quantity).coerceAtLeast(0L)
            val lineRevenue = roundMoney(item.lineTotal)
            val lineProfit = roundMoney(item.lineProfit)
            totalSaleRevenue += lineRevenue
            totalSaleProfit += lineProfit

            updatedProducts += ProductEntity(
                id = product.id,
                sku = product.sku,
                shortName = product.shortName,
                fullName = product.fullName,
                category = product.category,
                iconKey = product.iconKey,
                stock = newStock,
                minStock = product.minStock,
                maxCapacity = product.maxCapacity,
                salePrice = product.salePrice,
                costPrice = product.costPrice,
                soldUnits = product.soldUnits + item.quantity,
                revenueTotal = roundMoney(product.revenueTotal + lineRevenue),
                profitTotal = roundMoney(product.profitTotal + lineProfit)
            )

            newMovements += StockMovementEntity(
                productId = product.id,
                productName = product.fullName,
                type = movementType.name,
                label = movementLabel,
                timeLabel = nowLabel,
                quantityDelta = -item.quantity.toLong(),
                amount = lineRevenue,
                profit = lineProfit,
                createdAtMillis = nowMillis + index
            )
        }

        val updatedStats = DailyStatsEntity(
            id = "today",
            salesTotal = roundMoney(currentStats.salesTotal + totalSaleRevenue),
            profitTotal = roundMoney(currentStats.profitTotal + totalSaleProfit),
            purchaseOrdersCount = currentStats.purchaseOrdersCount,
            purchasesTotal = currentStats.purchasesTotal,
            slot9 = currentStats.slot9,
            slot12 = currentStats.slot12,
            slot15 = currentStats.slot15,
            slot18 = roundMoney(currentStats.slot18 + totalSaleRevenue)
        )

        dao.recordSaleTransaction(updatedProducts, newMovements, updatedStats)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun registerPurchase(
        items: List<PurchaseLineItem>,
        currentProducts: List<Product>,
        currentStats: DailyStats
    ): Result<Unit> = try {
        val activeItems = items.filter { it.quantity > 0 }
        require(activeItems.isNotEmpty()) { "Selecciona al menos 1 unidad para registrar la compra." }

        val nowMillis = System.currentTimeMillis()
        val nowLabel = "Hoy · ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))}"

        var totalPurchaseCost = 0.0
        val updatedProducts = mutableListOf<ProductEntity>()
        val newMovements = mutableListOf<StockMovementEntity>()

        for ((index, item) in activeItems.withIndex()) {
            val product = currentProducts.firstOrNull { it.id == item.productId }
                ?: error("Producto no encontrado: ${item.shortName}")
            val lineCost = roundMoney(item.lineCost)
            totalPurchaseCost += lineCost

            updatedProducts += ProductEntity(
                id = product.id,
                sku = product.sku,
                shortName = product.shortName,
                fullName = product.fullName,
                category = product.category,
                iconKey = product.iconKey,
                stock = (product.stock + item.quantity).coerceAtMost(100000L),
                minStock = product.minStock,
                maxCapacity = product.maxCapacity,
                salePrice = product.salePrice,
                costPrice = product.costPrice,
                soldUnits = product.soldUnits,
                revenueTotal = product.revenueTotal,
                profitTotal = product.profitTotal
            )

            newMovements += StockMovementEntity(
                productId = product.id,
                productName = product.fullName,
                type = MovementType.PURCHASE.name,
                label = "Compra registrada",
                timeLabel = nowLabel,
                quantityDelta = item.quantity.toLong(),
                amount = lineCost,
                profit = 0.0,
                createdAtMillis = nowMillis + index
            )
        }

        val updatedStats = DailyStatsEntity(
            id = "today",
            salesTotal = currentStats.salesTotal,
            profitTotal = currentStats.profitTotal,
            purchaseOrdersCount = currentStats.purchaseOrdersCount + 1L,
            purchasesTotal = roundMoney(currentStats.purchasesTotal + totalPurchaseCost),
            slot9 = currentStats.slot9,
            slot12 = currentStats.slot12,
            slot15 = currentStats.slot15,
            slot18 = currentStats.slot18
        )

        dao.recordPurchaseTransaction(updatedProducts, newMovements, updatedStats)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun addProduct(
        name: String,
        category: String,
        iconKey: String,
        initialStock: Long,
        minStock: Long,
        salePrice: Double,
        costPrice: Double
    ): Result<Unit> = try {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Ingresa el nombre del producto." }
        require(initialStock >= 0L) { "El stock inicial no puede ser negativo." }
        require(minStock >= 0L) { "El stock mínimo no puede ser negativo." }
        require(salePrice > 0.0) { "El precio de venta debe ser mayor a $0." }
        require(costPrice >= 0.0) { "El costo no puede ser negativo." }

        val nowMillis = System.currentTimeMillis()
        val nextNumber = dao.getProductCount() + 1
        val sku = String.format(Locale.US, "SKU-%03d", nextNumber)
        val shortName = cleanName.split(Regex("\\s+")).take(2).joinToString(" ")
        val maxCapacity = maxOf(25L, initialStock * 2L, minStock * 3L)

        val productId = "prod_$nowMillis"
        val entity = ProductEntity(
            id = productId,
            sku = sku,
            shortName = shortName,
            fullName = cleanName,
            category = category.trim().ifEmpty { "Despensa" },
            iconKey = iconKey,
            stock = initialStock,
            minStock = minStock,
            maxCapacity = maxCapacity,
            salePrice = roundMoney(salePrice),
            costPrice = roundMoney(costPrice),
            soldUnits = 0L,
            revenueTotal = 0.0,
            profitTotal = 0.0
        )

        val initialMovement = if (initialStock > 0L) {
            val nowLabel = "Hoy · ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))}"
            StockMovementEntity(
                productId = productId,
                productName = cleanName,
                type = MovementType.PURCHASE.name,
                label = "Ingreso inicial",
                timeLabel = nowLabel,
                quantityDelta = initialStock,
                amount = roundMoney(costPrice * initialStock),
                profit = 0.0,
                createdAtMillis = nowMillis
            )
        } else {
            null
        }

        dao.addProductTransaction(entity, initialMovement)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateProduct(
        id: String,
        name: String,
        category: String,
        iconKey: String,
        stock: Long,
        minStock: Long,
        salePrice: Double,
        costPrice: Double
    ): Result<Unit> = try {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Ingresa el nombre del producto." }
        require(stock >= 0L) { "El stock no puede ser negativo." }
        require(minStock >= 0L) { "El stock mínimo no puede ser negativo." }
        require(salePrice > 0.0) { "El precio de venta debe ser mayor a $0." }
        require(costPrice >= 0.0) { "El costo no puede ser negativo." }

        val current = dao.getProductById(id) ?: error("El producto ya no existe.")
        val nowMillis = System.currentTimeMillis()

        val updated = current.copy(
            shortName = cleanName.split(Regex("\\s+")).take(2).joinToString(" "),
            fullName = cleanName,
            category = category.trim().ifEmpty { "Despensa" },
            iconKey = iconKey,
            stock = stock,
            minStock = minStock,
            maxCapacity = maxOf(current.maxCapacity, stock, minStock * 3L),
            salePrice = roundMoney(salePrice),
            costPrice = roundMoney(costPrice)
        )

        val delta = stock - current.stock
        val adjustment = if (delta != 0L) {
            val nowLabel = "Hoy · ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))}"
            StockMovementEntity(
                productId = id,
                productName = cleanName,
                type = MovementType.ADJUSTMENT.name,
                label = "Ajuste de inventario",
                timeLabel = nowLabel,
                quantityDelta = delta,
                amount = 0.0,
                profit = 0.0,
                createdAtMillis = nowMillis
            )
        } else {
            null
        }

        dao.updateProductTransaction(updated, adjustment)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteProduct(id: String): Result<Unit> = try {
        dao.deleteProductById(id)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun roundMoney(value: Double): Double = (value * 100.0).roundToLong() / 100.0
}
