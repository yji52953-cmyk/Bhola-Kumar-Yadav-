package com.example.data

import kotlin.math.min

/**
 * Typo-tolerant search engine supporting English, Hinglish, and Devanagari Hindi queries.
 * Handles misspellings like "tracter", "trector", "तरैक्टर", "gehu", "uriya", "bhains".
 */
object SearchNormalizer {

    data class SearchResult(
        val correctedDisplay: String?,
        val canonicalTokens: List<String>
    )

    private val synonymGroups = listOf(
        listOf("tractor", "tracter", "trector", "tractar", "trakter", "ट्रैक्टर", "तरैक्टर", "ट्रेक्टर", "mahindra", "swaraj", "sonalika", "महिंद्रा", "स्वराज"),
        listOf("wheat", "gehu", "gehun", "gehoon", "गेहूं", "गेहूँ", "अनाज", "sharbati", "शरबती"),
        listOf("paddy", "dhan", "rice", "chawal", "धान", "चावल", "basmati", "बासमती"),
        listOf("cow", "gay", "gaay", "gai", "गाय", "गौ", "gir", "sahiwal", "गिर", "साहीवाल"),
        listOf("buffalo", "bhains", "bhainsa", "murrah", "भैंस", "मुर्रा"),
        listOf("goat", "bakri", "bakra", "बकरी", "बकरा"),
        listOf("rotavator", "rotavater", "रोटावेटर", "रोटावेटर"),
        listOf("harvester", "harvester", "combine", "हार्वेस्टर", "कंबाइन"),
        listOf("thresher", "thresar", "थ्रेशर", "थ्रेसर"),
        listOf("spray", "pump", "sprayer", "स्प्रे", "पंप"),
        listOf("urea", "uriya", "यूरिया", "खाद", "khad", "fertilizer"),
        listOf("dap", "डीएपी"),
        listOf("seed", "beej", "bij", "बीज"),
        listOf("potato", "alu", "aaloo", "आलू", "सब्जी", "vegetable", "sabji"),
        listOf("tomato", "tamatar", "टमाटर"),
        listOf("onion", "pyaj", "pyaz", "प्याज"),
        listOf("land", "zamin", "jameen", "जमीन", "ज़मीन", "खेत", "khet")
    )

    private val displayMap = mapOf(
        "tractor" to "ट्रैक्टर (Tractor)",
        "wheat" to "गेहूँ (Wheat)",
        "paddy" to "धान (Paddy)",
        "cow" to "गाय (Cow)",
        "buffalo" to "भैंस (Buffalo)",
        "goat" to "बकरी (Goat)",
        "rotavator" to "रोटावेटर (Rotavator)",
        "harvester" to "हार्वेस्टर (Harvester)",
        "thresher" to "थ्रेशर (Thresher)",
        "spray" to "स्प्रे पंप (Spray Pump)",
        "urea" to "यूरिया / खाद (Fertilizer)",
        "dap" to "डीएपी खाद (DAP)",
        "seed" to "प्रमाणित बीज (Seeds)",
        "potato" to "आलू / सब्ज़ी (Vegetables)",
        "tomato" to "टमाटर (Tomato)",
        "onion" to "प्याज (Onion)",
        "land" to "खेती की ज़मीन (Land)"
    )

    fun analyzeQuery(rawQuery: String): SearchResult {
        val cleaned = rawQuery.trim().lowercase()
        if (cleaned.isEmpty()) return SearchResult(null, emptyList())

        val words = cleaned.split(Regex("\\s+")).filter { it.length >= 2 }
        val matchedTokens = mutableSetOf<String>()
        var correctedLabel: String? = null

        for (word in words) {
            var exactMatched = false
            for (group in synonymGroups) {
                val matchedTerm = group.firstOrNull { it.equals(word, ignoreCase = true) || word.contains(it) }
                if (matchedTerm != null) {
                    matchedTokens.addAll(group)
                    exactMatched = true
                    if (!matchedTerm.equals(group.first(), ignoreCase = true) && !matchedTerm.equals("ट्रैक्टर")) {
                        correctedLabel = displayMap[group.first()]
                    }
                }
            }
            if (!exactMatched) {
                // Fuzzy Levenshtein match against all keywords in synonym groups
                var bestScore = Int.MAX_VALUE
                var bestGroup: List<String>? = null
                for (group in synonymGroups) {
                    for (term in group) {
                        val dist = levenshtein(word, term.lowercase())
                        val maxAllowed = if (term.length >= 6) 2 else 1
                        if (dist in 1..maxAllowed && dist < bestScore) {
                            bestScore = dist
                            bestGroup = group
                        }
                    }
                }
                if (bestGroup != null) {
                    matchedTokens.addAll(bestGroup)
                    correctedLabel = displayMap[bestGroup.first()]
                } else {
                    matchedTokens.add(word)
                }
            }
        }
        return SearchResult(correctedLabel, matchedTokens.toList())
    }

    fun matchesListing(listing: MarketplaceListing, rawQuery: String): Boolean {
        val query = rawQuery.trim()
        if (query.isEmpty()) return true
        val haystack = listOf(
            listing.titleHi,
            listing.titleEn,
            listing.descriptionHi,
            listing.village,
            listing.block,
            listing.district,
            listing.category.labelHi,
            listing.category.labelEn
        ).joinToString(" ").lowercase()

        if (haystack.contains(query.lowercase())) return true

        val analyzed = analyzeQuery(query)
        return analyzed.canonicalTokens.any { token ->
            haystack.contains(token.lowercase())
        }
    }

    private fun levenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j
        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[i][j] = min(min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost)
            }
        }
        return dp[m][n]
    }
}
