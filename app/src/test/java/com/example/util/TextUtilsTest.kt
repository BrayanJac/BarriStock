package com.example.util

import com.example.model.Product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextUtilsTest {

    private val leche = Product(
        id = "1", sku = "SKU-001", shortName = "Leche",
        fullName = "Leche entera 1L", category = "Lácteos"
    )

    @Test
    fun `normalize strips accents case and punctuation`() {
        assertEquals("lacteos y panaderia", normalizeText("  LÁCTEOS, y Panadería! "))
    }

    @Test
    fun `blank query matches everything`() {
        assertTrue(leche.matchesSearch(""))
        assertTrue(leche.matchesSearch("   "))
    }

    @Test
    fun `search ignores accents and matches name sku and category`() {
        assertTrue(leche.matchesSearch("lacteos"))
        assertTrue(leche.matchesSearch("LECHE"))
        assertTrue(leche.matchesSearch("sku-001"))
        assertTrue(leche.matchesSearch("entera leche"))
    }

    @Test
    fun `search requires every word to match`() {
        assertFalse(leche.matchesSearch("leche arroz"))
        assertFalse(leche.matchesSearch("pan"))
    }
}
