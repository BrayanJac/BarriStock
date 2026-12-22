package com.example.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BarriStockDatabase
import com.example.model.MovementType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BarriStockRepositoryTest {

    private lateinit var db: BarriStockDatabase
    private lateinit var repository: BarriStockRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, BarriStockDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = BarriStockRepository(db.storeDao())
        runBlocking { repository.ensureSeeded().getOrThrow() }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `updateProduct changes fields and keeps sku and sales totals`() = runBlocking {
        val before = db.storeDao().getProductById("prod_leche")!!

        repository.updateProduct(
            id = "prod_leche",
            name = "Leche deslactosada 1L",
            category = "Lácteos",
            iconKey = "egg",
            stock = before.stock,
            minStock = 8L,
            salePrice = 1.75,
            costPrice = 1.10
        ).getOrThrow()

        val after = db.storeDao().getProductById("prod_leche")!!
        assertEquals("Leche deslactosada 1L", after.fullName)
        assertEquals("Leche deslactosada", after.shortName)
        assertEquals("egg", after.iconKey)
        assertEquals(1.75, after.salePrice, 0.001)
        assertEquals(before.sku, after.sku)
        assertEquals(before.soldUnits, after.soldUnits)
        assertEquals(before.revenueTotal, after.revenueTotal, 0.001)
        // No stock change -> no adjustment movement
        val movements = repository.observeMovements().first()
        assertTrue(movements.none { it.movementType == MovementType.ADJUSTMENT })
    }

    @Test
    fun `updateProduct with new stock records an adjustment movement`() = runBlocking {
        val before = db.storeDao().getProductById("prod_arroz")!!

        repository.updateProduct(
            id = "prod_arroz",
            name = before.fullName,
            category = before.category,
            iconKey = before.iconKey,
            stock = before.stock + 5,
            minStock = before.minStock,
            salePrice = before.salePrice,
            costPrice = before.costPrice
        ).getOrThrow()

        assertEquals(before.stock + 5, db.storeDao().getProductById("prod_arroz")!!.stock)
        val adjustment = repository.observeMovements().first()
            .first { it.movementType == MovementType.ADJUSTMENT }
        assertEquals("prod_arroz", adjustment.productId)
        assertEquals(5L, adjustment.quantityDelta)
    }

    @Test
    fun `updateProduct rejects invalid data and unknown ids`() = runBlocking {
        val blankName = repository.updateProduct("prod_pan", " ", "Panadería", "bread", 1, 1, 1.0, 0.5)
        assertTrue(blankName.isFailure)
        val badPrice = repository.updateProduct("prod_pan", "Pan", "Panadería", "bread", 1, 1, 0.0, 0.5)
        assertTrue(badPrice.isFailure)
        val missing = repository.updateProduct("nope", "Pan", "Panadería", "bread", 1, 1, 1.0, 0.5)
        assertTrue(missing.isFailure)
    }

    @Test
    fun `deleteProduct removes the product`() = runBlocking {
        repository.deleteProduct("prod_aceite").getOrThrow()

        assertNull(db.storeDao().getProductById("prod_aceite"))
        assertEquals(3, repository.observeProducts().first().size)
    }
}
