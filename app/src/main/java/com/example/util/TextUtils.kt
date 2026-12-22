package com.example.util

import com.example.model.Product
import java.text.Normalizer

private val diacritics = Regex("\\p{InCombiningDiacriticalMarks}+")
private val nonAlphanumeric = Regex("[^a-z0-9\\s]")
private val whitespace = Regex("\\s+")

/** Lowercases, strips accents and punctuation. Shared by the voice parser and the search bars. */
fun normalizeText(input: String): String {
    val decomposed = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
    return decomposed
        .replace(diacritics, "")
        .replace(nonAlphanumeric, " ")
        .replace(whitespace, " ")
        .trim()
}

/** True when every word of [query] appears in the product name, SKU or category. */
fun Product.matchesSearch(query: String): Boolean {
    val words = normalizeText(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return true
    val haystack = normalizeText("$fullName $shortName $sku $category")
    return words.all { haystack.contains(it) }
}
