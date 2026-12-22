package com.example.data

import com.example.model.Product
import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceSaleParserTest {

    private val products = listOf(
        Product(id = "leche", shortName = "Leche", fullName = "Leche entera 1L", stock = 20, salePrice = 1.5),
        Product(id = "pan", shortName = "Pan", fullName = "Pan francés", stock = 10, salePrice = 0.5)
    )

    @Test
    fun `parses quantities and plural names`() {
        val items = VoiceSaleParser.parseTranscript("Dos leches y un pan", products)
        assertEquals(mapOf("leche" to 2, "pan" to 1), items.associate { it.productId to it.quantity })
    }

    @Test
    fun `quantity is capped to available stock`() {
        val items = VoiceSaleParser.parseTranscript("doce panes", products.map { if (it.id == "pan") it.copy(stock = 3) else it })
        assertEquals(3, items.single { it.productId == "pan" }.quantity)
    }
}
