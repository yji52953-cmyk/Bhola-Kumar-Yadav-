package com.example

import com.example.data.SampleData
import com.example.data.SearchNormalizer
import com.example.data.calculateDistanceKm
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchNormalizerTest {

    @Test
    fun typoToleranceMatchesTractorVariants() {
        val tractorListing = SampleData.initialListings.first { it.id == "sample_tractor_1" }

        assertTrue(SearchNormalizer.matchesListing(tractorListing, "tracter"))
        assertTrue(SearchNormalizer.matchesListing(tractorListing, "trector"))
        assertTrue(SearchNormalizer.matchesListing(tractorListing, "तरैक्टर"))
        assertTrue(SearchNormalizer.matchesListing(tractorListing, "ट्रैक्टर"))

        val correction = SearchNormalizer.analyzeQuery("tracter")
        assertNotNull(correction.correctedDisplay)
    }

    @Test
    fun haversineDistanceCalculatesReasonableVillageRange() {
        val kathwara = SampleData.indianVillages[0]
        val achramau = SampleData.indianVillages[1]
        val dist = calculateDistanceKm(
            kathwara.latitude,
            kathwara.longitude,
            achramau.latitude,
            achramau.longitude
        )
        assertTrue("Expected distance between nearby villages to be 1-10 km, was $dist", dist in 1.0..10.0)
    }
}
