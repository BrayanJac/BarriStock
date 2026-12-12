package com.example.data

import com.example.model.DraftLineItem
import com.example.model.Product
import java.text.Normalizer

object VoiceSaleParser {

    private val numberWords = mapOf(
        "un" to 1,
        "una" to 1,
        "uno" to 1,
        "dos" to 2,
        "tres" to 3,
        "cuatro" to 4,
        "cinco" to 5,
        "seis" to 6,
        "siete" to 7,
        "ocho" to 8,
        "nueve" to 9,
        "diez" to 10,
        "once" to 11,
        "doce" to 12
    )

    private val productAliases = mapOf(
        "leche" to listOf("leche", "leches"),
        "arroz" to listOf("arroz", "arroces"),
        "aceite" to listOf("aceite", "aceites"),
        "pan" to listOf("pan", "panes", "frances")
    )

    fun parseTranscript(transcript: String, products: List<Product>): List<DraftLineItem> {
        if (products.isEmpty()) return emptyList()
        val normalized = normalize(transcript)
        val tokens = normalized.split(Regex("\\s+")).filter { it.isNotBlank() }

        val quantitiesByProductId = linkedMapOf<String, Int>()
        var pendingQty: Int? = null

        val fillerWords = setOf(
            "de", "y", "con", "botella", "botellas", "litro", "litros",
            "kilo", "kilos", "entera", "enteras", "frances", "unidad", "unidades", "bolsa", "bolsas"
        )

        for (token in tokens) {
            val numeric = token.toIntOrNull() ?: numberWords[token]
            if (numeric != null) {
                pendingQty = numeric.coerceIn(1, 99)
                continue
            }

            if (token in fillerWords && token != "frances") {
                continue
            }

            val matchedProduct = findMatchingProduct(token, products)
            if (matchedProduct != null) {
                val qty = (pendingQty ?: 1).coerceAtMost(matchedProduct.stock.toInt().coerceAtLeast(1))
                quantitiesByProductId[matchedProduct.id] =
                    (quantitiesByProductId[matchedProduct.id] ?: 0) + qty
                pendingQty = null
            }
        }

        if (quantitiesByProductId.isEmpty()) {
            return defaultDraftItems(products)
        }

        return quantitiesByProductId.mapNotNull { (productId, qty) ->
            val product = products.firstOrNull { it.id == productId } ?: return@mapNotNull null
            DraftLineItem(
                productId = product.id,
                shortName = product.shortName,
                iconKey = product.iconKey,
                unitPrice = product.salePrice,
                unitCost = product.costPrice,
                quantity = qty,
                maxAvailable = product.stock.toInt().coerceAtLeast(1)
            )
        }
    }

    fun defaultDraftItems(products: List<Product>): List<DraftLineItem> {
        val leche = products.firstOrNull { it.shortName.equals("Leche", ignoreCase = true) }
        val pan = products.firstOrNull { it.shortName.equals("Pan", ignoreCase = true) }
        val result = mutableListOf<DraftLineItem>()
        if (leche != null) {
            result += DraftLineItem(
                productId = leche.id,
                shortName = leche.shortName,
                iconKey = leche.iconKey,
                unitPrice = leche.salePrice,
                unitCost = leche.costPrice,
                quantity = 2.coerceAtMost(leche.stock.toInt().coerceAtLeast(1)),
                maxAvailable = leche.stock.toInt().coerceAtLeast(1)
            )
        }
        if (pan != null) {
            result += DraftLineItem(
                productId = pan.id,
                shortName = pan.shortName,
                iconKey = pan.iconKey,
                unitPrice = pan.salePrice,
                unitCost = pan.costPrice,
                quantity = 1.coerceAtMost(pan.stock.toInt().coerceAtLeast(1)),
                maxAvailable = pan.stock.toInt().coerceAtLeast(1)
            )
        }
        if (result.isEmpty()) {
            products.take(2).forEach { prod ->
                result += DraftLineItem(
                    productId = prod.id,
                    shortName = prod.shortName,
                    iconKey = prod.iconKey,
                    unitPrice = prod.salePrice,
                    unitCost = prod.costPrice,
                    quantity = 1,
                    maxAvailable = prod.stock.toInt().coerceAtLeast(1)
                )
            }
        }
        return result
    }

    private fun findMatchingProduct(token: String, products: List<Product>): Product? {
        if (token.length < 2) return null
        val singularToken = when {
            token.endsWith("es") && token.length > 4 -> token.dropLast(2)
            token.endsWith("s") && token.length > 3 -> token.dropLast(1)
            else -> token
        }
        for (product in products) {
            val shortNorm = normalize(product.shortName)
            val fullWords = normalize(product.fullName).split(" ").filter { it.length >= 2 }
            val aliases = productAliases[shortNorm] ?: listOf(shortNorm)
            if (token in aliases ||
                singularToken in aliases ||
                shortNorm == token ||
                shortNorm == singularToken ||
                fullWords.any { it == token || it == singularToken }
            ) {
                return product
            }
        }
        return null
    }

    private fun normalize(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .trim()
    }
}
